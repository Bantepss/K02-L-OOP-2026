package nangorblast.input;

public class InvalidInputException extends Exception {

    public InvalidInputException() {
        super("Tombol tidak dikenali");
    }

    public InvalidInputException(String message) {
        super(message);
    }
}