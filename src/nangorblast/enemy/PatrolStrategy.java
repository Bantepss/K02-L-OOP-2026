package nangorblast.enemy;

import java.util.List;

import nangorblast.common.Position;
import nangorblast.engine.GameWorld;

/** Bergerak bolak-balik mengikuti jalur patrol yang sudah ditentukan (F05.2 aturan 1). */
public class PatrolStrategy implements MovementStrategy {
    private final List<Position> patrolPath;
    private int currentIndex;
    private boolean forward = true;

    public PatrolStrategy(List<Position> patrolPath) {
        if (patrolPath.isEmpty()) {
            throw new IllegalArgumentException("Jalur patrol tidak boleh kosong.");
        }
        this.patrolPath = List.copyOf(patrolPath);
    }

    @Override
    public Position nextPosition(NormalEnemy enemy, GameWorld world) {
        Position position = enemy.getPosition();
        int onPath = patrolPath.indexOf(position);
        if (onPath < 0) {
            // Keluar jalur (misalnya setelah mengejar): kembali ke titik jalur terdekat.
            return PathFinder.stepTowards(position, patrolPath.get(getNearestIndex(position)), world);
        }
        currentIndex = onPath;
        if (patrolPath.size() == 1) {
            return position;
        }
        Position next = patrolPath.get(nextIndex());
        if (!world.canEnemyEnter(next)) {
            forward = !forward;
            next = patrolPath.get(nextIndex());
        }
        return world.canEnemyEnter(next) ? next : position;
    }

    private int nextIndex() {
        if (forward && currentIndex == patrolPath.size() - 1) {
            forward = false;
        } else if (!forward && currentIndex == 0) {
            forward = true;
        }
        return forward ? currentIndex + 1 : currentIndex - 1;
    }

    public int getNearestIndex(Position pos) {
        int best = 0;
        int bestDistance = Integer.MAX_VALUE;
        for (int i = 0; i < patrolPath.size(); i++) {
            Position point = patrolPath.get(i);
            int distance = Math.abs(point.x() - pos.x()) + Math.abs(point.y() - pos.y());
            if (distance < bestDistance) {
                bestDistance = distance;
                best = i;
            }
        }
        return best;
    }

    @Override
    public void reset() {
        currentIndex = 0;
        forward = true;
    }

    public List<Position> getPatrolPath() {
        return patrolPath;
    }
}
