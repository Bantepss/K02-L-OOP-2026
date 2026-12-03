package nangorblast.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.util.Comparator;
import java.util.List;

import javax.swing.JPanel;
import javax.swing.Timer;

/**
 * View: menggambar HUD, map beranimasi, dan lapisan jeda atau layar akhir.
 * Digambar ulang sekitar 60 kali per detik. Hanya diakses thread Swing.
 */
class GamePanel extends JPanel {
    static final int TILE = 48;
    private static final int HUD_HEIGHT = 96;
    private static final int FRAME_MILLIS = 16;

    private final Animator animator = new Animator();
    private Snapshot snapshot;
    private List<String> overlay;
    private long lastFrame = System.nanoTime();
    private double time;

    GamePanel() {
        setPreferredSize(new Dimension(14 * TILE, HUD_HEIGHT + 10 * TILE));
        setBackground(new Color(18, 20, 30));
        setFocusable(true);
        new Timer(FRAME_MILLIS, e -> nextFrame()).start();
    }

    private void nextFrame() {
        long now = System.nanoTime();
        double delta = Math.min(0.1, (now - lastFrame) / 1e9);
        lastFrame = now;
        if (!isShowing() || snapshot == null || overlay != null) {
            return; // saat jeda atau selesai, animasi ikut berhenti
        }
        time += delta;
        animator.advance(snapshot.actors(), delta);
        repaint();
    }

    void show(Snapshot next) {
        if (snapshot == null) {
            animator.clear();
            animator.advance(next.actors(), 0);
        }
        this.snapshot = next;
        this.overlay = null;
    }

    /** Menampilkan lapisan teks di atas map (menu jeda atau hasil akhir). */
    void showOverlay(List<String> lines) {
        this.overlay = lines;
        repaint();
    }

    void clear() {
        this.snapshot = null;
        this.overlay = null;
        animator.clear();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        if (snapshot != null) {
            animator.advance(snapshot.actors(), 0);
            paintHud(g);
            paintBoard(g);
        }
        if (overlay != null) {
            paintOverlay(g);
        }
        g.dispose();
        Toolkit.getDefaultToolkit().sync(); // di Linux, tanpa ini frame tersendat
    }

    private void paintBoard(Graphics2D g) {
        Sprite[][] tiles = snapshot.tiles();
        // Ukuran tile mengikuti jendela, sehingga map selalu terlihat utuh.
        int size = Math.max(8, Math.min(getWidth() / tiles[0].length, (getHeight() - HUD_HEIGHT) / tiles.length));
        Graphics2D board = (Graphics2D) g.create();
        board.translate((getWidth() - size * tiles[0].length) / 2,
                HUD_HEIGHT + Math.max(0, getHeight() - HUD_HEIGHT - size * tiles.length) / 2);
        for (int y = 0; y < tiles.length; y++) {
            for (int x = 0; x < tiles[y].length; x++) {
                SpritePainter.floor(board, x * size, y * size, size, (x + y) % 2 == 0);
                SpritePainter.tile(board, tiles[y][x], x * size, y * size, size, time);
            }
        }
        for (int y = 0; y < tiles.length; y++) {
            for (int x = 0; x < tiles[y].length; x++) {
                Sprite effect = snapshot.effects()[y][x];
                if (effect != null) {
                    SpritePainter.effect(board, effect, x * size, y * size, size, time);
                }
            }
        }
        // Objek yang lebih bawah digambar terakhir agar menutupi yang di belakangnya.
        List<Snapshot.Actor> ordered = snapshot.actors().stream()
                .sorted(Comparator.comparingDouble(a -> animator.of(a).y)).toList();
        for (Snapshot.Actor actor : ordered) {
            paintActor(board, actor, size);
        }
        board.dispose();
    }

    private void paintActor(Graphics2D board, Snapshot.Actor actor, int size) {
        Animator.Motion m = animator.of(actor);
        double x = m.x * size;
        double y = m.y * size;
        boolean boss = actor.sprite() == Sprite.BOSS || actor.sprite() == Sprite.BOSS_ALTAIR;
        // Boss digambar lebih besar dari satu tile.
        double scale = boss ? 1.35 : actor.sprite() == Sprite.PLAYER || actor.sprite() == Sprite.PLAYER_TWO ? 1.12 : 1;
        double drawn = size * scale;
        double left = x - (drawn - size) / 2;
        double top = y - (drawn - size) * 0.8;
        Runnable draw = () -> SpritePainter.actor(board, actor.sprite(), left, top, drawn, time,
                m.faceX, m.faceY, m.moving);
        if (!boss && actor.blinking() && (int) (time * 10) % 2 == 0) {
            SpritePainter.withOpacity(board, 0.35f, draw);
        } else {
            draw.run();
        }
        if (boss && actor.blinking()) {
            board.setColor(new Color(90, 255, 140, 140 + (int) (100 * Math.abs(Math.sin(time * 8)))));
            board.setStroke(new java.awt.BasicStroke(3f));
            board.drawOval((int) left, (int) top, (int) drawn, (int) drawn);
        }
        if (actor.tag() != null) {
            board.setFont(new Font(Font.SANS_SERIF, Font.BOLD, Math.max(9, size / 4)));
            int width = board.getFontMetrics().stringWidth(actor.tag());
            board.setColor(new Color(0, 0, 0, 160));
            board.fillRoundRect((int) (x + (size - width) / 2.0 - 4), (int) (y - size * 0.34), width + 8,
                    size / 4 + 4, 8, 8);
            board.setColor(Color.WHITE);
            board.drawString(actor.tag(), (int) (x + (size - width) / 2.0), (int) (y - size * 0.34 + size / 4.0));
        }
    }

