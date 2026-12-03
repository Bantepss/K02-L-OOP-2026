package nangorblast.enemy;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;
import java.util.Queue;

import nangorblast.common.Direction;
import nangorblast.common.Position;
import nangorblast.engine.GameWorld;

/** Pencarian jalur terpendek (BFS) untuk enemy. */
final class PathFinder {

    private PathFinder() {
    }

    /** Langkah pertama menuju target; mengembalikan from bila tidak ada jalur. */
    static Position stepTowards(Position from, Position target, GameWorld world) {
        if (from.equals(target)) {
            return from;
        }
        Map<Position, Position> firstStep = new HashMap<>();
        Queue<Position> queue = new ArrayDeque<>();
        queue.add(from);
        firstStep.put(from, from);
        while (!queue.isEmpty()) {
            Position current = queue.poll();
            for (Direction dir : Direction.values()) {
                Position next = current.move(dir);
                boolean passable = next.equals(target) || world.canEnemyEnter(next);
                if (!passable || firstStep.containsKey(next)) {
                    continue;
                }
                Position first = current.equals(from) ? next : firstStep.get(current);
                if (next.equals(target)) {
                    return world.canEnemyEnter(first) ? first : from;
                }
                firstStep.put(next, first);
                queue.add(next);
            }
        }
        return from;
    }
}
