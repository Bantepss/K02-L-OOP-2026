package nangorblast.gui;

import java.util.ArrayList;
import java.util.List;

import nangorblast.bomb.Bomb;
import nangorblast.bomb.Explosion;
import nangorblast.common.Position;
import nangorblast.engine.GameWorld;
import nangorblast.enemy.Enemy;
import nangorblast.enemy.boss.Boss;
import nangorblast.enemy.boss.BossState;
import nangorblast.map.GameMap;
import nangorblast.map.LaserState;
import nangorblast.player.Player;
import nangorblast.powerup.PowerUp;

/**
 * Salinan tampilan permainan pada satu saat. Dibuat di thread render (memegang world lock),
 * lalu digambar di thread Swing tanpa menyentuh world, sehingga tidak ada race condition.
 *
 * @param tiles   isi diam tiap tile (dinding, box, mekanisme, Power-Up)
 * @param effects ledakan atau peringatan di atas tile, null bila tidak ada
 * @param actors  objek yang dapat bergerak (bomb, musuh, boss, pemain), urut dari bawah ke atas
 */
record Snapshot(Sprite[][] tiles, Sprite[][] effects, List<Actor> actors, Hud hud) {

    /** Objek bergerak. {@code id} dipakai untuk menghaluskan gerak antar frame. */
    record Actor(Object id, Sprite sprite, int x, int y, double speed, boolean blinking, String tag) {
    }

    record Hud(int seconds, int score, String bossName, int bossHealth, int bossMaxHealth, boolean bossVulnerable,
               List<PlayerInfo> players) {
    }

    record PlayerInfo(int lives, String bombType, int activeBombs, int capacity, int range, boolean remote) {
    }

    /** Sedikit di bawah kecepatan nominal agar luncuran menutup jeda antar tick (tidak tersendat). */
    private static final double GLIDE = 0.88;

    static Snapshot of(GameWorld world) {
        int width = world.getCurrentMap().getWidth();
        int height = world.getCurrentMap().getHeight();
        Sprite[][] tiles = new Sprite[height][width];
        Sprite[][] effects = new Sprite[height][width];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Position pos = new Position(x, y);
                tiles[y][x] = tileAt(world, pos);
                effects[y][x] = effectAt(world, pos);
            }
        }
        return new Snapshot(tiles, effects, actorsOf(world), hudOf(world));
    }

    private static Sprite tileAt(GameWorld world, Position pos) {
        var block = world.blockAt(pos);
        if (block.isPresent()) {
            return block.get().isDestructible() ? Sprite.BOX : Sprite.WALL;
        }
        for (PowerUp powerUp : world.getPowerUps()) {
            if (powerUp.isActive() && powerUp.getPosition().equals(pos)) {
                return powerSprite(powerUp);
            }
        }
        if (world.getCurrentMap().isExit(pos)) {
            return Sprite.EXIT;
        }
        if (world.getCurrentMap() instanceof GameMap map) {
            var gate = map.gateAt(pos);
            if (gate.isPresent()) {
                return gate.get().isClosed() ? Sprite.GATE_CLOSED : Sprite.GATE_OPEN;
            }
            var trap = map.laserTrapAt(pos);
            if (trap.isPresent()) {
                LaserState state = trap.get().getState();
                if (state == LaserState.ACTIVE) {
                    return Sprite.LASER_ON;
                }
                return state == LaserState.WARNING ? Sprite.LASER_WARNING : Sprite.FLOOR;
            }
            if (map.switchAt(pos).isPresent()) {
                return Sprite.SWITCH;
            }
        }
        return Sprite.FLOOR;
    }

    private static Sprite effectAt(GameWorld world, Position pos) {
        for (Explosion explosion : world.getExplosions()) {
            if (explosion.covers(pos)) {
                return Sprite.BLAST;
            }
        }
        Boss boss = world.getCurrentBoss();
        if (boss != null && boss.isActive() && boss.getTargetTiles().contains(pos)) {
            return boss.getState() == BossState.WARNING ? Sprite.WARNING : Sprite.BLAST;
        }
        return null;
    }

    private static List<Actor> actorsOf(GameWorld world) {
        List<Actor> actors = new ArrayList<>();
        for (Bomb bomb : world.getBombs()) {
            if (bomb.isActive()) {
                Position p = bomb.getPosition();
                actors.add(new Actor(bomb, bombSprite(bomb), p.x(), p.y(), 1 / Bomb.SLIDE_INTERVAL, false, null));
            }
        }
        for (Enemy enemy : world.getEnemies()) {
            if (enemy.isActive()) {
                Position p = enemy.getPosition();
                actors.add(new Actor(enemy, Sprite.ENEMY, p.x(), p.y(), enemy.getSpeed() * GLIDE, false, null));
            }
        }
        Boss boss = world.getCurrentBoss();
        if (boss != null && boss.isActive()) {
            Position p = boss.getPosition();
            Sprite sprite = "Altair".equals(boss.getName()) ? Sprite.BOSS_ALTAIR : Sprite.BOSS;
            actors.add(new Actor(boss, sprite, p.x(), p.y(), 1, boss.isVulnerable(), null));
        }
        List<Player> players = world.getPlayers();
        for (int i = 0; i < players.size(); i++) {
            Player player = players.get(i);
            if (player.isAlive()) {
                Position p = player.getPosition();
                actors.add(new Actor(player, i == 0 ? Sprite.PLAYER : Sprite.PLAYER_TWO, p.x(), p.y(),
                        player.getSpeed() * GLIDE, player.isInvulnerable(), "P" + (i + 1)));
            }
        }
        return List.copyOf(actors);
    }

    private static Sprite bombSprite(Bomb bomb) {
        return switch (bomb.getType()) {
            case NORMAL -> Sprite.BOMB_NORMAL;
            case PUMPED -> Sprite.BOMB_PUMPED;
            case REMOTE -> Sprite.BOMB_REMOTE;
        };
    }

    private static Sprite powerSprite(PowerUp powerUp) {
        return switch (powerUp.getType()) {
            case BOMB_UP -> Sprite.POWER_BOMB;
            case FIRE_UP -> Sprite.POWER_FIRE;
            case SPEED_UP -> Sprite.POWER_SPEED;
            case REMOTE_DETONATOR -> Sprite.POWER_REMOTE;
            case HEART -> Sprite.POWER_HEART;
        };
    }

    private static Hud hudOf(GameWorld world) {
        Boss boss = world.getCurrentBoss();
        boolean alive = boss != null && boss.isActive();
        List<PlayerInfo> players = world.getPlayers().stream()
                .map(p -> new PlayerInfo(p.getLives(), p.getSelectedBombType().name(), p.getActiveBombs(),
                        p.getBombCapacity(), p.getBlastRange(), p.isRemoteUnlocked()))
                .toList();
        return new Hud(world.getTimer().getRemainingSeconds(), world.getScore().getValue(),
                alive ? boss.getName() : null, alive ? boss.getHealth() : 0, alive ? boss.getMaxHealth() : 0,
                alive && boss.isVulnerable(), players);
    }
}
