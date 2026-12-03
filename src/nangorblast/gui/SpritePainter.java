package nangorblast.gui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Menggambar semua objek permainan dengan Java2D, tanpa file gambar. Koordinat gambar
 * dinormalisasi ke kotak 100 x 100 sehingga tajam pada ukuran tile berapa pun.
 */
final class SpritePainter {

    private SpritePainter() {
    }

    /** Gambar lengkap satu tile diam; dipakai Map Maker. */
    static void paint(Graphics2D g, Sprite sprite, int column, int row, int size) {
        double x = column * (double) size;
        double y = row * (double) size;
        floor(g, x, y, size, (column + row) % 2 == 0);
        if (isActor(sprite)) {
            actor(g, sprite, x, y, size, 0, 0, 1, false);
        } else {
            tile(g, sprite, x, y, size, 0);
        }
    }

    private static boolean isActor(Sprite sprite) {
        return switch (sprite) {
            case PLAYER, PLAYER_TWO, ENEMY, BOSS, BOSS_ALTAIR, BOMB_NORMAL, BOMB_PUMPED, BOMB_REMOTE -> true;
            default -> false;
        };
    }

    static void floor(Graphics2D g, double x, double y, double size, boolean even) {
        Graphics2D b = box(g, x, y, size);
        b.setColor(even ? new Color(44, 50, 66) : new Color(50, 57, 74));
        b.fillRect(0, 0, 101, 101);
        b.setColor(new Color(255, 255, 255, 12));
        b.drawRect(2, 2, 96, 96);
        b.dispose();
    }

    /** Isi diam tile; {@code time} (detik) menggerakkan animasi. */
    static void tile(Graphics2D g, Sprite sprite, double x, double y, double size, double time) {
        Graphics2D b = box(g, x, y, size);
        switch (sprite) {
            case WALL -> wall(b);
            case BOX -> crate(b);
            case EXIT -> exit(b, time);
            case SWITCH -> floorSwitch(b, time);
            case GATE_CLOSED -> gate(b, true);
            case GATE_OPEN -> gate(b, false);
            case LASER_ON -> laser(b, time);
            case LASER_WARNING -> warning(b, time);
            case POWER_BOMB, POWER_FIRE, POWER_SPEED, POWER_REMOTE, POWER_HEART -> powerUp(b, sprite, time);
            default -> { }
        }
        b.dispose();
    }

    static void effect(Graphics2D g, Sprite sprite, double x, double y, double size, double time) {
        Graphics2D b = box(g, x, y, size);
        if (sprite == Sprite.BLAST) {
            blast(b, time, (x + y) / size);
        } else if (sprite == Sprite.WARNING) {
            warning(b, time);
        }
        b.dispose();
    }

    /**
     * Objek bergerak.
     *
     * @param faceX  arah hadap mendatar (-1, 0, 1)
     * @param faceY  arah hadap menurun (-1, 0, 1)
     * @param moving apakah sedang berpindah tile (menggerakkan kaki)
     */
    static void actor(Graphics2D g, Sprite sprite, double x, double y, double size, double time,
                      int faceX, int faceY, boolean moving) {
        Graphics2D b = box(g, x, y, size);
        shadow(b);
        switch (sprite) {
            case PLAYER -> hero(b, new Color(55, 190, 240), time, faceX, faceY, moving);
            case PLAYER_TWO -> hero(b, new Color(90, 215, 110), time, faceX, faceY, moving);
            case ENEMY -> monster(b, time, faceX, faceY);
            case BOSS -> cerberus(b, time);
            case BOSS_ALTAIR -> altair(b, time);
            case BOMB_NORMAL -> bomb(b, new Color(35, 38, 52), time, false);
            case BOMB_PUMPED -> bomb(b, new Color(225, 105, 30), time, true);
            case BOMB_REMOTE -> bomb(b, new Color(150, 65, 190), time, false);
            default -> { }
        }
        b.dispose();
    }

    // ---------------------------------------------------------------- pembantu

    private static Graphics2D box(Graphics2D g, double x, double y, double size) {
        Graphics2D b = (Graphics2D) g.create();
        b.translate(x, y);
        b.scale(size / 100.0, size / 100.0);
        return b;
    }

