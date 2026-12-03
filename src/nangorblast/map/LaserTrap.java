package nangorblast.map;

import nangorblast.common.Position;
import nangorblast.engine.GameWorld;
import nangorblast.player.Player;

public class LaserTrap {
    private final Position position;
    private LaserState state;
    private boolean damagedThisCycle;

    public LaserTrap(Position position) {
        this.position = position;
        this.state = LaserState.ACTIVE;
        this.damagedThisCycle = false;
    }

    public void activate() {
        if (this.state != LaserState.ACTIVE) {
            this.state = LaserState.ACTIVE;
            this.damagedThisCycle = false;
        }
    }

    public void disable() {
        this.state = LaserState.DISABLED;
        this.damagedThisCycle = false;
    }

    public void setWarning() {
        this.state = LaserState.WARNING;
    }

    // Cek apakah player di atas Laser Trap yang sedang ACTIVE
    // Player hanya menerima satu damage per periode aktif
    public void checkDamage(GameWorld world) {
        if (state != LaserState.ACTIVE || damagedThisCycle) {
            return;
        }
        Player player = world.getPlayer();
        if (player != null && player.isAlive() && player.getPosition().equals(position)) {
            if (world.damagePlayer()) {
                damagedThisCycle = true;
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