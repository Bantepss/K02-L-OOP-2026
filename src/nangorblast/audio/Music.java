package nangorblast.audio;

import java.util.ArrayList;
import java.util.List;

/**
 * Lagu latar pendek yang diulang: progresi Am F C G Am F E E, melodi arpeggio gelombang
 * kotak di atas bass gelombang segitiga. Seluruhnya dibuat dari kode.
 */
final class Music {
    private static final int BPM = 150;
    private static final int EIGHTH_MILLIS = 60_000 / BPM / 2;

    // Nada akord untuk melodi (nomor MIDI) dan nada dasar untuk bass.
    private static final int[][] CHORDS = {
        {69, 72, 76}, {65, 69, 72}, {67, 72, 76}, {67, 71, 74},
        {69, 72, 76}, {65, 69, 72}, {64, 68, 71}, {64, 68, 71}};
    private static final int[] BASS = {45, 41, 36, 43, 45, 41, 40, 40};
    private static final int[] ARPEGGIO = {0, 1, 2, 1, 2, 1, 0, 1};

    private Music() {
    }

    static byte[] render() {
        List<Tone> lead = new ArrayList<>();
        List<Tone> bass = new ArrayList<>();
        for (int bar = 0; bar < CHORDS.length; bar++) {
            for (int step = 0; step < ARPEGGIO.length; step++) {
                lead.add(new Tone(hz(CHORDS[bar][ARPEGGIO[step]]), hz(CHORDS[bar][ARPEGGIO[step]]),
                        EIGHTH_MILLIS, Tone.Wave.SQUARE, 0.10, false));
            }
            for (int beat = 0; beat < 4; beat++) {
                bass.add(new Tone(hz(BASS[bar]), hz(BASS[bar]), EIGHTH_MILLIS * 2,
                        Tone.Wave.TRIANGLE, 0.22, false));
            }
        }
        return Synth.mix(lead, bass);
    }

    private static double hz(int midi) {
        return 440.0 * Math.pow(2.0, (midi - 69) / 12.0);
    }
}