    private static void oval(Graphics2D g, Color color, double x, double y, double w, double h) {
        g.setColor(color);
        g.fill(new Ellipse2D.Double(x, y, w, h));
    }

    private static void round(Graphics2D g, Color color, double x, double y, double w, double h, double arc) {
        g.setColor(color);
        g.fill(new RoundRectangle2D.Double(x, y, w, h, arc, arc));
    }

    /** Bola mengkilap: terang di kiri atas, gelap di tepi. */
    private static void sphere(Graphics2D g, Color color, double x, double y, double w, double h) {
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x + w * 0.35, y + h * 0.3),
                (float) Math.max(w, h) * 0.75f, new float[] {0f, 0.45f, 1f},
                new Color[] {mix(color, Color.WHITE, 0.55), color, mix(color, Color.BLACK, 0.45)}));
        g.fill(new Ellipse2D.Double(x, y, w, h));
    }

    private static Color mix(Color a, Color b, double ratio) {
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * ratio),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * ratio),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * ratio));
    }

    private static Color alpha(Color color, double value) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(),
                (int) (255 * Math.max(0, Math.min(1, value))));
    }

    private static void shadow(Graphics2D g) {
        oval(g, new Color(0, 0, 0, 80), 20, 78, 60, 18);
    }

    private static void eyes(Graphics2D g, double cx, double cy, double gap, double r, int faceX, int faceY) {
        for (int side : new int[] {-1, 1}) {
            double ex = cx + side * gap + faceX * 4;
            double ey = cy + faceY * 3;
            oval(g, Color.WHITE, ex - r, ey - r * 1.2, 2 * r, 2.4 * r);
            oval(g, new Color(20, 20, 30), ex - r * 0.5 + faceX * 2, ey - r * 0.5 + faceY * 2, r, r * 1.3);
        }
    }

    // ---------------------------------------------------------------- karakter

    private static void hero(Graphics2D g, Color suit, double time, int faceX, int faceY, boolean moving) {
        double step = moving ? Math.sin(time * 16) * 6 : 0;
        double bob = moving ? Math.abs(Math.sin(time * 16)) * 3 : Math.sin(time * 3) * 1.5;
        Color boot = new Color(235, 90, 130);
        round(g, boot, 31, 78 - Math.max(0, step), 17, 13, 10);
        round(g, boot, 52, 78 - Math.max(0, -step), 17, 13, 10);
        double y = -bob;
        round(g, mix(suit, Color.BLACK, 0.25), 33, 56 + y, 34, 28, 16);
        round(g, new Color(240, 200, 60), 33, 70 + y, 34, 6, 4);
        sphere(g, boot, 21 + step * 0.4, 60 + y, 15, 15);
        sphere(g, boot, 64 - step * 0.4, 60 + y, 15, 15);
        g.setColor(new Color(90, 90, 110));
        g.setStroke(new BasicStroke(3.5f));
        g.drawLine(50, (int) (16 + y), 50, (int) (8 + y));
        sphere(g, boot, 43, 1 + y, 14, 14);
        sphere(g, new Color(238, 242, 250), 22, 13 + y, 56, 49);
        if (faceY >= 0) {
            round(g, new Color(255, 216, 180), 31 + faceX * 5, 28 + y, 38, 24, 20);
            eyes(g, 50 + faceX * 5, 39 + y, 8, 3.6, faceX, 0);
        } else {
            round(g, suit, 36, 22 + y, 28, 8, 8);
        }
    }

    private static void monster(Graphics2D g, double time, int faceX, int faceY) {
        double squash = Math.sin(time * 5) * 3;
        Color skin = new Color(230, 70, 80);
        Path2D horns = new Path2D.Double();
        horns.moveTo(26, 38);
        horns.lineTo(18, 10);
        horns.lineTo(44, 28);
        horns.moveTo(74, 38);
        horns.lineTo(82, 10);
        horns.lineTo(56, 28);
        g.setColor(new Color(250, 220, 170));
        g.fill(horns);
        sphere(g, skin, 17 - squash / 2, 25 + squash, 66 + squash, 62 - squash);
        eyes(g, 50, 48 + squash, 13, 6, faceX, faceY);
        round(g, new Color(80, 10, 25), 34, 66 + squash, 32, 11, 11);
        g.setColor(Color.WHITE);
        g.fillPolygon(new int[] {38, 43, 48}, new int[] {(int) (66 + squash), (int) (74 + squash), (int) (66 + squash)}, 3);
        g.fillPolygon(new int[] {52, 57, 62}, new int[] {(int) (66 + squash), (int) (74 + squash), (int) (66 + squash)}, 3);
    }

    /** Anjing penjaga berkepala tiga. */
    private static void cerberus(Graphics2D g, double time) {
        double breathe = Math.sin(time * 3) * 2;
        Color fur = new Color(120, 52, 130);
        sphere(g, fur, 14, 45, 72, 46);
        head(g, fur, 0, 30 - breathe, 38, time);
        head(g, fur, 62, 30 + breathe, 38, time);
        head(g, mix(fur, Color.WHITE, 0.12), 26, 8 + breathe, 48, time);
        round(g, new Color(240, 200, 60), 32, 56 + breathe, 36, 7, 6);
    }

    private static void head(Graphics2D g, Color fur, double x, double y, double s, double time) {
        g.setColor(mix(fur, Color.BLACK, 0.3));
        g.fillPolygon(new int[] {(int) (x + s * 0.08), (int) (x + s * 0.14), (int) (x + s * 0.42)},
                new int[] {(int) (y + s * 0.35), (int) (y - s * 0.12), (int) (y + s * 0.14)}, 3);
        g.fillPolygon(new int[] {(int) (x + s * 0.92), (int) (x + s * 0.86), (int) (x + s * 0.58)},
                new int[] {(int) (y + s * 0.35), (int) (y - s * 0.12), (int) (y + s * 0.14)}, 3);
        sphere(g, fur, x, y, s, s * 0.9);
        Color glow = mix(new Color(255, 200, 40), Color.WHITE, (Math.sin(time * 6) + 1) / 5);
        oval(g, glow, x + s * 0.22, y + s * 0.3, s * 0.18, s * 0.13);
        oval(g, glow, x + s * 0.6, y + s * 0.3, s * 0.18, s * 0.13);
        round(g, mix(fur, Color.WHITE, 0.35), x + s * 0.3, y + s * 0.52, s * 0.4, s * 0.28, s * 0.2);
        oval(g, new Color(30, 10, 30), x + s * 0.43, y + s * 0.52, s * 0.14, s * 0.1);
    }

    /** Robot melayang dengan satu mata. */
    private static void altair(Graphics2D g, double time) {
        double hover = Math.sin(time * 4) * 4;
        Color metal = new Color(70, 90, 190);
        sphere(g, new Color(120, 220, 255), 30, 80, 40, 12);
        g.setColor(mix(metal, Color.BLACK, 0.2));
        g.fillPolygon(new int[] {4, 30, 30}, new int[] {(int) (62 + hover), (int) (34 + hover), (int) (66 + hover)}, 3);
        g.fillPolygon(new int[] {96, 70, 70}, new int[] {(int) (62 + hover), (int) (34 + hover), (int) (66 + hover)}, 3);
        round(g, metal, 24, 40 + hover, 52, 38, 18);
        sphere(g, new Color(205, 212, 235), 24, 6 + hover, 52, 44);
        round(g, new Color(25, 25, 45), 30, 20 + hover, 40, 17, 16);
        sphere(g, new Color(255, 60, 70), 43 + Math.sin(time * 2) * 9, 21 + hover, 14, 14);
        sphere(g, new Color(250, 200, 60), 42, 52 + hover, 16, 16);
    }

    private static void bomb(Graphics2D g, Color color, double time, boolean big) {
        double pulse = 1 + Math.sin(time * 9) * 0.06;
        double d = (big ? 68 : 56) * pulse;
        double x = 50 - d / 2;
        double y = 90 - d;
        sphere(g, color, x, y, d, d);
        round(g, new Color(150, 155, 170), 55, y - 5, 16, 11, 4);
        g.setColor(new Color(220, 190, 130));
        g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawArc(60, (int) y - 16, 20, 22, 90, 90);
        double spark = 7 + Math.sin(time * 30) * 3;
        sphere(g, new Color(255, 190, 30), 70 - spark, y - 16 - spark, spark * 2, spark * 2);
        oval(g, Color.WHITE, 67, y - 19, 6, 6);
    }

    // ---------------------------------------------------------------- efek

    private static void blast(Graphics2D g, double time, double phase) {
        double flicker = Math.sin(time * 28 + phase * 2) * 6;
        g.setPaint(new RadialGradientPaint(new Point2D.Double(50, 50), 62f, new float[] {0f, 0.35f, 0.7f, 1f},
                new Color[] {Color.WHITE, new Color(255, 225, 80), new Color(255, 110, 20, 220),
                        new Color(200, 30, 20, 0)}));
        g.fillRect(-8, -8, 116, 116);
        Path2D flame = new Path2D.Double();
        for (int i = 0; i < 16; i++) {
            double angle = Math.PI * i / 8 + time * 3;
            double radius = i % 2 == 0 ? 44 + flicker : 22 - flicker / 2;
            double px = 50 + Math.cos(angle) * radius;
            double py = 50 + Math.sin(angle) * radius;
            if (i == 0) {
                flame.moveTo(px, py);
            } else {
                flame.lineTo(px, py);
            }
        }
        flame.closePath();
        g.setColor(new Color(255, 240, 150, 190));
        g.fill(flame);
    }

    private static void warning(Graphics2D g, double time) {
        double pulse = (Math.sin(time * 12) + 1) / 2;
        round(g, alpha(new Color(255, 190, 30), 0.25 + pulse * 0.35), 4, 4, 92, 92, 18);
        g.setColor(new Color(255, 205, 40));
        g.fillPolygon(new int[] {50, 78, 22}, new int[] {24, 74, 74}, 3);
        round(g, new Color(50, 30, 0), 46, 40, 8, 20, 6);
        oval(g, new Color(50, 30, 0), 45.5, 63, 9, 9);
    }

    // ---------------------------------------------------------------- tile

    private static void wall(Graphics2D g) {
        g.setPaint(new GradientPaint(0, 0, new Color(120, 132, 170), 0, 100, new Color(62, 68, 102)));
        g.fillRect(0, 0, 101, 101);
        round(g, new Color(165, 178, 214), 6, 6, 88, 14, 8);
        round(g, new Color(98, 108, 146), 8, 26, 84, 66, 10);
        for (int[] bolt : new int[][] {{14, 32}, {78, 32}, {14, 78}, {78, 78}}) {
            sphere(g, new Color(185, 195, 220), bolt[0], bolt[1], 9, 9);
        }
    }

    private static void crate(Graphics2D g) {
        round(g, new Color(0, 0, 0, 70), 8, 12, 90, 88, 14);
        g.setPaint(new GradientPaint(0, 0, new Color(214, 150, 76), 0, 100, new Color(140, 86, 40)));
        g.fill(new RoundRectangle2D.Double(4, 4, 92, 92, 14, 14));
        g.setColor(new Color(100, 58, 26));
        g.setStroke(new BasicStroke(8f));
        g.drawRoundRect(10, 10, 80, 80, 10, 10);
        g.drawLine(15, 15, 85, 85);
        g.drawLine(85, 15, 15, 85);
    }

    private static void exit(Graphics2D g, double time) {
        round(g, new Color(185, 190, 205), 10, 4, 80, 92, 30);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(50, 55), 46f, new float[] {0f, 1f},
                new Color[] {Color.WHITE, new Color(60, 200, 190)}));
        g.fill(new RoundRectangle2D.Double(20, 14, 60, 82, 26, 26));
        g.setColor(new Color(255, 255, 255, 170));
        g.setStroke(new BasicStroke(3f));
        int spin = (int) (time * 90) % 360;
        g.drawArc(32, 36, 36, 36, spin, 110);
        g.drawArc(32, 36, 36, 36, spin + 180, 110);
        label(g, "X", new Color(20, 80, 80), 34);
    }

    private static void floorSwitch(Graphics2D g, double time) {
        double pulse = Math.sin(time * 4) * 3;
        round(g, new Color(80, 86, 104), 12, 18, 76, 70, 20);
        oval(g, alpha(new Color(60, 230, 120), 0.25), 18 - pulse, 20 - pulse, 64 + 2 * pulse, 60 + 2 * pulse);
        sphere(g, new Color(40, 190, 100), 27, 28, 46, 40);
        label(g, "S", new Color(10, 60, 30), 28);
    }

    private static void gate(Graphics2D g, boolean closed) {
        Color metal = new Color(225, 160, 45);
        if (closed) {
            for (int i = 0; i < 4; i++) {
                g.setPaint(new GradientPaint(12 + i * 21, 0, mix(metal, Color.WHITE, 0.4),
                        24 + i * 21, 0, mix(metal, Color.BLACK, 0.35)));
                g.fill(new RoundRectangle2D.Double(12 + i * 21, 6, 12, 88, 10, 10));
            }
            round(g, mix(metal, Color.BLACK, 0.2), 4, 20, 92, 9, 6);
            round(g, mix(metal, Color.BLACK, 0.2), 4, 70, 92, 9, 6);
        } else {
            round(g, alpha(metal, 0.7), 3, 6, 9, 88, 8);
            round(g, alpha(metal, 0.7), 88, 6, 9, 88, 8);
        }
    }

    private static void laser(Graphics2D g, double time) {
        double flicker = (Math.sin(time * 25) + 1) / 2;
        for (int y : new int[] {32, 66}) {
            round(g, alpha(new Color(255, 40, 60), 0.2 + flicker * 0.15), 8, y - 11, 84, 22, 20);
            round(g, new Color(255, 55, 75), 8, y - 4, 84, 8, 8);
            round(g, new Color(255, 220, 225), 8, y - 1, 84, 3, 3);
            sphere(g, new Color(130, 136, 160), 1, y - 9, 18, 18);
            sphere(g, new Color(130, 136, 160), 81, y - 9, 18, 18);
        }
    }

    private static void powerUp(Graphics2D g, Sprite sprite, double time) {
        double hover = Math.sin(time * 3.5) * 5;
        Color color = switch (sprite) {
            case POWER_BOMB -> new Color(70, 130, 240);
            case POWER_FIRE -> new Color(245, 120, 40);
            case POWER_SPEED -> new Color(40, 195, 150);
            case POWER_REMOTE -> new Color(170, 90, 220);
            default -> new Color(240, 80, 130);
        };
        oval(g, new Color(0, 0, 0, 70), 28, 80, 44, 12);
        round(g, alpha(color, 0.3), 12, 10 + hover, 76, 70, 26);
        round(g, color, 19, 17 + hover, 62, 56, 20);
        g.translate(0, hover);
        g.setColor(Color.WHITE);
        switch (sprite) {
            case POWER_BOMB -> {
                oval(g, Color.WHITE, 33, 36, 28, 28);
                g.fillRect(52, 30, 9, 11);
                label(g, "+", color, 28);
            }
            case POWER_FIRE -> g.fillPolygon(new int[] {50, 66, 62, 50, 38, 34, 44},
                    new int[] {23, 46, 64, 69, 64, 46, 46}, 7);
            case POWER_SPEED -> g.fillPolygon(new int[] {56, 34, 48, 42, 68, 52},
                    new int[] {22, 48, 48, 68, 40, 40}, 6);
            case POWER_REMOTE -> {
                g.fillRoundRect(35, 38, 30, 28, 8, 8);
                g.fillRect(55, 24, 5, 16);
                oval(g, new Color(255, 70, 80), 43, 45, 14, 14);
            }
            default -> {
                oval(g, Color.WHITE, 30, 30, 22, 22);
                oval(g, Color.WHITE, 48, 30, 22, 22);
                g.fillPolygon(new int[] {31, 69, 50}, new int[] {46, 46, 68}, 3);
            }
        }
        g.translate(0, -hover);
    }

    private static void label(Graphics2D g, String text, Color color, int size) {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, size));
        FontMetrics metrics = g.getFontMetrics();
        g.setColor(color);
        g.drawString(text, 50 - metrics.stringWidth(text) / 2, 50 + metrics.getAscent() / 3);
    }

    /** Gambar tembus pandang, misalnya pemain yang sedang kebal. */
    static void withOpacity(Graphics2D g, float opacity, Runnable drawing) {
        var previous = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, opacity));
        drawing.run();
        g.setComposite(previous);
    }
}
