package nangorblast.engine;

import nangorblast.input.InputAction;

/** Kondisi MENU: permainan belum berjalan. Menu utama dikelola oleh modul menu (F09.1). */
public class MenuState implements GameStateHandler {

    @Override
    public void enter() {
    }

    @Override
    public void exit() {
    }

    @Override
    public void handleInput(InputAction action) {
    }

    @Override
    public GameState getState() {
        return GameState.MENU;
    }
}
