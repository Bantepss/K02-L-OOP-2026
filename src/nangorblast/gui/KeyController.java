package nangorblast.gui;

import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.BooleanSupplier;

import javax.swing.Timer;

import nangorblast.input.InputHandler;

/**
 * Controller keyboard. Tombol gerak yang ditahan diulang terus, sehingga dua pemain dapat
 * bergerak bersamaan (B04) tanpa bergantung pada key repeat sistem operasi.
 */
class KeyController {
    private static final int REPEAT_MILLIS = 60;
    private static final String MOVE_KEYS = "wasdijkl";

    private final InputHandler input;
    private final BooleanSupplier gameVisible;
    private final BooleanSupplier playing;
    private final Set<Character> held = new LinkedHashSet<>();

    KeyController(InputHandler input, BooleanSupplier gameVisible, BooleanSupplier playing) {
        this.input = input;
        this.gameVisible = gameVisible;
        this.playing = playing;
    }

    void install() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(this::dispatch);
        new Timer(REPEAT_MILLIS, e -> repeatHeldMoves()).start();
    }

    private boolean dispatch(KeyEvent event) {
        if (!gameVisible.getAsBoolean()) {
            held.clear();
            return false;
        }
        char key = translate(event.getKeyCode());
        if (key == 0) {
            return false;
        }
        if (event.getID() == KeyEvent.KEY_PRESSED && held.add(key)) {
            input.submitKey(key);
        } else if (event.getID() == KeyEvent.KEY_RELEASED) {
            held.remove(key);
        }
        return true;
    }

    private void repeatHeldMoves() {
        if (!gameVisible.getAsBoolean() || !playing.getAsBoolean()) {
            return;
        }
        for (char key : held) {
            if (MOVE_KEYS.indexOf(key) >= 0) {
                input.submitKey(key);
            }
        }
    }

    /** Mengubah kode tombol Swing menjadi karakter yang dikenali InputValidator; 0 bila diabaikan. */
    static char translate(int code) {
        return switch (code) {
            case KeyEvent.VK_UP -> 'w';
            case KeyEvent.VK_DOWN -> 's';
            case KeyEvent.VK_LEFT -> 'a';
            case KeyEvent.VK_RIGHT -> 'd';
            case KeyEvent.VK_SPACE -> ' ';
            case KeyEvent.VK_ENTER -> '\n';
            case KeyEvent.VK_ESCAPE -> 'q';
            default -> {
                if (code >= KeyEvent.VK_A && code <= KeyEvent.VK_Z) {
                    char letter = (char) ('a' + code - KeyEvent.VK_A);
                    yield "wasdepqijklmu".indexOf(letter) >= 0 ? letter : 0;
                }
                yield code >= KeyEvent.VK_0 && code <= KeyEvent.VK_9 && "12389 0".indexOf((char) code) >= 0
                        ? (char) code : 0;
            }
        };
    }
}
