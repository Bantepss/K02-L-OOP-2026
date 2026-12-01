package nangorblast.enemy.boss;

import java.util.List;

import nangorblast.common.Position;

/** Altair menembakkan sinar ke satu baris atau kolom yang melewati player. Hanya pada fase 1. */
public class VegaBeam implements AttackPattern {
    static final double ACTIVE_DURATION = 1.0;

    @Override
    public String getName() {
        return "Vega Beam";
    }

    @Override
    public double getActiveDuration() {
        return ACTIVE_DURATION;
    }

    /** Pada fase 2, Vega Beam digantikan oleh X-Beam. */
    @Override
    public boolean isAvailableIn(int phase) {
        return phase < 2;
    }

    @Override
    public List<Position> computeTargets(Boss boss) {
        Position playerPos = boss.getWorld().getPlayer().getPosition();
        return LineTargets.through(boss.getWorld(), playerPos, boss.getRandom().nextBoolean());
    }
}
