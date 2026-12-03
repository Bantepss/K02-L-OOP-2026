package nangorblast.gui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.Consumer;

import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JToggleButton;

import nangorblast.map.GameMap;
import nangorblast.map.InvalidMapException;

/** View dan controller Map Maker (B03): lukis tile, validasi, simpan, muat, dan mainkan. */
class MapMakerPanel extends JPanel {
    private static final int TILE = GamePanel.TILE;
    private static final Path MAP_FOLDER = Path.of("config", "custom");

    private final MapDraft draft = new MapDraft();
    private final JPanel canvas = new JPanel() {
        @Override
        protected void paintComponent(Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics;
            int size = tileSize();
            for (int y = 0; y < GameMap.HEIGHT; y++) {
                for (int x = 0; x < GameMap.WIDTH; x++) {
                    g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING,
                            java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                    SpritePainter.paint(g, Sprite.fromMapSymbol(draft.get(x, y)), x, y, size);
                }
            }
        }
    };
    private char brush = '#';

    MapMakerPanel(Consumer<Path> play, Runnable back) {
        super(new BorderLayout());
        canvas.setPreferredSize(new Dimension(GameMap.WIDTH * TILE, GameMap.HEIGHT * TILE));
        MouseAdapter painter = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                paintAt(e);
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                paintAt(e);
            }
        };
        canvas.addMouseListener(painter);
        canvas.addMouseMotionListener(painter);

        JPanel palette = new JPanel(new GridLayout(0, 5));
        ButtonGroup group = new ButtonGroup();
        for (Sprite sprite : Sprite.values()) {
            if (sprite.ordinal() > Sprite.POWER_HEART.ordinal()) {
                break;
            }
            JToggleButton button = new JToggleButton(sprite.symbol() + "  " + sprite.label(), sprite == Sprite.WALL);
            button.addActionListener(e -> brush = sprite.symbol());
            group.add(button);
            palette.add(button);
        }

        JPanel actions = new JPanel(new FlowLayout());
        actions.add(button("Kosongkan", () -> {
            draft.clear();
            canvas.repaint();
        }));
        actions.add(button("Muat...", this::load));
        actions.add(button("Validasi", () -> {
            if (checkValid()) {
                message("Map valid dan dapat dimainkan.");
            }
        }));
        actions.add(button("Simpan...", this::save));
        actions.add(button("Mainkan", () -> {
            if (checkValid()) {
                Path preview = MAP_FOLDER.resolve("preview.txt");
                if (write(preview)) {
                    play.accept(preview);
                }
            }
        }));
        actions.add(button("Kembali", back));

        add(palette, BorderLayout.NORTH);
        add(canvas, BorderLayout.CENTER);
        add(actions, BorderLayout.SOUTH);
    }

    /** Ukuran tile mengikuti ruang yang tersedia. */
    private int tileSize() {
        return Math.max(8, Math.min(canvas.getWidth() / GameMap.WIDTH, canvas.getHeight() / GameMap.HEIGHT));
    }

    private static JButton button(String label, Runnable action) {
        JButton button = new JButton(label);
        button.addActionListener(e -> action.run());
        return button;
    }

    private void paintAt(MouseEvent e) {
        draft.set(e.getX() / tileSize(), e.getY() / tileSize(), brush);
        canvas.repaint();
    }

    private boolean checkValid() {
        Optional<String> error = draft.validate();
        error.ifPresent(text -> message("Map tidak valid: " + text));
        return error.isEmpty();
    }

    private void load() {
        JFileChooser chooser = new JFileChooser(new File("config"));
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            try {
                draft.load(chooser.getSelectedFile().toPath());
                canvas.repaint();
            } catch (IOException | InvalidMapException e) {
                message("Gagal memuat map: " + e.getMessage());
            }
        }
    }

    private void save() {
        if (!checkValid()) {
            return;
        }
        String name = JOptionPane.showInputDialog(this, "Nama map:", "map-saya");
        if (name == null) {
            return;
        }
        if (!name.matches("[A-Za-z0-9_-]+")) {
            message("Nama hanya boleh huruf, angka, '-' dan '_'.");
            return;
        }
        Path path = MAP_FOLDER.resolve(name + ".txt");
        if (write(path)) {
            message("Disimpan ke " + path);
        }
    }

    private boolean write(Path path) {
        try {
            draft.save(path);
            return true;
        } catch (IOException e) {
            message("Gagal menyimpan map: " + e.getMessage());
            return false;
        }
    }

    private void message(String text) {
        JOptionPane.showMessageDialog(this, text);
    }
}
