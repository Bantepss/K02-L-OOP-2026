package nangorblast.map;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import nangorblast.common.Position;
import nangorblast.engine.GameWorld;
import nangorblast.engine.MapPort;

public class GameMap implements MapPort {
    public static final int WIDTH = 14;
    public static final int HEIGHT = 10;
    public static final double MECHANISM_DURATION = 6.0;
    public static final double WARNING_THRESHOLD = 1.0;

    private final char[][] baseTiles;
    private final Position playerSpawn;
    private final List<Position> enemySpawns;
    private final Position bossSpawn;
    private final Position exitPosition;

    private final List<Switch> switches;
    private final List<Gate> gates;
    private final List<LaserTrap> laserTraps;

    private boolean mechanismActive;
    private double mechanismTimer;

    public GameMap(
            char[][] baseTiles,
            Position playerSpawn,
            List<Position> enemySpawns,
            Position bossSpawn,
            Position exitPosition,
            List<Switch> switches,
            List<Gate> gates,
            List<LaserTrap> laserTraps) {
        this.baseTiles = baseTiles;
        this.playerSpawn = playerSpawn;
        this.enemySpawns = Collections.unmodifiableList(new ArrayList<>(enemySpawns));
        this.bossSpawn = bossSpawn;
        this.exitPosition = exitPosition;
        this.switches = Collections.unmodifiableList(new ArrayList<>(switches));
        this.gates = Collections.unmodifiableList(new ArrayList<>(gates));
        this.laserTraps = Collections.unmodifiableList(new ArrayList<>(laserTraps));
        this.mechanismActive = false;
        this.mechanismTimer = 0.0;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public Position getPlayerSpawn() {
        return playerSpawn;
    }

    @Override
    public List<Position> getEnemySpawns() {
        return enemySpawns;
    }

    @Override
    public Position getBossSpawn() {
        return bossSpawn;
    }

    @Override
    public Position getExitPosition() {
        return exitPosition;
    }

    @Override
    public boolean isExit(Position pos) {
        return exitPosition != null && exitPosition.equals(pos);
    }

    @Override
    public boolean isWalkable(Position pos, GameWorld world) {
        if (!inBounds(pos)) {
            return false;
        }
        if (baseTiles[pos.y()][pos.x()] == '#') {
            return false;
        }
        Optional<Gate> gate = gateAt(pos);
        if (gate.isPresent() && gate.get().isClosed()) {
            return false;
        }
        return true;
    }

    @Override
    public boolean blocksExplosion(Position pos, GameWorld world) {
        if (!inBounds(pos)) {
            return true;
        }
        if (baseTiles[pos.y()][pos.x()] == '#') {
            return true;
        }
        Optional<Gate> gate = gateAt(pos);
        return gate.isPresent() && gate.get().isClosed();
    }

    // Dipanggil saat Player masuk ke Switch: membuka seluruh Gate dan menonaktifkan seluruh Laser Trap selama 6 detik (atau reset ulang).
    public void activateSwitch() {
        this.mechanismActive = true;
        this.mechanismTimer = MECHANISM_DURATION;
        for (Gate gate : gates) {
            gate.open();
        }
        for (LaserTrap trap : laserTraps) {
            trap.disable();
        }
    }

    @Override
    public void updateMechanisms(double deltaTime, GameWorld world) {
        // 1. Cek injakan Switch oleh Player
        for (Switch sw : switches) {
            sw.onStep(world.getPlayer(), this);
        }

        // 2. Perbarui timer 6 detik saat mekanisme Switch aktif
        if (mechanismActive) {
            mechanismTimer -= deltaTime;
            if (mechanismTimer <= 0.0) {
                mechanismTimer = 0.0;
                mechanismActive = false;
                for (LaserTrap trap : laserTraps) {
                    trap.activate();
                }
                for (Gate gate : gates) {
                    gate.requestClose(isGateTileOccupied(gate.getPosition(), world));
                }
            } else if (mechanismTimer <= WARNING_THRESHOLD) {
                for (LaserTrap trap : laserTraps) {
                    trap.setWarning();
                }
            }
        }

        // 3. Selesaikan penutupan Gate yang tertunda saat tile sudah kosong
        for (Gate gate : gates) {
            if (gate.isPendingClose()) {
                gate.tryClose(isGateTileOccupied(gate.getPosition(), world));
            }
        }

        // 4. Cek damage Laser Trap aktif ke Player
        for (LaserTrap trap : laserTraps) {
            trap.checkDamage(world);
        }
    }

    private boolean isGateTileOccupied(Position pos, GameWorld world) {
        if (world == null) {
            return false;
        }
        boolean hasPlayer = world.getPlayer() != null
                && world.getPlayer().isAlive()
                && world.getPlayer().getPosition().equals(pos);
        return hasPlayer
                || world.bombAt(pos).isPresent()
                || world.enemyAt(pos).isPresent();
    }

    public boolean inBounds(Position pos) {
        return pos != null
                && pos.x() >= 0 && pos.x() < WIDTH
                && pos.y() >= 0 && pos.y() < HEIGHT;
    }

    public char getBaseTile(Position pos) {
        return baseTiles[pos.y()][pos.x()];
    }

    public Optional<Switch> switchAt(Position pos) {
        for (Switch sw : switches) {
            if (sw.getPosition().equals(pos)) {
                return Optional.of(sw);
            }
        }
        return Optional.empty();
    }

    public Optional<Gate> gateAt(Position pos) {
        for (Gate gate : gates) {
            if (gate.getPosition().equals(pos)) {
                return Optional.of(gate);
            }
        }
        return Optional.empty();
    }

    public Optional<LaserTrap> laserTrapAt(Position pos) {
        for (LaserTrap trap : laserTraps) {
            if (trap.getPosition().equals(pos)) {
                return Optional.of(trap);
            }
        }
        return Optional.empty();
    }

    public List<Switch> getSwitches() { return switches; }
    public List<Gate> getGates() { return gates; }
    public List<LaserTrap> getLaserTraps() { return laserTraps; }
    public double getMechanismTimer() { return mechanismTimer; }
    public boolean isMechanismActive() { return mechanismActive; }
}