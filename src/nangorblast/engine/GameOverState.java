package nangorblast.engine;

import nangorblast.input.InputAction;

/** Kondisi WIN atau LOSE: menampilkan score akhir lalu kembali ke menu (F09.4). */
public class GameOverState implements GameStateHandler {
    private final GameEngine engine;
    private final GameState result;
    private final int finalScore;

    public GameOverState(GameEngine engine, GameState result, int finalScore) {
        if (!result.isFinished()) {
            throw new IllegalArgumentException("Hasil akhir harus WIN atau LOSE, bukan " + result);
        }
        this.engine = engine;
        this.result = result;
        this.finalScore = finalScore;
    }

    @Override
    public void enter() {
        engine.getRenderer().renderGameOver(result, finalScore);
    }

    @Override
    public void exit() {
    }

    @Override
    public void handleInput(InputAction action) {
        if (action == InputAction.CONFIRM || action == InputAction.BACK) {
            engine.returnToMenu();
        }
    }

    public int getFinalScore() {
        return finalScore;
    }

    @Override
    public GameState getState() {
        return result;
    }
}
