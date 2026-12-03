package nangorblast.engine;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Queue;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.locks.ReentrantLock;

import nangorblast.audio.AudioPlayer;
import nangorblast.audio.SoundEffect;
import nangorblast.block.Block;
import nangorblast.bomb.Bomb;
import nangorblast.bomb.BombPlacementException;
import nangorblast.bomb.BombType;
import nangorblast.bomb.Explosion;
import nangorblast.common.Direction;
import nangorblast.common.Position;
import nangorblast.enemy.ChaseStrategy;
import nangorblast.enemy.Enemy;
import nangorblast.enemy.MovementStrategy;
import nangorblast.enemy.NormalEnemy;
import nangorblast.enemy.PatrolStrategy;
import nangorblast.enemy.boss.Altair;
import nangorblast.enemy.boss.Boss;
import nangorblast.enemy.boss.Cerberus;
import nangorblast.player.Player;
import nangorblast.powerup.PowerUp;
import nangorblast.powerup.PowerUpFactory;
import nangorblast.powerup.PowerUpType;
import nangorblast.score.Score;

/**
 * Seluruh state permainan (F00.1).
 *
 * Konkurensi: semua thread (input, enemy, bomb dan map, render) harus memegang
 * {@link #getLock()} sebelum membaca atau mengubah world. Urutan kunci selalu
 * world lalu monitor entity (Player, Bomb, Enemy), tidak pernah sebaliknya, sehingga
 * tidak terjadi deadlock. Lock bersifat reentrant.
 */
public class GameWorld {
    private static final System.Logger LOG = System.getLogger(GameWorld.class.getName());

    private static final int PATROL_REACH = 3;
    private static final int CHASE_ENEMIES = 2;

    private final ReentrantLock lock = new ReentrantLock();
    private final MapLoaderPort mapLoader;
    private final Random random;
    private final PowerUpFactory powerUpFactory;

    private final List<Enemy> enemies = new CopyOnWriteArrayList<>();
    private final Queue<Boss> pendingBosses = new ArrayDeque<>();
    private final List<Bomb> bombs = new CopyOnWriteArrayList<>();
    private final List<Explosion> explosions = new CopyOnWriteArrayList<>();
    private final List<Block> blocks = new CopyOnWriteArrayList<>();
    private final List<PowerUp> powerUps = new CopyOnWriteArrayList<>();
    private final Score score = new Score();
    private final GameTimer timer = new GameTimer();

    private MapPort currentMap;
    private Player player;
    private Boss currentBoss;
    private String mapPath;
    private Block guaranteedRemoteBlock;
    private boolean initialized;

    public GameWorld(MapLoaderPort mapLoader) {
        this(mapLoader, new Random());
    }

    public GameWorld(MapLoaderPort mapLoader, Random random) {
        this.mapLoader = Objects.requireNonNull(mapLoader);
        this.random = random;
        this.powerUpFactory = new PowerUpFactory(random);
    }

    // ---------------------------------------------------------------- inisialisasi (F00)

    /**
     * Memuat map lalu membuat seluruh entity (F00.2). Bila map tidak valid, dilempar
     * GameInitException dan permainan tidak dimulai (F00.3).
     */
    public void initialize(String mapPath) throws GameInitException {
        lock.lock();
        try {
            clear();
            this.mapPath = mapPath;
            try {
                currentMap = mapLoader.loadMap(mapPath, this);
            } catch (Exception e) {
                initialized = false;
                throw new GameInitException("Map tidak dapat dimuat: " + e.getMessage(), e);
            }
            if (currentMap == null) {
                initialized = false;
                throw new GameInitException("Map tidak dapat dimuat: " + mapPath);
            }
            player = new Player(currentMap.getPlayerSpawn());
            List<Position> spawns = currentMap.getEnemySpawns();
            List<Position> chasers = farthestFromPlayer(spawns, CHASE_ENEMIES);
            for (Position spawn : spawns) {
                enemies.add(new NormalEnemy(spawn, movementFor(spawn, chasers.contains(spawn))));
            }
            Position bossSpawn = currentMap.getBossSpawn();
            pendingBosses.add(new Cerberus(bossSpawn, this, random));
            pendingBosses.add(new Altair(bossSpawn, this, random));
            spawnNextBoss();
            chooseGuaranteedRemoteBlock();
            score.reset();
            timer.reset();
            initialized = true;
            LOG.log(System.Logger.Level.INFO, "Permainan dimulai: map={0}, musuh={1}, block={2}",
                    mapPath, enemies.size(), blocks.size());
        } finally {
            lock.unlock();
        }
    }

