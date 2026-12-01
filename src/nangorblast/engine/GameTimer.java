package nangorblast.engine;

/** Hitung mundur waktu permainan (F00.2: mulai dari 300 detik). */
public class GameTimer {
    public static final int INITIAL_SECONDS = 300;

    private double remainingSeconds = INITIAL_SECONDS;

    public synchronized void tick(double deltaTime) {
        remainingSeconds = Math.max(0, remainingSeconds - deltaTime);
    }

    public synchronized void reset() {
        remainingSeconds = INITIAL_SECONDS;
    }

    /** Sisa waktu dibulatkan ke atas agar HUD tidak menampilkan 0 sebelum waktu benar-benar habis. */
    public synchronized int getRemainingSeconds() {
        return (int) Math.ceil(remainingSeconds);
    }

    public synchronized boolean isExpired() {
        return remainingSeconds <= 0;
    }

    /** Hanya untuk pengujian. */
    synchronized void setRemainingSeconds(double seconds) {
        remainingSeconds = seconds;
    }
}
