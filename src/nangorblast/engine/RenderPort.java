package nangorblast.engine;

import java.util.List;

/** Tampilan CLI. Dipenuhi oleh Renderer milik Nasywa. */
public interface RenderPort {

    /** Menggambar map, entity, dan HUD (nyawa, score, timer, jenis bomb). */
    void render(GameWorld world);

    /** Jeda antar frame. CLI cukup 10 fps; tampilan grafis boleh meminta lebih sering. */
    default long frameMillis() {
        return 100;
    }

    void renderPauseMenu(List<String> options, int selectedIndex);

    void renderGameOver(GameState result, int finalScore);
}
