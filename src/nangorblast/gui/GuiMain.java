package nangorblast.gui;

import javax.swing.SwingUtilities;

import nangorblast.Main;

/** Titik masuk versi GUI (B01). Versi CLI tetap tersedia lewat nangorblast.Main. */
public class GuiMain {

    public static void main(String[] args) {
        String mapPath = args.length > 0 ? args[0] : Main.DEFAULT_MAP;
        Main.logToFile();
        SwingUtilities.invokeLater(() -> new GameWindow(mapPath).open());
    }
}
