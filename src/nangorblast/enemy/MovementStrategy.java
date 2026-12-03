package nangorblast.enemy;

import nangorblast.common.Position;
import nangorblast.engine.GameWorld;

/** Design pattern Strategy: menentukan tile berikutnya yang dituju Normal Enemy. */
public interface MovementStrategy {

    /** Tile berdampingan yang dituju, atau posisi enemy saat ini bila harus diam. */
    Position nextPosition(NormalEnemy enemy, GameWorld world);

    void reset();
}
