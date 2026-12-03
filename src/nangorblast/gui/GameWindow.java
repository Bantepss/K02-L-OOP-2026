package nangorblast.gui;

import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.nio.file.Path;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.Timer;

import nangorblast.engine.GameEngine;
import nangorblast.engine.GameState;
import nangorblast.engine.GameWorld;
import nangorblast.input.InputHandler;
import nangorblast.map.MapLoader;

/** Jendela utama GUI (B01): menu, permainan, dan Map Maker dalam satu CardLayout. */
class GameWindow {
    private static final String MENU = "menu";
    private static final String GAME = "game";
    private static final String MAKER = "maker";

    private final JFrame frame = new JFrame("Nangor Blast - Black Fortress");
    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);
    private final GamePanel gamePanel = new GamePanel();
    private final InputHandler input = new InputHandler();
    private final GameEngine engine;
    private final String defaultMap;
    private String selectedMap;
    private String current = MENU;

    GameWindow(String mapPath) {
        this.defaultMap = mapPath;
        this.selectedMap = mapPath;
        GameWorld world = new GameWorld(new MapLoader());
        this.engine = new GameEngine(world, input, new GuiView(gamePanel), mapPath);

        root.add(menuPanel(), MENU);
        root.add(gamePanel, GAME);
        root.add(new MapMakerPanel(this::playCustom, () -> showCard(MENU)), MAKER);
        frame.add(root);
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                quit();
            }
        });
        frame.pack();
        frame.setLocationRelativeTo(null);
    }

    void open() {
        engine.start();
        new KeyController(input, () -> current.equals(GAME), () -> engine.getGameState() == GameState.PLAYING)
                .install();
        // Engine kembali ke MENU lewat layar jeda atau layar akhir; jendela mengikutinya.
        new Timer(100, e -> {
            if (current.equals(GAME) && engine.getGameState() == GameState.MENU) {
                showCard(MENU);
            }
        }).start();
        frame.setVisible(true);
    }

    private JPanel menuPanel() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBackground(new Color(20, 21, 28));
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(6, 6, 6, 6);

        JLabel title = new JLabel("NANGOR BLAST", JLabel.CENTER);
        title.setFont(new Font(Font.MONOSPACED, Font.BOLD, 44));
        title.setForeground(new Color(250, 180, 40));
        panel.add(title, c);

        panel.add(button("Mulai Game", () -> startGame(defaultMap, 1)), c);
        panel.add(button("Co-op 2 Pemain", () -> startGame(defaultMap, 2)), c);
        panel.add(button("Main Map Buatan...", this::chooseMap), c);
        panel.add(button("Map Maker", () -> showCard(MAKER)), c);
        panel.add(button("Cara Bermain", this::howToPlay), c);
        panel.add(button("Keluar", this::quit), c);
        return panel;
    }

    private static JButton button(String label, Runnable action) {
        JButton button = new JButton(label);
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 18));
        button.addActionListener(e -> action.run());
        return button;
    }

    private void startGame(String mapPath, int players) {
        selectedMap = mapPath;
        engine.setMapPath(selectedMap);
        gamePanel.clear();
        if (!engine.startGame(players)) {
            JOptionPane.showMessageDialog(frame, engine.getLastError(), "Permainan tidak dimulai",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }
        showCard(GAME);
    }

    private void chooseMap() {
        JFileChooser chooser = new JFileChooser(new File("config"));
        if (chooser.showOpenDialog(frame) == JFileChooser.APPROVE_OPTION) {
            int players = JOptionPane.showOptionDialog(frame, "Jumlah pemain?", "Map buatan",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null,
                    new String[] {"1 pemain", "2 pemain"}, "1 pemain") == 1 ? 2 : 1;
            startGame(chooser.getSelectedFile().getPath(), players);
        }
    }

    private void playCustom(Path path) {
        startGame(path.toString(), 1);
    }

    private void howToPlay() {
        JOptionPane.showMessageDialog(frame, """
                Kalahkan semua musuh dan boss, lalu capai pintu keluar sebelum waktu habis.
                (Co-op: cukup kalahkan seluruh boss dan salah satu pemain mencapai pintu.)

                Pemain 1: W A S D / panah gerak, Spasi bomb, 1 2 3 jenis bomb, E detonasi
                Pemain 2: I J K L gerak, M bomb, 8 9 0 jenis bomb, U detonasi
                P jeda, Enter konfirmasi

                Berjalan ke arah bomb untuk menendangnya.
                Boss hanya bisa dilukai sesaat setelah serangannya selesai.
                """, "Cara Bermain", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showCard(String name) {
        current = name;
        cards.show(root, name);
        if (name.equals(GAME)) {
            gamePanel.requestFocusInWindow();
        }
    }

    private void quit() {
        engine.shutdown();
        frame.dispose();
        System.exit(0);
    }
}
