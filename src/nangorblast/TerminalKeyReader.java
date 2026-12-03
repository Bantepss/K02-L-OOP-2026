package nangorblast;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import nangorblast.input.InputHandler;

/**
 * Membaca keyboard secara real-time lalu meneruskannya ke InputHandler.
 *
 * Di Linux dan macOS terminal dipindahkan ke mode tanpa buffer baris lewat stty, sehingga
 * tombol diterima tanpa menekan Enter; pengaturan semula selalu dikembalikan saat program
 * berakhir (termasuk lewat Ctrl+C). Bila stty tidak tersedia, input dibaca per baris.
 */
public class TerminalKeyReader implements AutoCloseable {
    private static final int ESCAPE = 27;

    private final InputHandler input;
    private final InputStream in;
    private final Runnable onEndOfInput;
    private final Thread restoreHook = new Thread(this::restoreTerminal, "RestoreTerminal");
    private String savedSettings;

    public TerminalKeyReader(InputHandler input, InputStream in, Runnable onEndOfInput) {
        this.input = input;
        this.in = in;
        this.onEndOfInput = onEndOfInput;
    }

    public void start() {
        String current = stty("-g");
        boolean raw = false;
        if (current != null && !current.isBlank()) {
            savedSettings = current.trim();
            Runtime.getRuntime().addShutdownHook(restoreHook);
            raw = stty("-icanon -echo min 1 time 0") != null;
        }
        Thread thread = new Thread(raw ? this::readKeys : this::readLines, "KeyReader");
        thread.setDaemon(true);
        thread.start();
    }

    private void readKeys() {
        try {
            int c;
            while ((c = in.read()) != -1) {
                if (c == ESCAPE) {
                    readEscapeSequence();
                } else {
                    input.submitKey((char) c);
                }
            }
        } catch (IOException e) {
            System.getLogger(TerminalKeyReader.class.getName())
                    .log(System.Logger.Level.ERROR, "Keyboard tidak dapat dibaca", e);
        }
        onEndOfInput.run();
    }

    /** Tombol panah dikirim sebagai ESC [ A..D; ESC sendirian berarti kembali. */
    private void readEscapeSequence() throws IOException {
        try {
            Thread.sleep(20);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        if (in.available() < 2) {
            input.submitKey((char) ESCAPE);
            return;
        }
        if (in.read() != '[') {
            return;
        }
        switch (in.read()) {
            case 'A' -> input.submitKey('w');
            case 'B' -> input.submitKey('s');
            case 'C' -> input.submitKey('d');
            case 'D' -> input.submitKey('a');
            default -> { }
        }
    }

    /** Cadangan tanpa mode raw: baris kosong berarti Enter, selain itu setiap karakter adalah tombol. */
    private void readLines() {
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty()) {
                    input.submitKey('\n');
                }
                for (char key : line.toCharArray()) {
                    input.submitKey(key);
                }
            }
        } catch (IOException e) {
            System.getLogger(TerminalKeyReader.class.getName())
                    .log(System.Logger.Level.ERROR, "Keyboard tidak dapat dibaca", e);
        }
        onEndOfInput.run();
    }

    /** Menjalankan stty pada terminal pengendali; null bila gagal. */
    private static String stty(String arguments) {
        try {
            Process process = new ProcessBuilder("sh", "-c", "stty " + arguments + " < /dev/tty")
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            return process.waitFor() == 0 ? output : null;
        } catch (IOException e) {
            return null;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        }
    }

    private void restoreTerminal() {
        if (savedSettings != null) {
            stty(savedSettings);
        }
    }

    @Override
    public void close() {
        restoreTerminal();
    }
}
