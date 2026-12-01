package nangorblast.engine;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Thread bernama yang menjalankan tick() secara berkala (F09.3). Template Method:
 * subclass hanya mengisi tick(). Setiap tick berjalan di dalam world lock.
 */
public abstract class GameLoopWorker implements Runnable {
    private static final System.Logger LOG = System.getLogger(GameLoopWorker.class.getName());
    /** Batas delta agar loncatan waktu (misalnya setelah jeda) tidak merusak simulasi. */
    private static final double MAX_DELTA = 0.25;

    private final String name;
    private final long tickIntervalMs;
    private final boolean pausable;
    private final AtomicBoolean running = new AtomicBoolean(false);
    private volatile boolean paused;
    private Thread thread;
    protected final GameWorld world;

    protected GameLoopWorker(String name, long tickIntervalMs, GameWorld world, boolean pausable) {
        this.name = name;
        this.tickIntervalMs = tickIntervalMs;
        this.world = world;
        this.pausable = pausable;
    }

    public synchronized void start() {
        if (running.compareAndSet(false, true)) {
            thread = new Thread(this, name);
            thread.setDaemon(true);
            thread.start();
        }
    }

    /** Menjeda tick. Worker yang tidak pausable (input dan render) tetap berjalan. */
    public void pause() {
        if (pausable) {
            paused = true;
        }
    }

    public void resume() {
        paused = false;
    }

    public void stop() {
        running.set(false);
        Thread t;
        synchronized (this) {
            t = thread;
        }
        if (t != null && t != Thread.currentThread()) {
            t.interrupt();
            try {
                t.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    @Override
    public void run() {
        long last = System.nanoTime();
        while (running.get()) {
            long now = System.nanoTime();
            double delta = Math.min(MAX_DELTA, (now - last) / 1_000_000_000.0);
            last = now;
            if (!paused) {
                world.getLock().lock();
                try {
                    tick(delta);
                } catch (RuntimeException e) {
                    LOG.log(System.Logger.Level.ERROR, "Tick gagal pada thread " + name, e);
                } finally {
                    world.getLock().unlock();
                }
            }
            try {
                Thread.sleep(tickIntervalMs);
            } catch (InterruptedException e) {
                if (!running.get()) {
                    return;
                }
            }
        }
    }

    protected abstract void tick(double deltaTime);

    public String getName() { return name; }
    public boolean isPaused() { return paused; }
    public boolean isRunning() { return running.get(); }
}
