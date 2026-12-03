package nangorblast.engine;

import nangorblast.bomb.Bomb;
import nangorblast.bomb.Explosion;

/** Timer, fuse bomb, ledakan, dan mekanisme map (Switch, Gate, Laser Trap) (F09.3). */
public class BombMapLoop extends GameLoopWorker {
    private final ExplosionResolver resolver;
    private final Runnable afterTick;

    public BombMapLoop(GameWorld world, ExplosionResolver resolver, Runnable afterTick) {
        super("BombMapLoop", 50, world, true);
        this.resolver = resolver;
        this.afterTick = afterTick;
    }

    @Override
    protected void tick(double deltaTime) {
        if (!world.isInitialized()) {
            return;
        }
        world.getTimer().tick(deltaTime);
        for (var player : world.getPlayers()) {
            player.update(deltaTime);
        }
        world.slideBombs(deltaTime);

        for (Bomb bomb : world.getBombs()) {
            bomb.update(deltaTime);
        }
        for (Bomb bomb : world.getBombs()) {
            if (bomb.isReadyToExplode() && bomb.explode()) {
                world.removeBomb(bomb);
                resolver.resolve(Explosion.from(bomb));
            }
        }
        for (Explosion explosion : world.getExplosions()) {
            explosion.update(deltaTime);
            resolver.applyDamage(explosion);
        }
        world.getExplosions().removeIf(e -> !e.isActive());

        world.getCurrentMap().updateMechanisms(deltaTime, world);
        afterTick.run();
    }
}
