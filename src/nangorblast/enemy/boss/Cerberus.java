package nangorblast.enemy.boss;

import java.util.List;
import java.util.Random;

import nangorblast.common.Position;
import nangorblast.engine.GameWorld;
import nangorblast.score.Score;

/** Boss Black Fortress pertama: Missile Barrage dan Laser Sweep. Setelah kalah, Altair muncul. */
public class Cerberus extends Boss {
    public static final int MAX_HEALTH = 4;

    public Cerberus(Position position, GameWorld world, Random random) {
        super(position, MAX_HEALTH, Score.BLACK_FORTRESS_BOSS_POINTS, world, random);
    }

    @Override
    public String getName() {
        return "Cerberus";
    }

    @Override
    protected List<AttackPattern> createPatterns() {
        return List.of(new MissileBarrage(), new LaserSweep());
    }
}
