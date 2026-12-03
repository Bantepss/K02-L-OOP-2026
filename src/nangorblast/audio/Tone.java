package nangorblast.audio;

/**
 * Satu nada dalam efek suara atau lagu. Frekuensi 0 berarti jeda. Bila endFrequency
 * berbeda dari frequency, nada meluncur dari frequency ke endFrequency.
 */
record Tone(double frequency, double endFrequency, int millis, Wave wave, double volume, boolean decay) {

    enum Wave { SQUARE, TRIANGLE, NOISE }

    static Tone square(double frequency, int millis) {
        return new Tone(frequency, frequency, millis, Wave.SQUARE, 0.30, false);
    }

    static Tone slide(double from, double to, int millis) {
        return new Tone(from, to, millis, Wave.SQUARE, 0.30, true);
    }

    static Tone noise(int millis, double volume) {
        return new Tone(0, 0, millis, Wave.NOISE, volume, true);
    }

    static Tone rest(int millis) {
        return new Tone(0, 0, millis, Wave.SQUARE, 0, false);
    }
}
