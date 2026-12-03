package nangorblast.engine;

/** Menampilkan kondisi map terbaru selama permainan berjalan (F09.3 Print Map). */
public class RenderLoop extends GameLoopWorker {
    private final RenderPort renderer;
    private final GameEngine engine;

    public RenderLoop(GameWorld world, RenderPort renderer, GameEngine engine) {
        super("RenderLoop", renderer.frameMillis(), world, false);
        this.renderer = renderer;
        this.engine = engine;
    }

    @Override
    protected void tick(double deltaTime) {
        // Layar jeda dan layar akhir menggambar dirinya sendiri satu kali.
        if (engine.getGameState() == GameState.PLAYING && world.isInitialized()) {
            renderer.render(world);
        }
    }
}
