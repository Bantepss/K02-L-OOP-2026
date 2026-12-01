package nangorblast.enemy.boss;

import java.util.ArrayList;
import java.util.List;

import nangorblast.common.Position;
import nangorblast.engine.GameWorld;

/** Menghitung tile serangan berbentuk garis lurus yang berhenti pada block (F05.3.1 aturan 8). */
final class LineTargets {

    private LineTargets() {
    }

    /**
     * Tile satu baris (horizontal) atau satu kolom (vertikal) yang melewati origin,
     * diperluas ke dua arah sampai bertemu block, penghalang map, atau batas map.
     */
    static List<Position> through(GameWorld world, Position origin, boolean horizontal) {
        List<Position> tiles = new ArrayList<>();
        if (!world.isInBounds(origin) || world.blocksBossAttack(origin)) {
            return tiles;
        }
        tiles.add(origin);
        int dx = horizontal ? 1 : 0;
        int dy = horizontal ? 0 : 1;
        for (int sign : new int[] {-1, 1}) {
            Position next = new Position(origin.x() + sign * dx, origin.y() + sign * dy);
            while (!world.blocksBossAttack(next)) {
                tiles.add(next);
                next = new Position(next.x() + sign * dx, next.y() + sign * dy);
            }
        }
        return tiles;
    }

    /** Garis yang bergeser satu tile tegak lurus dari origin (untuk serangan dua garis berdekatan). */
    static List<Position> shifted(GameWorld world, Position origin, boolean horizontal, int offset) {
        Position moved = horizontal
                ? new Position(origin.x(), origin.y() + offset)
                : new Position(origin.x() + offset, origin.y());
        return through(world, moved, horizontal);
    }
}
