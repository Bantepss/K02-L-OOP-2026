package nangorblast.gui;

import java.util.ArrayList;
import java.util.List;

import javax.swing.SwingUtilities;

import nangorblast.engine.GameState;
import nangorblast.engine.GameWorld;
import nangorblast.engine.RenderPort;

/** Adapter RenderPort untuk Swing: engine tidak perlu tahu bahwa tampilannya grafis. */
class GuiView implements RenderPort {
    private final GamePanel panel;

    GuiView(GamePanel panel) {
        this.panel = panel;
    }

    @Override
    public long frameMillis() {
        return 25;
    }

    @Override
    public void render(GameWorld world) {
        Snapshot snapshot = Snapshot.of(world);
        SwingUtilities.invokeLater(() -> panel.show(snapshot));
    }

    @Override
    public void renderPauseMenu(List<String> options, int selectedIndex) {
        List<String> lines = new ArrayList<>();
        lines.add("JEDA");
        for (int i = 0; i < options.size(); i++) {
            lines.add((i == selectedIndex ? "> " : "  ") + options.get(i));
        }
        lines.add("W/S pilih, Enter konfirmasi");
        SwingUtilities.invokeLater(() -> panel.showOverlay(lines));
    }

    @Override
    public void renderGameOver(GameState result, int finalScore) {
        List<String> lines = List.of(result == GameState.WIN ? "KAMU MENANG!" : "GAME OVER",
                "Score akhir: " + finalScore, "Tekan Enter untuk kembali ke menu");
        SwingUtilities.invokeLater(() -> panel.showOverlay(lines));
    }
}
