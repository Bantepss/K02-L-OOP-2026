package nangorblast.input;

import nangorblast.engine.GameEngine;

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
        sb.append("=== NANGOR BLAST ===\n\n");
        for (MenuOption option : MenuOption.values()) {
            sb.append(option == selected ? "> " : "  ");
            sb.append(option.getLabel()).append('\n');
        }
        sb.append("\nW/S: pilih   Enter: konfirmasi\n");
        if (!message.isEmpty()) {
            sb.append('\n').append(message).append('\n');
        }
        System.out.print(sb);
        System.out.flush();
    }

    private void showHowToPlay() throws InterruptedException {
        String text = CLEAR_SCREEN
                + "=== CARA BERMAIN ===\n\n"
                + "W/A/S/D : gerak\n"
                + "Spasi   : pasang bomb\n"
                + "1/2/3   : pilih Normal / Pumped / Remote Bomb\n"
                + "E       : ledakkan Remote Bomb\n"
                + "P       : pause\n"
                + "Q       : kembali\n\n"
                + "Tekan Enter atau Q untuk kembali.\n";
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