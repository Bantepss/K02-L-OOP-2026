package nangorblast.enemy.boss;

import java.util.ArrayList;
import java.util.List;

import nangorblast.common.Position;

/** Altair menembakkan dua sinar bersilangan (+) yang berpotongan di posisi player saat Warning dimulai. */
public class XBeam implements AttackPattern {
    static final double ACTIVE_DURATION = 1.5;

    @Override
    public String getName() {
        return "X-Beam";
    }

    @Override
    public double getActiveDuration() {
        return ACTIVE_DURATION;
    }

    @Override
    public List<Position> computeTargets(Boss boss) {
        Position playerPos = boss.getWorld().getPlayer().getPosition();
        List<Position> targets = new ArrayList<>(LineTargets.through(boss.getWorld(), playerPos, true));
        for (Position pos : LineTargets.through(boss.getWorld(), playerPos, false)) {
            if (!targets.contains(pos)) {
                targets.add(pos);
            }
        }
        return targets;
    }
}
