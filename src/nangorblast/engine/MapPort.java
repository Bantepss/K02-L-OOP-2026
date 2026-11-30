package nangorblast.engine;

import java.util.List;

import nangorblast.common.Position;

/**
 * Kontrak antara engine (Farhan) dan map (Nasywa). GameMap cukup menambahkan
 * "implements MapPort"; nama dan parameter method mengikuti class diagram GameMap.
 *
 * Aturan kerja sama:
 * - Block (Indestructible, Destructible) dibuat oleh MapLoader dan didaftarkan lewat
 *   GameWorld.addBlock(); engine mengurus pergerakan, ledakan, dan Power-Up dari block itu.
 * - updateMechanisms() dipanggil setiap tick oleh thread Bomb dan Map. Posisi player
 *   dibaca dari world.getPlayer() (misalnya untuk Switch). Bila Laser Trap mengenai
 *   player, panggil world.damagePlayer() agar respawn dan kondisi LOSE ditangani engine.
 */
public interface MapPort {

    int getWidth();

    int getHeight();

    Position getPlayerSpawn();

    List<Position> getEnemySpawns();

    Position getBossSpawn();

    Position getExitPosition();

    /** Apakah tile ini dapat dilalui menurut jenis tile-nya (Gate CLOSED dan sejenisnya tidak). */
    boolean isWalkable(Position pos, GameWorld world);

    /** Apakah tile ini menghentikan penyebaran Explosion, misalnya Gate CLOSED (F03 aturan 12). */
    boolean blocksExplosion(Position pos, GameWorld world);

    boolean isExit(Position pos);

    /** Memperbarui Switch, Gate, dan Laser Trap (F07). */
    void updateMechanisms(double deltaTime, GameWorld world);
}
