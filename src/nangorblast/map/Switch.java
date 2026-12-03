package nangorblast.map;

import java.util.List;

import nangorblast.common.Position;
import nangorblast.player.Player;

public class Switch {
    private final Position position;
    private boolean playerWasOnTile;

    public Switch(Position position) {
        this.position = position;
        this.playerWasOnTile = false;
    }

    // Mendeteksi saat ada pemain yang memasuki Switch untuk memulai atau mereset timer 6 detik
    public void onStep(List<Player> players, GameMap map) {
        boolean isOnTile = players.stream().anyMatch(p -> p.getPosition().equals(position));
        if (isOnTile && !playerWasOnTile) {
            map.activateSwitch();
        }
        playerWasOnTile = isOnTile;
    }

    public Position getPosition() {
        return position;
    }
}