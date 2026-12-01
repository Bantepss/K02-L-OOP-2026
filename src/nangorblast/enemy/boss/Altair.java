package nangorblast.enemy.boss;

import java.util.List;
import java.util.Random;

import nangorblast.common.Position;
import nangorblast.engine.GameWorld;
import nangorblast.score.Score;

/** Boss Black Fortress kedua: Vega Beam (fase 1) dan X-Beam. Pada fase 2, Vega Beam digantikan X-Beam. */
public class Altair extends Boss {
    public static final int MAX_HEALTH = 4;

    public Altair(Position position, GameWorld world, Random random) {
        super(position, MAX_HEALTH, Score.BLACK_FORTRESS_BOSS_POINTS, world, random);
    }

    @Override
    public String getName() {
        return "Altair";
    }

    @Override
    protected List<AttackPattern> createPatterns() {
        return List.of(new VegaBeam(), new XBeam());
    }
}
