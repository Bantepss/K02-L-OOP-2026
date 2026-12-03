package nangorblast;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

import nangorblast.engine.GameEngine;
import nangorblast.engine.GameWorld;
import nangorblast.input.InputHandler;
import nangorblast.input.MainMenu;
import nangorblast.map.MapLoader;
import nangorblast.ui.Renderer;

/** Titik masuk program: merakit semua modul lalu menjalankan siklus menu dan permainan (F09). */
public class Main {
    private static final String DEFAULT_MAP = "config/black_fortress.txt";
    private static final String LOG_FILE = "nangorblast.log";

    public static void main(String[] args) throws InterruptedException {
        String mapPath = args.length > 0 ? args[0] : DEFAULT_MAP;
        logToFile();
        // Tampilan pixel memakai karakter blok dan garis, jadi keluaran dipaksa UTF-8.
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), false, StandardCharsets.UTF_8));

        InputHandler input = new InputHandler();
        GameWorld world = new GameWorld(new MapLoader());
        GameEngine engine = new GameEngine(world, input, new Renderer(), mapPath);
        MainMenu menu = new MainMenu(engine, input);

        try (TerminalKeyReader keys = new TerminalKeyReader(input, System.in, () -> System.exit(0))) {
            keys.start();
            engine.start();
            // run() kembali true setelah permainan dimulai, false bila pemain memilih Keluar.
            while (menu.run()) {
                engine.waitForMenu();
                input.clear();
            }
        } finally {
            engine.shutdown();
        }
    }

    /** Log ditulis ke file agar tidak merusak tampilan permainan di terminal. */
    private static void logToFile() {
        Logger root = Logger.getLogger("");
        for (Handler handler : root.getHandlers()) {
            root.removeHandler(handler);
        }
        try {
            FileHandler file = new FileHandler(LOG_FILE, true);
            file.setFormatter(new SimpleFormatter());
            root.addHandler(file);
        } catch (IOException e) {
            System.err.println("Log tidak dapat ditulis: " + e.getMessage());
        }
    }
}