    /** Restart (F00.4): semua entity, nyawa, kapasitas bomb, jangkauan, score, dan timer kembali ke awal. */
    public void reset() throws GameInitException {
        lock.lock();
        try {
            if (mapPath == null) {
                throw new GameInitException("Permainan belum pernah dimulai.");
            }
            initialize(mapPath);
        } finally {
            lock.unlock();
        }
    }

    private void clear() {
        enemies.clear();
        pendingBosses.clear();
        bombs.clear();
        explosions.clear();
        blocks.clear();
        powerUps.clear();
        currentBoss = null;
        guaranteedRemoteBlock = null;
    }

    /**
     * Tiga Patrol Enemy dan dua Chase Enemy (F05.2). Chase Enemy ditempatkan pada spawn terjauh
     * agar tidak langsung mengejar player sejak permainan dimulai.
     */
    private MovementStrategy movementFor(Position spawn, boolean chases) {
        PatrolStrategy patrol = new PatrolStrategy(patrolPathFrom(spawn));
        return chases ? new ChaseStrategy(patrol) : patrol;
    }

    private List<Position> farthestFromPlayer(List<Position> spawns, int count) {
        Position start = currentMap.getPlayerSpawn();
        List<Position> sorted = new ArrayList<>(spawns);
        sorted.sort((a, b) -> Integer.compare(
                Math.abs(b.x() - start.x()) + Math.abs(b.y() - start.y()),
                Math.abs(a.x() - start.x()) + Math.abs(a.y() - start.y())));
        return sorted.subList(0, Math.min(count, sorted.size()));
    }

    /** Jalur patrol: garis lurus kosong terpanjang (mendatar atau menurun) yang melewati titik spawn. */
    private List<Position> patrolPathFrom(Position spawn) {
        List<Position> horizontal = lineThrough(spawn, Direction.LEFT, Direction.RIGHT);
        List<Position> vertical = lineThrough(spawn, Direction.UP, Direction.DOWN);
        return horizontal.size() >= vertical.size() ? horizontal : vertical;
    }

    private List<Position> lineThrough(Position spawn, Direction back, Direction ahead) {
        List<Position> path = new ArrayList<>();
        path.add(spawn);
        Position pos = spawn.move(back);
        for (int i = 0; i < PATROL_REACH && isPatrolTile(pos); i++, pos = pos.move(back)) {
            path.add(0, pos);
        }
        pos = spawn.move(ahead);
        for (int i = 0; i < PATROL_REACH && isPatrolTile(pos); i++, pos = pos.move(ahead)) {
            path.add(pos);
        }
        return path;
    }

    /** Tidak melewati titik spawn player agar player tidak langsung diserang saat muncul. */
    private boolean isPatrolTile(Position pos) {
        Position start = currentMap.getPlayerSpawn();
        boolean nearStart = Math.abs(pos.x() - start.x()) + Math.abs(pos.y() - start.y()) <= 1;
        return !nearStart && isInBounds(pos) && currentMap.isWalkable(pos, this) && blockAt(pos).isEmpty();
    }

    /** Musuh tidak dapat melewati dinding, block, gate tertutup, bomb, atau musuh lain. */
    public boolean canEnemyEnter(Position pos) {
        return isInBounds(pos)
                && currentMap.isWalkable(pos, this)
                && blockAt(pos).isEmpty()
                && bombAt(pos).isEmpty()
                && enemyAt(pos).isEmpty();
    }

    /** Menjamin minimal satu Remote Detonator dapat diperoleh pemain (F06.3 aturan 9). */
    private void chooseGuaranteedRemoteBlock() {
        List<Block> candidates = new ArrayList<>();
        for (Block block : blocks) {
            if (block.isDestructible()) {
                candidates.add(block);
            }
        }
        if (!candidates.isEmpty()) {
            guaranteedRemoteBlock = candidates.get(random.nextInt(candidates.size()));
        }
    }

