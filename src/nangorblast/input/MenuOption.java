package nangorblast.input;

public enum MenuOption {
    START_GAME("Mulai Game"),
    START_COOP("Co-op 2 Pemain"),
    HOW_TO_PLAY("Cara Bermain"),
    EXIT("Keluar");

    private final String label;

    MenuOption(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public MenuOption next() {
        MenuOption[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public MenuOption previous() {
        MenuOption[] all = values();
        return all[(ordinal() - 1 + all.length) % all.length];
    }
}