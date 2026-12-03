package nangorblast.engine;

import java.util.List;

import nangorblast.input.InputAction;

/** Kondisi PAUSED: proses permainan berhenti; pemain memilih lanjut, restart, atau kembali ke menu (F09.5). */
public class PausedState implements GameStateHandler {
    static final List<String> OPTIONS = List.of("Lanjutkan", "Restart", "Kembali ke Menu");

    private final GameEngine engine;
    private int selectedIndex;

    public PausedState(GameEngine engine) {
        this.engine = engine;
    }

    @Override
    public void enter() {
        selectedIndex = 0;
        drawPauseMenu();
    }

    @Override
    public void exit() {
    }

    @Override
    public void handleInput(InputAction action) {
        switch (action) {
            case MENU_UP, MOVE_UP -> {
                selectedIndex = (selectedIndex - 1 + OPTIONS.size()) % OPTIONS.size();
                drawPauseMenu();
            }
            case MENU_DOWN, MOVE_DOWN -> {
                selectedIndex = (selectedIndex + 1) % OPTIONS.size();
                drawPauseMenu();
            }
            case CONFIRM -> {
                switch (selectedIndex) {
                    case 0 -> engine.resumeGame();
                    case 1 -> engine.restartGame();
                    default -> engine.returnToMenu();
                }
            }
            case PAUSE, BACK -> engine.resumeGame();
            default -> { }
        }
    }

    private void drawPauseMenu() {
        engine.getRenderer().renderPauseMenu(OPTIONS, selectedIndex);
    }

    int getSelectedIndex() {
        return selectedIndex;
    }

    @Override
    public GameState getState() {
        return GameState.PAUSED;
    }
}
