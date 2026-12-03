package nangorblast.audio;

import java.util.ArrayList;
import java.util.List;

/**
 * Efek suara permainan. Setiap efek adalah urutan nada pendek bergaya 8 bit
 * dan dibuat dari kode, jadi tidak ada file audio yang perlu dikelola.
 */
public enum SoundEffect {
    BOMB_PLACED(List.of(Tone.slide(330, 220, 90))),
    EXPLOSION(List.of(
            Tone.noise(380, 0.55),
            Tone.slide(120, 40, 200))),
    POWER_UP(List.of(
            Tone.square(523, 70), Tone.square(659, 70),
            Tone.square(784, 70), Tone.square(1047, 150))),
    PLAYER_HURT(List.of(Tone.slide(440, 110, 320))),
    ENEMY_DEFEATED(List.of(
            Tone.square(784, 60), Tone.square(988, 60), Tone.square(1319, 130))),
    WIN(List.of(
            Tone.square(523, 120), Tone.square(659, 120), Tone.square(784, 120),
            Tone.square(1047, 260), Tone.rest(60), Tone.square(784, 120),
            Tone.square(1047, 420))),
    LOSE(List.of(
            Tone.square(392, 220), Tone.square(330, 220),
            Tone.square(262, 220), Tone.slide(196, 98, 600)));

    private final List<Tone> tones;
    private byte[] pcm;

    SoundEffect(List<Tone> tones) {
        this.tones = new ArrayList<>(tones);
    }

    /** Data PCM efek ini; dibuat sekali lalu disimpan. */
    synchronized byte[] pcm() {
        if (pcm == null) {
            pcm = Synth.render(tones);
        }
        return pcm;
    }
}
