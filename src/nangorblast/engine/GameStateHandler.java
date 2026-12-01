package nangorblast.engine;

import nangorblast.input.InputAction;

/** Design pattern State: setiap kondisi permainan menangani input dengan caranya sendiri. */
public interface GameStateHandler {

    void enter();

    void exit();

    void handleInput(InputAction action);

    GameState getState();
}
