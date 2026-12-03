package nangorblast.engine;

import nangorblast.bomb.BombType;
import nangorblast.common.Direction;
import nangorblast.input.InputAction;

/** Kondisi PLAYING: input pemain diterapkan ke player dan bomb (F01, F02). */
public class PlayingState implements GameStateHandler {
    private final GameEngine engine;

    public PlayingState(GameEngine engine) {
        this.engine = engine;
    }

    @Override
    public void enter() {
    }

    @Override
    public void exit() {
    }

    @Override
    public void handleInput(InputAction action) {
        if (action == InputAction.PAUSE) {
            engine.pauseGame();
            return;
        }
        applyToPlayer(action);
        engine.checkGameOver();
    }

    private void applyToPlayer(InputAction action) {
        GameWorld world = engine.getWorld();
        switch (action) {
            case MOVE_UP -> world.movePlayer(Direction.UP);
            case MOVE_DOWN -> world.movePlayer(Direction.DOWN);
            case MOVE_LEFT -> world.movePlayer(Direction.LEFT);
            case MOVE_RIGHT -> world.movePlayer(Direction.RIGHT);
            case PLACE_BOMB -> world.placeBomb();
            case SELECT_NORMAL_BOMB -> world.selectBomb(BombType.NORMAL);
            case SELECT_PUMPED_BOMB -> world.selectBomb(BombType.PUMPED);
            case SELECT_REMOTE_BOMB -> world.selectBomb(BombType.REMOTE);
            case DETONATE -> world.detonateRemoteBombs();
            case P2_MOVE_UP -> world.movePlayer(1, Direction.UP);
            case P2_MOVE_DOWN -> world.movePlayer(1, Direction.DOWN);
            case P2_MOVE_LEFT -> world.movePlayer(1, Direction.LEFT);
            case P2_MOVE_RIGHT -> world.movePlayer(1, Direction.RIGHT);
            case P2_PLACE_BOMB -> world.placeBomb(1);
            case P2_SELECT_NORMAL_BOMB -> world.selectBomb(1, BombType.NORMAL);
            case P2_SELECT_PUMPED_BOMB -> world.selectBomb(1, BombType.PUMPED);
            case P2_SELECT_REMOTE_BOMB -> world.selectBomb(1, BombType.REMOTE);
            case P2_DETONATE -> world.detonateRemoteBombs(1);
            default -> { }
        }
    }

    @Override
    public GameState getState() {
        return GameState.PLAYING;
    }
}