    public void spawnNextBoss() {
        lock.lock();
        try {
            currentBoss = pendingBosses.poll();
            if (currentBoss != null) {
                LOG.log(System.Logger.Level.INFO, "Boss muncul: {0}", currentBoss.getName());
            }
        } finally {
            lock.unlock();
        }
    }

    // ---------------------------------------------------------------- aksi player (F01, F02)

    /** Menggerakkan player satu tile bila boleh (F01.2.1). */
    public boolean movePlayer(Direction direction) {
        lock.lock();
        try {
            if (!initialized || !player.canMove()) {
                return false;
            }
            Position target = player.getTargetPosition(direction);
            if (!canPlayerEnter(target)) {
                return false;
            }
            player.moveTo(target);
            collectPowerUpAt(target);
            return true;
        } finally {
            lock.unlock();
        }
    }

    private boolean canPlayerEnter(Position target) {
        return isInBounds(target)
                && currentMap.isWalkable(target, this)
                && blockAt(target).isEmpty()
                && bombAt(target).isEmpty()
                && enemyAt(target).isEmpty();
    }

    private void collectPowerUpAt(Position pos) {
        for (PowerUp powerUp : powerUps) {
            if (powerUp.isActive() && powerUp.getPosition().equals(pos)) {
                if (player.collectPowerUp(powerUp)) {
                    AudioPlayer.get().play(SoundEffect.POWER_UP);
                }
                powerUps.remove(powerUp);
            }
        }
    }

    /** Memasang bomb jenis terpilih di tile player (F01.2.5, F02.3). */
    public boolean placeBomb() {
        lock.lock();
        try {
            if (!initialized || bombAt(player.getPosition()).isPresent()) {
                return false;
            }
            try {
                bombs.add(player.placeBomb());
                AudioPlayer.get().play(SoundEffect.BOMB_PLACED);
                return true;
            } catch (BombPlacementException e) {
                LOG.log(System.Logger.Level.DEBUG, "Bomb tidak dapat dipasang: {0}", e.getMessage());
                return false;
            }
        } finally {
            lock.unlock();
        }
    }

    public boolean selectBomb(BombType type) {
        lock.lock();
        try {
            return initialized && player.selectBombType(type);
        } finally {
            lock.unlock();
        }
    }

    public boolean detonateRemoteBombs() {
        lock.lock();
        try {
            return initialized && player.detonateRemoteBombs();
        } finally {
            lock.unlock();
        }
    }

    // ---------------------------------------------------------------- damage dan respawn

    /**
     * Memberi damage ke player dari sumber apa pun (Explosion, boss, musuh, Laser Trap).
     * Bila nyawa masih ada, player respawn dengan invulnerability 1,5 detik (F01.2.4).
     * @return true jika damage benar-benar diterima
     */
    public boolean damagePlayer() {
        lock.lock();
        try {
            if (!player.takeDamage()) {
                return false;
            }
            LOG.log(System.Logger.Level.INFO, "Player terkena damage, nyawa tersisa {0}", player.getLives());
            AudioPlayer.get().play(SoundEffect.PLAYER_HURT);
            if (player.isAlive()) {
                player.respawn(findRespawnTile());
            }
            return true;
        } finally {
            lock.unlock();
        }
    }

    /** Titik spawn, atau tile kosong terdekat bila spawn sedang ditempati (F01.2.4 aturan 3). */
    Position findRespawnTile() {
        Position spawn = currentMap.getPlayerSpawn();
        if (isEmptyTile(spawn)) {
            return spawn;
        }
        Set<Position> visited = new HashSet<>();
        Queue<Position> queue = new ArrayDeque<>();
        queue.add(spawn);
        visited.add(spawn);
        while (!queue.isEmpty()) {
            Position current = queue.poll();
            for (Direction dir : Direction.values()) {
                Position next = current.move(dir);
                if (isInBounds(next) && visited.add(next)) {
                    if (isEmptyTile(next)) {
                        return next;
                    }
                    queue.add(next);
                }
            }
        }
        return spawn;
    }

    // ---------------------------------------------------------------- ledakan dan block

    public void addExplosion(Explosion explosion) {
        explosions.add(explosion);
    }