    // ---------------------------------------------------------------- HUD

    private void paintHud(Graphics2D g) {
        Snapshot.Hud hud = snapshot.hud();
        g.setPaint(new GradientPaint(0, 0, new Color(40, 44, 68), 0, HUD_HEIGHT, new Color(24, 26, 40)));
        g.fillRect(0, 0, getWidth(), HUD_HEIGHT - 6);

        badge(g, 12, 10, "WAKTU", String.valueOf(hud.seconds()),
                hud.seconds() <= 30 ? new Color(255, 90, 90) : new Color(120, 220, 255));
        badge(g, 124, 10, "SKOR", String.valueOf(hud.score()), new Color(255, 210, 70));

        if (hud.bossName() != null) {
            int x = 258;
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
            g.setColor(new Color(235, 180, 255));
            g.drawString(hud.bossName().toUpperCase() + (hud.bossVulnerable() ? "  - RENTAN!" : ""), x, 24);
            for (int i = 0; i < hud.bossMaxHealth(); i++) {
                g.setColor(i < hud.bossHealth() ? new Color(225, 70, 190) : new Color(70, 60, 90));
                g.fillRoundRect(x + i * 34, 32, 30, 12, 6, 6);
            }
        }

        for (int i = 0; i < hud.players().size(); i++) {
            Snapshot.PlayerInfo p = hud.players().get(i);
            int y = 62 + i * 22;
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
            g.setColor(i == 0 ? new Color(90, 205, 245) : new Color(110, 225, 130));
            g.drawString("P" + (i + 1), 14, y + 10);
            for (int h = 0; h < 5; h++) {
                heart(g, 40 + h * 18, y - 2, h < p.lives() ? new Color(245, 80, 120) : new Color(70, 70, 95));
            }
            g.setColor(new Color(225, 230, 245));
            g.drawString("Bomb " + p.bombType() + "  " + p.activeBombs() + "/" + p.capacity()
                    + "    Jangkauan " + p.range() + (p.remote() ? "    Remote aktif" : ""), 142, y + 10);
        }
    }

    private static void badge(Graphics2D g, int x, int y, String title, String value, Color color) {
        g.setColor(new Color(0, 0, 0, 90));
        g.fillRoundRect(x, y, 100, 40, 14, 14);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 10));
        g.setColor(new Color(160, 170, 200));
        g.drawString(title, x + 10, y + 14);
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 20));
        g.setColor(color);
        g.drawString(value, x + 10, y + 33);
    }

    private static void heart(Graphics2D g, int x, int y, Color color) {
        g.setColor(color);
        g.fillOval(x, y, 8, 8);
        g.fillOval(x + 6, y, 8, 8);
        g.fillPolygon(new int[] {x, x + 14, x + 7}, new int[] {y + 5, y + 5, y + 14}, 3);
    }

    private void paintOverlay(Graphics2D g) {
        g.setColor(new Color(6, 8, 16, 200));
        g.fillRect(0, 0, getWidth(), getHeight());
        int boxHeight = overlay.size() * 40 + 40;
        int boxWidth = Math.min(getWidth() - 20, 460);
        int left = (getWidth() - boxWidth) / 2;
        int top = (getHeight() - boxHeight) / 2;
        g.setColor(new Color(34, 38, 60));
        g.fillRoundRect(left, top, boxWidth, boxHeight, 26, 26);
        g.setColor(new Color(250, 190, 50));
        g.drawRoundRect(left, top, boxWidth, boxHeight, 26, 26);
        int y = top + 44;
        for (int i = 0; i < overlay.size(); i++) {
            String line = overlay.get(i);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, i == 0 ? 28 : 18));
            FontMetrics metrics = g.getFontMetrics();
            g.setColor(i == 0 || line.startsWith(">") ? new Color(255, 210, 60) : Color.WHITE);
            g.drawString(line, (getWidth() - metrics.stringWidth(line)) / 2, y);
            y += 40;
        }
    }
}
