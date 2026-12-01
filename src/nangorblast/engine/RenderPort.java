package nangorblast.engine;

import java.util.List;

/** Tampilan CLI. Dipenuhi oleh Renderer milik Nasywa. */
public interface RenderPort {

    /** Menggambar map, entity, dan HUD (nyawa, score, timer, jenis bomb). */
    void render(GameWorld world);

    void renderPauseMenu(List<String> options, int selectedIndex);

    void renderGameOver(GameState result, int finalScore);
}
