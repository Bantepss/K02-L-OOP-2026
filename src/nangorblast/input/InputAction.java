package nangorblast.input;

/**
 * Perintah dari pemain (F01, F02, F09). Nilainya mengikuti class diagram kelompok.
 * Dibuat oleh modul engine agar GameEngine bisa dikompilasi; pemilik modul input
 * (Defina) boleh menambahkan nilai atau memindahkan kelas ini.
 */
public enum InputAction {
    MOVE_UP, MOVE_DOWN, MOVE_LEFT, MOVE_RIGHT,
    PLACE_BOMB, SELECT_NORMAL_BOMB, SELECT_PUMPED_BOMB, SELECT_REMOTE_BOMB,
    DETONATE, PAUSE,
    MENU_UP, MENU_DOWN, CONFIRM, BACK,
    /** Tombol yang tidak dikenali; menu menampilkan pesan kesalahan (F09.1.2 aturan 6). */
    INVALID,
    // pemain kedua (B04)
    P2_MOVE_UP, P2_MOVE_DOWN, P2_MOVE_LEFT, P2_MOVE_RIGHT, P2_PLACE_BOMB,
    P2_SELECT_NORMAL_BOMB, P2_SELECT_PUMPED_BOMB, P2_SELECT_REMOTE_BOMB, P2_DETONATE
}
