package nangorblast.map;

import nangorblast.common.Position;
import nangorblast.player.Player;

public class Switch {
    private final Position position;
    private boolean playerWasOnTile;

    public Switch(Position position) {
        this.position = position;
        this.playerWasOnTile = false;
    }

    // Mendeteksi saat player memasuki Switch untuk memulai atau mereset timer 6 detik
    public void onStep(Player player, GameMap map) {
        if (player == null || !player.isAlive()) {
            playerWasOnTile = false;
            return;
        }
        boolean isOnTile = player.getPosition().equals(position);
        if (isOnTile && !playerWasOnTile) {
            map.activateSwitch();
        }
        playerWasOnTile = isOnTile;
    }

    public Position getPosition() {
        return position;
    }
}