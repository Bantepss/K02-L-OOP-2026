package nangorblast.engine;

import nangorblast.input.InputAction;

/** Membaca input keyboard dan meneruskannya ke state yang aktif (F09.3 User Input). */
public class InputLoop extends GameLoopWorker {
    private final InputPort input;
    private final GameEngine engine;

    public InputLoop(GameWorld world, InputPort input, GameEngine engine) {
        super("InputLoop", 20, world, false);
        this.input = input;
        this.engine = engine;
    }

    @Override
    protected void tick(double deltaTime) {
        // Di menu utama input dibaca oleh menu itu sendiri, bukan oleh game.
        if (engine.getGameState() == GameState.MENU) {
            return;
        }
        InputAction action = input.pollAction();
        if (action != null) {
            engine.handleInput(action);
        }
    }
}
