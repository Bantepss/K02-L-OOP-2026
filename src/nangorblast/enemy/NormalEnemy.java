package nangorblast.enemy;

import nangorblast.common.Position;
import nangorblast.engine.GameWorld;
import nangorblast.score.Score;

/** Normal Enemy: 1 nyawa, 100 poin; arah geraknya ditentukan oleh MovementStrategy. */
public class NormalEnemy extends Enemy {
    public static final int NORMAL_ENEMY_HEALTH = 1;
    public static final double DEFAULT_SPEED = 1.0;
    public static final int SCORE_VALUE = Score.NORMAL_ENEMY_POINTS;

    private final MovementStrategy strategy;
    private double moveCooldown = 1.0 / DEFAULT_SPEED;

    public NormalEnemy(Position position, MovementStrategy strategy) {
        super(position, NORMAL_ENEMY_HEALTH, DEFAULT_SPEED, SCORE_VALUE);
        this.strategy = strategy;
    }

    /** Hanya memajukan jeda gerak; perpindahan butuh world lewat {@link #update(double, GameWorld)}. */
    @Override
    public void update(double deltaTime) {
        moveCooldown -= deltaTime;
    }

    /** Berpindah satu tile setiap 1/speed detik. */
    public void update(double deltaTime, GameWorld world) {
        update(deltaTime);
        if (moveCooldown > 0 || !isActive()) {
            return;
        }
        moveCooldown = 1.0 / getSpeed();
        setPosition(strategy.nextPosition(this, world));
    }

    public MovementStrategy getStrategy() {
        return strategy;
    }
}
