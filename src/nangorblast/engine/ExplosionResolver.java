package nangorblast.engine;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import nangorblast.audio.AudioPlayer;
import nangorblast.audio.SoundEffect;
import nangorblast.block.Block;
import nangorblast.bomb.Bomb;
import nangorblast.bomb.Explosion;
import nangorblast.common.Direction;
import nangorblast.common.Position;
import nangorblast.enemy.Enemy;
import nangorblast.enemy.boss.Boss;

/**
 * Menghitung dan menerapkan efek Explosion (F03): penyebaran, kerusakan block,
 * damage ke player dan musuh, serta chain reaction yang dibatasi MAX_CHAIN_DEPTH.
 * Dipanggil dengan world lock dipegang.
 */
public class ExplosionResolver {
    private static final System.Logger LOG = System.getLogger(ExplosionResolver.class.getName());
    static final int MAX_CHAIN_DEPTH = 10;

    private final GameWorld world;

    public ExplosionResolver(GameWorld world) {
        this.world = world;
    }

    public void resolve(Explosion explosion) {
        resolve(explosion, 0);
    }

    private void resolve(Explosion explosion, int depth) {
        List<Block> hitBlocks = new ArrayList<>();
        Set<Position> tiles = new LinkedHashSet<>();
        tiles.add(explosion.getPosition());
        for (Direction dir : Direction.values()) {
            spreadInDirection(explosion, dir, tiles, hitBlocks);
        }
        explosion.setAffectedTiles(tiles);
        AudioPlayer.get().play(SoundEffect.EXPLOSION);
        world.addExplosion(explosion);
        destroyBlocks(explosion, hitBlocks);
        applyDamage(explosion);
        triggerChain(explosion, depth);
    }

    /**
     * Menyebar ke satu arah sejauh blastRange. Berhenti pada block atau penghalang map.
     * Tile block tidak menjadi bagian area (F03.2 aturan 7 dan 9); block yang dapat
     * dihancurkan dicatat untuk dihancurkan.
     */
    private void spreadInDirection(Explosion e, Direction dir, Set<Position> tiles, List<Block> hitBlocks) {
        Position pos = e.getPosition();
        for (int i = 0; i < e.getBlastRange(); i++) {
            pos = pos.move(dir);
            if (stopsSpread(pos)) {
                return;
            }
            Optional<Block> block = world.blockAt(pos);
            if (block.isPresent()) {
                if (block.get().isDestructible()) {
                    hitBlocks.add(block.get());
                }
                return;
            }
            tiles.add(pos);
        }
    }

    private boolean stopsSpread(Position pos) {
        return !world.isInBounds(pos) || world.getCurrentMap().blocksExplosion(pos, world);
    }

    private void destroyBlocks(Explosion e, List<Block> hitBlocks) {
        for (Block block : hitBlocks) {
            block.hitByExplosion();
            if (!block.isActive()) {
                world.onBlockDestroyed(block);
            }
        }
    }

    /**
     * Memberi damage ke player, musuh, dan bomb yang berada dalam area. Aman dipanggil
     * berulang selama ledakan aktif: setiap entity hanya terkena sekali per ledakan.
     */
    public void applyDamage(Explosion e) {
        if (!e.isActive()) {
            return;
        }
        for (var player : world.getAlivePlayers()) {
            if (e.covers(player.getPosition()) && e.markHit(player)) {
                world.damagePlayer(player);
            }
        }
        List<Enemy> targets = new ArrayList<>(world.getEnemies());
        if (world.getCurrentBoss() != null) {
            targets.add(world.getCurrentBoss());
        }
        for (Enemy enemy : targets) {
            if (enemy.isActive() && e.covers(enemy.getPosition()) && e.markHit(enemy)) {
                if (enemy.takeDamage(e.getDamage())) {
                    awardKill(enemy);
                }
            }
        }
    }

    private void awardKill(Enemy enemy) {
        AudioPlayer.get().play(SoundEffect.ENEMY_DEFEATED);
        if (enemy instanceof Boss boss) {
            world.getScore().addBossKill(boss.getName());
            LOG.log(System.Logger.Level.INFO, "Boss dikalahkan: {0}", boss.getName());
        } else {
            world.getScore().addNormalEnemyKill();
        }
    }

    /** Bomb lain dalam area langsung meledak (F02.3 aturan 7), dengan kedalaman dibatasi. */
    private void triggerChain(Explosion e, int depth) {
        for (Bomb bomb : world.getBombs()) {
            if (!bomb.isActive() || !e.covers(bomb.getPosition()) || !e.markHit(bomb)) {
                continue;
            }
            bomb.trigger();
            if (depth + 1 >= MAX_CHAIN_DEPTH) {
                LOG.log(System.Logger.Level.WARNING, "Chain reaction dibatasi pada kedalaman {0}", MAX_CHAIN_DEPTH);
                continue;
            }
            if (bomb.explode()) {
                world.removeBomb(bomb);
                resolve(Explosion.from(bomb), depth + 1);
            }
        }
    }
}
