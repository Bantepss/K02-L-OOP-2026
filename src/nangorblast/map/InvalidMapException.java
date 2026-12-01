package nangorblast.map;

// Exception khusus jika file map tidak memenuhi aturan validasi

public class InvalidMapException extends Exception {
    public InvalidMapException(String message) {
        super(message);
    }

    public InvalidMapException(String message, Throwable cause) {
        super(message, cause);
    }
}