    public void removeBomb(Bomb bomb) {
        bombs.remove(bomb);
    }

    /** Dipanggil MapLoader untuk mendaftarkan block hasil pembacaan map. */
    public void addBlock(Block block) {
        blocks.add(block);
    }

    /**
     * Menghapus block yang sudah hancur dan memunculkan Power-Up bila ada (F04.2.2, F06.3).
     * Tile block yang hancur menjadi dapat dilalui.
     */
    public void onBlockDestroyed(Block block) {
        blocks.remove(block);
        if (!block.isDestructible()) {
            return;
        }
        PowerUp drop;
        if (block == guaranteedRemoteBlock) {
            drop = powerUpFactory.create(PowerUpType.REMOTE_DETONATOR, block.getPosition());
        } else {
            drop = powerUpFactory.tryDrop(block.getPosition());
        }
        if (drop != null) {
            powerUps.add(drop);
        }
    }

    // ---------------------------------------------------------------- kondisi permainan

    public boolean isPlayerDefeated() {
        return !player.isAlive();
    }

    /** Semua Normal Enemy dan semua boss sudah dikalahkan (F09.4 WIN). */
    public boolean areAllEnemiesDefeated() {
        for (Enemy enemy : enemies) {
            if (enemy.isActive()) {
                return false;
            }
        }
        boolean bossAlive = currentBoss != null && currentBoss.isActive();
        return !bossAlive && pendingBosses.isEmpty();
    }

    public boolean isPlayerAtExit() {
        return currentMap.isExit(player.getPosition());
    }

    // ---------------------------------------------------------------- query

    public boolean isInBounds(Position pos) {
        return pos.x() >= 0 && pos.y() >= 0
                && pos.x() < currentMap.getWidth() && pos.y() < currentMap.getHeight();
    }

    public Optional<Block> blockAt(Position pos) {
        for (Block block : blocks) {
            if (block.isActive() && block.blocksMovement() && block.getPosition().equals(pos)) {
                return Optional.of(block);
            }
        }
        return Optional.empty();
    }

    public Optional<Bomb> bombAt(Position pos) {
        for (Bomb bomb : bombs) {
            if (bomb.isActive() && bomb.getPosition().equals(pos)) {
                return Optional.of(bomb);
            }
        }
        return Optional.empty();
    }

    /** Normal Enemy atau boss yang masih aktif di tile ini. */
    public Optional<Enemy> enemyAt(Position pos) {
        for (Enemy enemy : enemies) {
            if (enemy.isActive() && enemy.getPosition().equals(pos)) {
                return Optional.of(enemy);
            }
        }
        if (currentBoss != null && currentBoss.isActive() && currentBoss.getPosition().equals(pos)) {
            return Optional.of(currentBoss);
        }
        return Optional.empty();
    }

    /** Tile yang dapat dilalui dan tidak ditempati block, bomb, musuh, maupun player. */
    public boolean isEmptyTile(Position pos) {
        return isInBounds(pos)
                && currentMap.isWalkable(pos, this)
                && blockAt(pos).isEmpty()
                && bombAt(pos).isEmpty()
                && enemyAt(pos).isEmpty()
                && !pos.equals(player.getPosition());
    }

    /** Serangan boss berhenti di luar map, pada block, dan pada penghalang map (F05.3.1 aturan 8). */
    public boolean blocksBossAttack(Position pos) {
        return !isInBounds(pos) || blockAt(pos).isPresent() || currentMap.blocksExplosion(pos, this);
    }

    // ---------------------------------------------------------------- akses

    public ReentrantLock getLock() { return lock; }
    public boolean isInitialized() { return initialized; }
    public MapPort getCurrentMap() { return currentMap; }
    public Player getPlayer() { return player; }
    public List<Enemy> getEnemies() { return enemies; }
    public Boss getCurrentBoss() { return currentBoss; }
    public Queue<Boss> getPendingBosses() { return pendingBosses; }
    public List<Bomb> getBombs() { return bombs; }
    public List<Explosion> getExplosions() { return explosions; }
    public List<Block> getBlocks() { return blocks; }
    public List<PowerUp> getPowerUps() { return powerUps; }
    public Score getScore() { return score; }
    public GameTimer getTimer() { return timer; }
}
