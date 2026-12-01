package nangorblast.engine;

/** Kondisi permainan (F09.2). */
public enum GameState {
    MENU, PLAYING, PAUSED, WIN, LOSE;

    /** WIN atau LOSE: permainan sudah berakhir. */
    public boolean isFinished() {
        return this == WIN || this == LOSE;
    }
}
