package nangorblast.input;

import nangorblast.engine.GameEngine;
import nangorblast.ui.Pixel;

public class MainMenu {

    private static final String CLEAR_SCREEN = "\033[H\033[2J";

    private final GameEngine engine;
    private final InputHandler input;
    private MenuOption selected = MenuOption.START_GAME;
    private String message = "";

    public MainMenu(GameEngine engine, InputHandler input) {
        this.engine = engine;
        this.input = input;
    }

    public boolean run() throws InterruptedException {
        while (true) {
            renderMenu();
            InputAction action = input.waitAction();
            switch (action) {
                case MOVE_UP, MENU_UP -> {
                    selected = selected.previous();
                    message = "";
                }
                case MOVE_DOWN, MENU_DOWN -> {
                    selected = selected.next();
                    message = "";
                }
                case CONFIRM -> {
                    message = "";
                    switch (selected) {
                        case START_GAME -> {
                            if (engine.startGame()) {
                                return true;
                            }
                            message = engine.getLastError();
                        }
                        case START_COOP -> {
                            if (engine.startGame(2)) {
                                return true;
                            }
                            message = engine.getLastError();
                        }
                        case HOW_TO_PLAY -> showHowToPlay();
                        case EXIT -> {
                            return false;
                        }
                    }
                }
                default -> message = "Input tidak valid. Gunakan W/S untuk memilih dan Enter untuk konfirmasi.";
            }
        }
    }

    private void renderMenu() {
        StringBuilder sb = new StringBuilder(CLEAR_SCREEN);
        sb.append('\n');
        for (String line : Pixel.banner()) {
            sb.append("  ").append(line).append('\n');
        }
        sb.append('\n');
        for (MenuOption option : MenuOption.values()) {
            String label = option == selected
                    ? Pixel.bold("  > " + option.getLabel() + "  ", Pixel.DARK, Pixel.GOLD)
                    : Pixel.paint("    " + option.getLabel() + "  ", Pixel.INK);
            sb.append("  ").append(label).append('\n');
        }
        sb.append('\n').append("  ").append(Pixel.paint("W/S pilih   Enter konfirmasi", Pixel.MUTED)).append('\n');
        if (!message.isEmpty()) {
            sb.append('\n').append("  ").append(Pixel.paint("! " + message, Pixel.RED)).append('\n');
        }
        System.out.print(sb);
        System.out.flush();
    }

    private static String key(String keys, String description) {
        return "  " + Pixel.bold(String.format(" %-9s", keys), Pixel.DARK, Pixel.CYAN)
                + " " + Pixel.paint(description, Pixel.INK) + "\n";
    }

    private void showHowToPlay() throws InterruptedException {
        String text = CLEAR_SCREEN
                + "\n  " + Pixel.bold(" CARA BERMAIN ", Pixel.DARK, Pixel.AMBER) + "\n\n"
                + "  " + Pixel.paint("Kalahkan semua musuh dan boss, lalu capai pintu keluar", Pixel.INK) + "\n"
                + "  " + Pixel.paint("sebelum waktu habis.", Pixel.INK) + "\n\n"
                + key("W A S D", "gerak")
                + key("SPASI", "pasang bomb")
                + key("1 / 2 / 3", "pilih Normal / Pumped / Remote Bomb")
                + key("E", "ledakkan Remote Bomb")
                + key("P", "pause")
                + key("I J K L", "pemain 2: gerak (co-op)")
                + key("M / U", "pemain 2: bomb / detonasi")
                + key("8 / 9 / 0", "pemain 2: pilih jenis bomb")
                + "  " + Pixel.paint("Berjalan ke arah bomb untuk menendangnya.", Pixel.INK) + "\n"
                + key("Q", "kembali")
                + "\n  " + Pixel.paint("Tekan Enter atau Q untuk kembali.", Pixel.MUTED) + "\n";
        System.out.print(text);
        System.out.flush();
        while (true) {
            InputAction action = input.waitAction();
            if (action == InputAction.CONFIRM || action == InputAction.BACK) {
                return;
            }
        }
    }
}