package nangorblast.audio;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.LineEvent;

/**
 * Memutar efek suara dan lagu latar. Semua pemutaran berjalan di satu thread sendiri
 * ("AudioThread"), jadi pemanggil di game loop tidak pernah menunggu perangkat audio
 * dan tidak ada risiko deadlock dengan world lock.
 *
 * Bila perangkat audio tidak ada atau gagal dibuka, suara dimatikan sekali dengan
 * satu catatan log dan permainan tetap berjalan. Suara juga bisa dimatikan dengan
 * -Dnangorblast.mute=true atau variabel lingkungan NANGOR_MUTE.
 */
public final class AudioPlayer {
    private static final System.Logger LOG = System.getLogger(AudioPlayer.class.getName());
    private static final AudioPlayer INSTANCE = new AudioPlayer();

    private final ExecutorService worker = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "AudioThread");
        thread.setDaemon(true);
        return thread;
    });
    private volatile boolean enabled =
            !Boolean.getBoolean("nangorblast.mute") && System.getenv("NANGOR_MUTE") == null;
    private Clip music;

    private AudioPlayer() {
    }

    public static AudioPlayer get() {
        return INSTANCE;
    }

    public void play(SoundEffect effect) {
        if (!enabled) {
            return;
        }
        worker.execute(() -> {
            try {
                byte[] pcm = effect.pcm();
                Clip clip = AudioSystem.getClip();
                clip.open(Synth.FORMAT, pcm, 0, pcm.length);
                clip.addLineListener(event -> {
                    if (event.getType() == LineEvent.Type.STOP) {
                        clip.close();
                    }
                });
                clip.start();
            } catch (Exception e) {
                disable(e);
            }
        });
    }

    /** Memulai lagu latar dari awal. Tidak berefek bila sudah berputar. */
    public void startMusic() {
        if (!enabled) {
            return;
        }
        worker.execute(() -> {
            try {
                if (music != null && music.isRunning()) {
                    return;
                }
                byte[] pcm = Music.render();
                music = AudioSystem.getClip();
                music.open(Synth.FORMAT, pcm, 0, pcm.length);
                music.loop(Clip.LOOP_CONTINUOUSLY);
            } catch (Exception e) {
                disable(e);
            }
        });
    }

    public void stopMusic() {
        worker.execute(() -> {
            if (music != null) {
                music.stop();
                music.close();
                music = null;
            }
        });
    }

    public boolean isEnabled() {
        return enabled;
    }

    private void disable(Exception cause) {
        if (enabled) {
            enabled = false;
            LOG.log(System.Logger.Level.WARNING, "Suara dimatikan: {0}", cause.toString());
        }
    }
}
