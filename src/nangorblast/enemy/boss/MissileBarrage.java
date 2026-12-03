package nangorblast.enemy.boss;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import nangorblast.common.Position;
import nangorblast.engine.GameWorld;

/**
 * Cerberus menargetkan 3 tile kosong yang berbeda (5 pada fase 2). Satu di antaranya
 * posisi player saat Warning dimulai, sisanya acak. Semua misil menghantam setelah Warning.
 */
public class MissileBarrage implements AttackPattern {
    static final double ACTIVE_DURATION = 1.0;
    static final int MISSILES_PHASE1 = 3;
    static final int MISSILES_PHASE2 = 5;

    @Override
    public String getName() {
        return "Missile Barrage";
    }

    @Override
    public double getActiveDuration() {
        return ACTIVE_DURATION;
    }

    @Override
    public List<Position> computeTargets(Boss boss) {
        GameWorld world = boss.getWorld();
        int missiles = boss.getCurrentPhase() >= 2 ? MISSILES_PHASE2 : MISSILES_PHASE1;
        Position playerPos = boss.getTargetPlayer().getPosition();

        List<Position> candidates = new ArrayList<>();
        for (int y = 0; y < world.getCurrentMap().getHeight(); y++) {
            for (int x = 0; x < world.getCurrentMap().getWidth(); x++) {
                Position pos = new Position(x, y);
                if (!pos.equals(playerPos) && world.isEmptyTile(pos)) {
                    candidates.add(pos);
                }
            }
        }
        Collections.shuffle(candidates, boss.getRandom());

        List<Position> targets = new ArrayList<>();
        targets.add(playerPos);
        for (Position pos : candidates) {
            if (targets.size() >= missiles) {
                break;
            }
            targets.add(pos);
        }
        return targets;
    }
}
