package nangorblast.input;

public final class InputValidator {

    private InputValidator() {
    }

    public static InputAction validate(char key) throws InvalidInputException {
        return switch (Character.toLowerCase(key)) {
            case 'w' -> InputAction.MOVE_UP;
            case 'a' -> InputAction.MOVE_LEFT;
            case 's' -> InputAction.MOVE_DOWN;
            case 'd' -> InputAction.MOVE_RIGHT;
            case ' ' -> InputAction.PLACE_BOMB;
            case '1' -> InputAction.SELECT_NORMAL_BOMB;
            case '2' -> InputAction.SELECT_PUMPED_BOMB;
            case '3' -> InputAction.SELECT_REMOTE_BOMB;
            case 'e' -> InputAction.DETONATE;
            case 'p' -> InputAction.PAUSE;
            case 'i' -> InputAction.P2_MOVE_UP;
            case 'j' -> InputAction.P2_MOVE_LEFT;
            case 'k' -> InputAction.P2_MOVE_DOWN;
            case 'l' -> InputAction.P2_MOVE_RIGHT;
            case 'm' -> InputAction.P2_PLACE_BOMB;
            case '8' -> InputAction.P2_SELECT_NORMAL_BOMB;
            case '9' -> InputAction.P2_SELECT_PUMPED_BOMB;
            case '0' -> InputAction.P2_SELECT_REMOTE_BOMB;
            case 'u' -> InputAction.P2_DETONATE;
            case '\n', '\r' -> InputAction.CONFIRM;
            case 'q', '\u001B' -> InputAction.BACK;
            default -> throw new InvalidInputException();
        };
    }
}
