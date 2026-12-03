package nangorblast.enemy.boss;

import java.util.ArrayList;
import java.util.List;

import nangorblast.common.Position;
import nangorblast.engine.GameWorld;

/**
 * Cerberus menyerang seluruh tile pada satu baris atau kolom yang melewati player.
 * Pada fase 2, dua baris atau kolom yang berdekatan terkena.
 */
public class LaserSweep implements AttackPattern {
    static final double ACTIVE_DURATION = 1.0;

    @Override
    public String getName() {
        return "Laser Sweep";
    }

    @Override
    public double getActiveDuration() {
        return ACTIVE_DURATION;
    }

    @Override
    public List<Position> computeTargets(Boss boss) {
        GameWorld world = boss.getWorld();
        Position playerPos = boss.getTargetPlayer().getPosition();
        boolean horizontal = boss.getRandom().nextBoolean();

        List<Position> targets = new ArrayList<>(LineTargets.through(world, playerPos, horizontal));
        if (boss.getCurrentPhase() >= 2) {
            int offset = boss.getRandom().nextBoolean() ? 1 : -1;
            List<Position> second = LineTargets.shifted(world, playerPos, horizontal, offset);
            if (second.isEmpty()) {
                second = LineTargets.shifted(world, playerPos, horizontal, -offset);
            }
            targets.addAll(second);
        }
        return targets;
    }
}
