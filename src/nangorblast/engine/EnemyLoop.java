package nangorblast.engine;

import nangorblast.enemy.Enemy;
import nangorblast.enemy.NormalEnemy;
import nangorblast.enemy.boss.Boss;

/** Memperbarui Normal Enemy dan boss, kontak dengan player, dan kemunculan boss berikutnya (F09.3). */
public class EnemyLoop extends GameLoopWorker {
    private final Runnable afterTick;

    public EnemyLoop(GameWorld world, Runnable afterTick) {
        super("EnemyLoop", 50, world, true);
        this.afterTick = afterTick;
    }

    @Override
    protected void tick(double deltaTime) {
        if (!world.isInitialized()) {
            return;
        }
        for (Enemy enemy : world.getEnemies()) {
            if (enemy.isActive()) {
                if (enemy instanceof NormalEnemy normal) {
                    normal.update(deltaTime, world);
                } else {
                    enemy.update(deltaTime);
                }
                touchPlayerIfOverlapping(enemy);
            }
        }
        Boss boss = world.getCurrentBoss();
        if (boss != null) {
            boss.update(deltaTime);
            if (boss.isActive()) {
                touchPlayerIfOverlapping(boss);
            } else {
                world.spawnNextBoss();
            }
        }
        afterTick.run();
    }

    /** Kontak dengan Normal Enemy atau boss mengurangi satu nyawa (F01.2.2 aturan 1). */
    private void touchPlayerIfOverlapping(Enemy enemy) {
        for (var player : world.getAlivePlayers()) {
            if (enemy.getPosition().equals(player.getPosition())) {
                world.damagePlayer(player);
            }
        }
    }
}
