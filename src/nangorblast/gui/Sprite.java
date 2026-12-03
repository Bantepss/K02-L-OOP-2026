package nangorblast.gui;

/** Jenis gambar pada satu tile; dipakai bersama oleh tampilan permainan dan Map Maker. */
public enum Sprite {
    FLOOR('.', "Lantai"),
    WALL('#', "Dinding"),
    BOX('D', "Box"),
    PLAYER('P', "Player"),
    ENEMY('E', "Musuh"),
    BOSS('B', "Boss"),
    EXIT('X', "Pintu keluar"),
    SWITCH('S', "Switch"),
    GATE_CLOSED('G', "Gate"),
    LASER_ON('L', "Laser"),
    POWER_BOMB('+', "Bomb Up"),
    POWER_FIRE('f', "Fire Up"),
    POWER_SPEED('s', "Speed Up"),
    POWER_REMOTE('r', "Remote"),
    POWER_HEART('h', "Heart"),
    // hanya muncul saat permainan berjalan
    PLAYER_TWO('2', "Player 2"),
    GATE_OPEN('g', "Gate terbuka"),
    LASER_WARNING('!', "Laser akan aktif"),
    BOMB_NORMAL('o', "Bomb"),
    BOMB_PUMPED('O', "Pumped Bomb"),
    BOMB_REMOTE('@', "Remote Bomb"),
    BLAST('*', "Ledakan"),
    WARNING('!', "Peringatan boss"),
    BOSS_ALTAIR('B', "Altair");

    private final char symbol;
    private final String label;

    Sprite(char symbol, String label) {
        this.symbol = symbol;
        this.label = label;
    }

    public char symbol() {
        return symbol;
    }

    public String label() {
        return label;
    }

    /** Sprite yang dapat diletakkan pada map (berdasarkan simbol file map). */
    public static Sprite fromMapSymbol(char symbol) {
        for (Sprite sprite : values()) {
            if (sprite.symbol == symbol && sprite.ordinal() <= POWER_HEART.ordinal()) {
                return sprite;
            }
        }
        return FLOOR;
    }
}
