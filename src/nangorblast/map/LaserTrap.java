package nangorblast.map;

import java.util.HashSet;
import java.util.Set;

import nangorblast.common.Position;
import nangorblast.engine.GameWorld;
import nangorblast.player.Player;

public class LaserTrap {
    private final Position position;
    private LaserState state;
    private final Set<Player> damagedThisCycle = new HashSet<>();

    public LaserTrap(Position position) {
        this.position = position;
        this.state = LaserState.ACTIVE;
    }

    public void activate() {
        if (this.state != LaserState.ACTIVE) {
            this.state = LaserState.ACTIVE;
            damagedThisCycle.clear();
        }
    }

    public void disable() {
        this.state = LaserState.DISABLED;
        damagedThisCycle.clear();
    }

    public void setWarning() {
        this.state = LaserState.WARNING;
    }

    // Cek pemain di atas Laser Trap yang sedang ACTIVE
    // Setiap pemain hanya menerima satu damage per periode aktif
    public void checkDamage(GameWorld world) {
        if (state != LaserState.ACTIVE) {
            return;
        }
        for (Player player : world.getAlivePlayers()) {
            if (player.getPosition().equals(position) && !damagedThisCycle.contains(player)
                    && world.damagePlayer(player)) {
                damagedThisCycle.add(player);
            }
        }
    }

    public Position getPosition() {
        return position;
    }

    public LaserState getState() {
        return state;
    }
}