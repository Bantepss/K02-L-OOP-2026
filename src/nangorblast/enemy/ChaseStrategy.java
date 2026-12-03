package nangorblast.enemy;

import nangorblast.common.Position;
import nangorblast.engine.GameWorld;

/**
 * Patrol ketika player di luar jarak deteksi; mengejar ketika player dalam 3 tile
 * (jarak Manhattan), lalu kembali ke jalur patrol (F05.2 aturan 2 sampai 5).
 */
public class ChaseStrategy implements MovementStrategy {
    public static final int DETECTION_RANGE = 3;

    private final PatrolStrategy patrol;
    private EnemyState state = EnemyState.PATROL;

    public ChaseStrategy(PatrolStrategy patrol) {
        this.patrol = patrol;
    }

    @Override
    public Position nextPosition(NormalEnemy enemy, GameWorld world) {
        Position position = enemy.getPosition();
        Position player = world.getNearestPlayer(position).getPosition();
        boolean detected = Math.abs(player.x() - position.x()) + Math.abs(player.y() - position.y())
                <= DETECTION_RANGE;
        state = detected ? EnemyState.CHASE : EnemyState.PATROL;
        return detected
                ? PathFinder.stepTowards(position, player, world)
                : patrol.nextPosition(enemy, world);
    }

    @Override
    public void reset() {
        state = EnemyState.PATROL;
        patrol.reset();
    }

    public EnemyState getState() {
        return state;
    }
}
