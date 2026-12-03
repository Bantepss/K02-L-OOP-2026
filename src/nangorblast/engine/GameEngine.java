package nangorblast.engine;

import java.util.List;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

import nangorblast.audio.AudioPlayer;
import nangorblast.audio.SoundEffect;
import nangorblast.input.InputAction;

/**
 * Mengatur siklus permainan: state (menu, bermain, jeda, selesai) dan keempat thread
 * game loop (input, enemy, bomb dan map, render) (F00, F09.2 sampai F09.5).
 *
 * Seluruh operasi memakai world lock yang sama dengan game loop, jadi perpindahan state
 * dan tick tidak pernah berjalan bersamaan.
 */
public class GameEngine {
    private static final System.Logger LOG = System.getLogger(GameEngine.class.getName());

    private final GameWorld world;
    private final RenderPort renderer;
    private volatile String mapPath;
    private final List<GameLoopWorker> workers;
    private final ReentrantLock lock;
    private final Condition menuReached;
    private volatile GameStateHandler stateHandler = new MenuState();
    private volatile String lastError;
    private boolean shutdown;

    public GameEngine(GameWorld world, InputPort input, RenderPort renderer, String mapPath) {
        this.world = world;
        this.renderer = renderer;
        this.mapPath = mapPath;
        this.lock = world.getLock();
        this.menuReached = lock.newCondition();
        ExplosionResolver resolver = new ExplosionResolver(world);
        this.workers = List.of(
                new InputLoop(world, input, this),
                new EnemyLoop(world, this::checkGameOver),
                new BombMapLoop(world, resolver, this::checkGameOver),
                new RenderLoop(world, renderer, this));
    }

    /** Menyalakan keempat thread. Thread enemy dan bomb baru bekerja setelah permainan dimulai. */
    public void start() {
        pauseWorkers();
        workers.forEach(GameLoopWorker::start);
    }

    // ---------------------------------------------------------------- siklus permainan

    /**
     * Menginisialisasi permainan lalu masuk ke state PLAYING (F00.2).
     * @return false bila map tidak valid; pesan kesalahan ada di {@link #getLastError()}
     */
    public boolean startGame() {
        return startGame(1);
    }

    /** @param players 1 untuk permainan biasa, 2 untuk co-op (B04) */
    public boolean startGame(int players) {
        lock.lock();
        try {
            pauseWorkers();
            world.setPlayerCount(players);
            try {
                world.initialize(mapPath);
            } catch (GameInitException e) {
                lastError = e.getMessage();
                LOG.log(System.Logger.Level.ERROR, "Permainan tidak dimulai: {0}", e.getMessage());
                changeState(new MenuState());
                return false;
            }
            lastError = null;
            changeState(new PlayingState(this));
            resumeWorkers();
            return true;
        } finally {
            lock.unlock();
        }
    }

    public void pauseGame() {
        lock.lock();
        try {
            if (getGameState() == GameState.PLAYING) {
                pauseWorkers();
                changeState(new PausedState(this));
            }
        } finally {
            lock.unlock();
        }
    }

    public void resumeGame() {
        lock.lock();
        try {
            if (getGameState() == GameState.PAUSED) {
                changeState(new PlayingState(this));
                resumeWorkers();
            }
        } finally {
            lock.unlock();
        }
    }

    /** Restart (F00.4): semua kondisi dikembalikan ke awal dan permainan langsung berjalan. */
    public void restartGame() {
        lock.lock();
        try {
            pauseWorkers();
            try {
                world.reset();
            } catch (GameInitException e) {
                lastError = e.getMessage();
                LOG.log(System.Logger.Level.ERROR, "Restart gagal: {0}", e.getMessage());
                changeState(new MenuState());
                return;
            }
            changeState(new PlayingState(this));
            resumeWorkers();
        } finally {
            lock.unlock();
        }
    }

    public void returnToMenu() {
        lock.lock();
        try {
            pauseWorkers();
            changeState(new MenuState());
        } finally {
            lock.unlock();
        }
    }

    public void handleInput(InputAction action) {
        lock.lock();
        try {
            stateHandler.handleInput(action);
        } finally {
            lock.unlock();
        }
    }

    /**
     * Memeriksa kondisi akhir (F09.4). WIN bila semua musuh dan boss kalah dan player
     * berada di pintu keluar; LOSE bila nyawa habis atau timer mencapai 0.
     */
    public void checkGameOver() {
        lock.lock();
        try {
            if (getGameState() != GameState.PLAYING) {
                return;
            }
            if (world.isPlayerDefeated() || world.getTimer().isExpired()) {
                finish(GameState.LOSE);
            } else if (world.areAllEnemiesDefeated() && world.isPlayerAtExit()) {
                world.getScore().applyWinBonus(world.getTotalLives(),
                        world.getTimer().getRemainingSeconds());
                finish(GameState.WIN);
            }
        } finally {
            lock.unlock();
        }
    }

    private void finish(GameState result) {
        pauseWorkers();
        LOG.log(System.Logger.Level.INFO, "Permainan selesai: {0}, score {1}", result, world.getScore().getValue());
        changeState(new GameOverState(this, result, world.getScore().getValue()));
        AudioPlayer.get().play(result == GameState.WIN ? SoundEffect.WIN : SoundEffect.LOSE);
    }

    /** Berpindah state: exit() state lama, lalu enter() state baru. */
    public void changeState(GameStateHandler next) {
        lock.lock();
        try {
            stateHandler.exit();
            stateHandler = next;
            next.enter();
            // Lagu latar hanya berputar saat PLAYING; jeda, menu, dan layar akhir menghentikannya.
            if (next.getState() == GameState.PLAYING) {
                AudioPlayer.get().startMusic();
            } else {
                AudioPlayer.get().stopMusic();
            }
            if (next.getState() == GameState.MENU) {
                menuReached.signalAll();
            }
        } finally {
            lock.unlock();
        }
    }

    /** Menunggu sampai permainan kembali ke menu (atau engine dimatikan). Dipakai oleh Main. */
    public void waitForMenu() {
        lock.lock();
        try {
            while (getGameState() != GameState.MENU && !shutdown) {
                menuReached.awaitUninterruptibly();
            }
        } finally {
            lock.unlock();
        }
    }

    public void shutdown() {
        lock.lock();
        try {
            shutdown = true;
            menuReached.signalAll();
        } finally {
            lock.unlock();
        }
        // Dihentikan di luar lock: thread worker mungkin sedang menunggu lock yang sama.
        workers.forEach(GameLoopWorker::stop);
    }

    private void pauseWorkers() {
        workers.forEach(GameLoopWorker::pause);
    }

    private void resumeWorkers() {
        workers.forEach(GameLoopWorker::resume);
    }

    /** Map yang dipakai pada permainan berikutnya (B03). */
    public void setMapPath(String mapPath) { this.mapPath = mapPath; }
    public String getMapPath() { return mapPath; }
    public GameState getGameState() { return stateHandler.getState(); }
    public GameStateHandler getStateHandler() { return stateHandler; }
    public GameWorld getWorld() { return world; }
    public RenderPort getRenderer() { return renderer; }
    public String getLastError() { return lastError; }
    public List<GameLoopWorker> getWorkers() { return workers; }
}
