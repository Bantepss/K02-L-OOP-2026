package nangorblast.audio;

import java.util.List;
import java.util.Random;

import javax.sound.sampled.AudioFormat;

/**
 * Pembuat suara 8 bit: gelombang kotak, segitiga, dan noise ditulis langsung ke
 * buffer PCM 16 bit mono. Tidak butuh file audio.
 */
final class Synth {
    static final float SAMPLE_RATE = 22050f;
    static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
    private static final double FADE_SECONDS = 0.008;

    private Synth() {
    }

    /** Menyusun nada berurutan menjadi satu buffer. */
    static byte[] render(List<Tone> tones) {
        int total = 0;
        for (Tone tone : tones) {
            total += samples(tone.millis());
        }
        short[] mix = new short[total];
        int offset = 0;
        for (Tone tone : tones) {
            offset += write(tone, mix, offset);
        }
        return toBytes(mix);
    }

    /**
     * Mencampur dua suara yang berjalan bersamaan (melodi dan bass) menjadi satu buffer.
     * Panjang hasil mengikuti suara yang paling panjang.
     */
    static byte[] mix(List<Tone> lead, List<Tone> bass) {
        short[] a = toShorts(render(lead));
        short[] b = toShorts(render(bass));
        short[] out = new short[Math.max(a.length, b.length)];
        for (int i = 0; i < out.length; i++) {
            int sum = (i < a.length ? a[i] : 0) + (i < b.length ? b[i] : 0);
            out[i] = (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, sum));
        }
        return toBytes(out);
    }

    private static int samples(int millis) {
        return (int) (SAMPLE_RATE * millis / 1000.0);
    }

    /** Menulis satu nada ke buffer mulai dari offset. Mengembalikan jumlah sampel yang ditulis. */
    private static int write(Tone tone, short[] out, int offset) {
        int n = samples(tone.millis());
        Random noise = new Random(7);
        double phase = 0;
        int fade = (int) (SAMPLE_RATE * FADE_SECONDS);
        for (int i = 0; i < n && offset + i < out.length; i++) {
            double progress = (double) i / n;
            double freq = tone.frequency() + (tone.endFrequency() - tone.frequency()) * progress;
            phase += freq / SAMPLE_RATE;
            phase -= Math.floor(phase);
            double value = switch (tone.wave()) {
                case SQUARE -> phase < 0.5 ? 1.0 : -1.0;
                case TRIANGLE -> 4.0 * Math.abs(phase - 0.5) - 1.0;
                case NOISE -> noise.nextDouble() * 2.0 - 1.0;
            };
            double envelope = tone.decay() ? 1.0 - progress : 1.0;
            // Fade pendek di awal dan akhir supaya tidak ada bunyi klik.
            envelope *= Math.min(1.0, Math.min((double) i / fade, (double) (n - i) / fade));
            out[offset + i] = (short) (value * envelope * tone.volume() * Short.MAX_VALUE);
        }
        return n;
    }

    private static byte[] toBytes(short[] samples) {
        byte[] bytes = new byte[samples.length * 2];
        for (int i = 0; i < samples.length; i++) {
            bytes[2 * i] = (byte) (samples[i] & 0xFF);
            bytes[2 * i + 1] = (byte) ((samples[i] >> 8) & 0xFF);
        }
        return bytes;
    }

    private static short[] toShorts(byte[] bytes) {
        short[] samples = new short[bytes.length / 2];
        for (int i = 0; i < samples.length; i++) {
            samples[i] = (short) ((bytes[2 * i] & 0xFF) | (bytes[2 * i + 1] << 8));
        }
        return samples;
    }
}
