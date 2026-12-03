package nangorblast.ui;

import java.util.List;
import java.util.Map;

/**
 * Gaya visual bertema pixel untuk tampilan terminal: palet warna terbatas (ANSI 256),
 * tile dua karakter berlatar warna, bingkai garis ganda, dan judul huruf blok.
 *
 * Setiap objek punya huruf yang berbeda, jadi permainan tetap terbaca tanpa warna.
 * Bila variabel lingkungan NO_COLOR diset, semua kode warna dibuang.
 */
public final class Pixel {
    private static final boolean COLOR = System.getenv("NO_COLOR") == null;
    private static final String RESET = "\033[0m";
    private static final String HOME_REDRAW = "\033[H";
    private static final String CLEAR_BELOW = "\033[J";
    private static final String CLEAR_LINE = "\033[K";

    // Palet terbatas, indeks warna ANSI 256.
    public static final int INK = 231;
    public static final int DARK = 16;
    public static final int MUTED = 245;
    public static final int FLOOR_A = 235;
    public static final int FLOOR_B = 236;
    public static final int WALL = 60;
    public static final int AMBER = 214;
    public static final int RED = 196;
    public static final int GREEN = 46;
    public static final int CYAN = 51;
    public static final int GOLD = 226;

    /** Lebar bagian dalam bingkai, sama dengan lebar map 14 tile x 2 karakter. */
    public static final int INNER_WIDTH = 28;

    private static final Map<Character, String[]> FONT = Map.of(
            'A', new String[] {" ███ ", "█   █", "█████", "█   █", "█   █"},
            'B', new String[] {"████ ", "█   █", "████ ", "█   █", "████ "},
            'G', new String[] {" ████", "█    ", "█  ██", "█   █", " ████"},
            'L', new String[] {"█    ", "█    ", "█    ", "█    ", "█████"},
            'N', new String[] {"█   █", "██  █", "█ █ █", "█  ██", "█   █"},
            'O', new String[] {" ███ ", "█   █", "█   █", "█   █", " ███ "},
            'R', new String[] {"████ ", "█   █", "████ ", "█  █ ", "█   █"},
            'S', new String[] {" ████", "█    ", " ███ ", "    █", "████ "},
            'T', new String[] {"█████", "  █  ", "  █  ", "  █  ", "  █  "});

    private Pixel() {
    }

    // ---------------------------------------------------------------- warna

    public static String paint(String text, int fg) {
        return COLOR ? "\033[38;5;" + fg + "m" + text + RESET : text;
    }

    public static String paint(String text, int fg, int bg) {
        return COLOR ? "\033[38;5;" + fg + ";48;5;" + bg + "m" + text + RESET : text;
    }

    public static String bold(String text, int fg, int bg) {
        return COLOR ? "\033[1;38;5;" + fg + ";48;5;" + bg + "m" + text + RESET : text;
    }

    /** Tile dua karakter. Di mode tanpa warna hanya dua karakter itu yang tampil. */
    public static String tile(String glyph, int fg, int bg) {
        return bold(glyph, fg, bg);
    }

    /** Lantai berpetak catur supaya map terasa seperti grid piksel. */
    public static String floor(int x, int y) {
        return paint("· ", 239, (x + y) % 2 == 0 ? FLOOR_A : FLOOR_B);
    }

    // ---------------------------------------------------------------- layar

    /** Awal setiap frame: kursor ke kiri atas tanpa menghapus layar, supaya tidak berkedip. */
    public static String frameStart() {
        return HOME_REDRAW;
    }

    /** Akhir setiap frame: hapus sisa layar di bawah frame sebelumnya. */
    public static String frameEnd() {
        return CLEAR_BELOW;
    }

    /** Satu baris layar yang menghapus sisa baris lama di sebelah kanan. */
    public static void line(StringBuilder sb, String text) {
        sb.append(text).append(CLEAR_LINE).append('\n');
    }

    // ---------------------------------------------------------------- bingkai

    public static String top(int color) {
        return paint("╔" + "═".repeat(INNER_WIDTH) + "╗", color);
    }

    public static String bottom(int color) {
        return paint("╚" + "═".repeat(INNER_WIDTH) + "╝", color);
    }

    public static String divider(int color) {
        return paint("╠" + "═".repeat(INNER_WIDTH) + "╣", color);
    }

    /** Isi satu baris bingkai dengan padding sesuai lebar yang terlihat. */
    public static String row(String content, int color) {
        int padding = Math.max(0, INNER_WIDTH - visibleLength(content));
        return paint("║", color) + content + " ".repeat(padding) + paint("║", color);
    }

    public static String center(String content) {
        int total = Math.max(0, INNER_WIDTH - visibleLength(content));
        int left = total / 2;
        return " ".repeat(left) + content;
    }

    /** Panjang teks tanpa kode warna ANSI. */
    public static int visibleLength(String text) {
        return text.replaceAll("\033\\[[0-9;]*[A-Za-z]", "").length();
    }

    // ---------------------------------------------------------------- judul

    /** Judul NANGOR BLAST dari huruf blok 5x5. */
    public static List<String> banner() {
        return List.of(
                bannerWord("NANGOR", AMBER, 0),
                bannerWord("NANGOR", AMBER, 1),
                bannerWord("NANGOR", AMBER, 2),
                bannerWord("NANGOR", AMBER, 3),
                bannerWord("NANGOR", AMBER, 4),
                "",
                bannerWord("BLAST", RED, 0),
                bannerWord("BLAST", RED, 1),
                bannerWord("BLAST", RED, 2),
                bannerWord("BLAST", RED, 3),
                bannerWord("BLAST", RED, 4));
    }

    private static String bannerWord(String word, int color, int row) {
        StringBuilder sb = new StringBuilder();
        for (char c : word.toCharArray()) {
            sb.append(FONT.get(c)[row]).append(' ');
        }
        return paint(sb.toString().stripTrailing(), color);
    }
}
