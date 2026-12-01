package nangorblast.engine;

/** Permainan tidak dapat dimulai, misalnya karena map tidak valid (F00.3 aturan 7). */
public class GameInitException extends Exception {

    public GameInitException(String message) {
        super(message);
    }

    public GameInitException(String message, Throwable cause) {
        super(message, cause);
    }
}
