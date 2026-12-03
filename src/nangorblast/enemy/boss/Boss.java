package nangorblast.enemy.boss;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import nangorblast.common.Direction;
import nangorblast.common.Position;
import nangorblast.engine.GameWorld;
import nangorblast.enemy.Enemy;
import nangorblast.player.Player;

/**
 * Boss Enemy (F05.3). Satu siklus serangan: COOLDOWN (5 detik) lalu WARNING (1 detik,
 * area ditentukan dan tidak berubah) lalu ATTACKING lalu kembali COOLDOWN. Boss hanya
 * rentan pada 4 detik pertama cooldown setelah serangan yang membuatnya rentan.
 * Boss memasuki fase 2 ketika health mencapai setengah dari health maksimum.
 *
 * Semua method yang mengubah state dipanggil dengan world lock dipegang oleh game loop.
 */
public abstract class Boss extends Enemy {
    public static final double WARNING_TIME = 1.0;
    public static final double COOLDOWN_TIME = 5.0;
    public static final double VULNERABLE_TIME = 4.0;

    private final int maxHealth;
    private final GameWorld world;
    private final Random random;
    private final Position spawnPosition;
    private List<AttackPattern> patterns;

    private int currentPhase = 1;
    private Direction direction = Direction.DOWN;
    private AttackPattern attackPattern;
    private AttackPattern lastPattern;
    private BossState state = BossState.COOLDOWN;
    private double stateTimer = COOLDOWN_TIME;
    private boolean vulnerable;
    private final Set<Player> hitThisAttack = new HashSet<>();
    private Player targetPlayer;
    private List<Position> targetTiles = Collections.emptyList();

    protected Boss(Position position, int maxHealth, int scoreValue, GameWorld world, Random random) {
        super(position, maxHealth, 0, scoreValue);
        this.maxHealth = maxHealth;
        this.spawnPosition = position;
        this.world = world;
        this.random = random;
    }

    public abstract String getName();

    /** Pola serangan milik boss ini. Setiap pola memutuskan sendiri fase mana yang bisa dipakai. */
    protected abstract List<AttackPattern> createPatterns();

    @Override
    public synchronized void update(double deltaTime) {
        if (!isActive() || state == BossState.DEFEATED) {
            return;
        }
        stateTimer -= deltaTime;
        switch (state) {
            case COOLDOWN -> {
                if (vulnerable && stateTimer <= COOLDOWN_TIME - VULNERABLE_TIME) {
                    vulnerable = false;
                }
                if (stateTimer <= 0) {
                    startWarning();
                }
            }
            case WARNING -> {
                if (stateTimer <= 0) {
                    activateAttack();
                }
            }
            case ATTACKING -> {
                applyAttackDamage();
                if (stateTimer <= 0) {
                    startCooldown();
                }
            }
            default -> { }
        }
    }

    /** Memilih pola acak yang tersedia pada fase ini, tidak sama dua kali berturut-turut bila ada pilihan lain. */
    private AttackPattern selectPattern() {
        if (patterns == null) {
            patterns = createPatterns();
        }
        List<AttackPattern> available = new ArrayList<>();
        for (AttackPattern pattern : patterns) {
            if (pattern.isAvailableIn(currentPhase)) {
                available.add(pattern);
            }
        }
        if (available.size() > 1 && lastPattern != null) {
            available.remove(lastPattern);
        }
        return available.get(random.nextInt(available.size()));
    }

    private void startWarning() {
        List<Player> alive = world.getAlivePlayers();
        targetPlayer = alive.isEmpty() ? world.getPlayer() : alive.get(random.nextInt(alive.size()));
        attackPattern = selectPattern();
        lastPattern = attackPattern;
        targetTiles = Collections.unmodifiableList(new ArrayList<>(attackPattern.computeTargets(this)));
        faceTowardPlayer();
        state = BossState.WARNING;
        stateTimer = attackPattern.getWarningDuration();
        vulnerable = false;
    }

    private void activateAttack() {
        state = BossState.ATTACKING;
        stateTimer = attackPattern.getActiveDuration();
        hitThisAttack.clear();
        applyAttackDamage();
    }

    /** Setiap pemain di area serangan kehilangan satu nyawa, paling banyak sekali per serangan. */
    private void applyAttackDamage() {
        for (Player player : world.getAlivePlayers()) {
            if (!hitThisAttack.contains(player) && targetTiles.contains(player.getPosition())
                    && world.damagePlayer(player)) {
                hitThisAttack.add(player);
            }
        }
    }

    private void startCooldown() {
        state = BossState.COOLDOWN;
        stateTimer = COOLDOWN_TIME;
        vulnerable = attackPattern != null && attackPattern.grantsVulnerability();
        targetTiles = Collections.emptyList();
    }

    private void checkPhase() {
        if (currentPhase == 1 && getHealth() <= maxHealth / 2) {
            currentPhase = 2;
        }
    }

    private void faceTowardPlayer() {
        Position player = targetPlayer.getPosition();
        int dx = player.x() - getPosition().x();
        int dy = player.y() - getPosition().y();
        if (Math.abs(dx) >= Math.abs(dy)) {
            direction = dx >= 0 ? Direction.RIGHT : Direction.LEFT;
        } else {
            direction = dy >= 0 ? Direction.DOWN : Direction.UP;
        }
    }

    /** Boss hanya menerima damage ketika rentan. Mengembalikan true bila pukulan ini mengalahkan boss. */
    @Override
    public synchronized boolean takeDamage(int amount) {
        if (state == BossState.DEFEATED || !vulnerable) {
            return false;
        }
        boolean defeated = super.takeDamage(amount);
        if (defeated) {
            state = BossState.DEFEATED;
            vulnerable = false;
            targetTiles = Collections.emptyList();
            onDefeated();
        } else {
            checkPhase();
        }
        return defeated;
    }

    /** Kait untuk subclass; score diberikan oleh ExplosionResolver ketika takeDamage() mengembalikan true. */
    protected void onDefeated() {
    }

    /** Mengembalikan boss ke kondisi awal. */
    public synchronized void reset() {
        health = maxHealth;
        active = true;
        position = spawnPosition;
        currentPhase = 1;
        state = BossState.COOLDOWN;
        stateTimer = COOLDOWN_TIME;
        vulnerable = false;
        attackPattern = null;
        lastPattern = null;
        targetTiles = Collections.emptyList();
    }

    public synchronized boolean isVulnerable() { return vulnerable; }
    public synchronized List<Position> getTargetTiles() { return targetTiles; }
    public synchronized BossState getState() { return state; }
    public synchronized int getCurrentPhase() { return currentPhase; }
    public synchronized Direction getDirection() { return direction; }
    public synchronized AttackPattern getAttackPattern() { return attackPattern; }
    public int getMaxHealth() { return maxHealth; }
    public GameWorld getWorld() { return world; }
    /** Pemain yang diincar serangan saat ini (dipilih saat Warning dimulai). */
    public Player getTargetPlayer() { return targetPlayer != null ? targetPlayer : world.getPlayer(); }
    public Random getRandom() { return random; }
}
