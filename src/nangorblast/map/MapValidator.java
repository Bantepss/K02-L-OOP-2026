package nangorblast.map;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

import nangorblast.common.Direction;
import nangorblast.common.Position;

public final class MapValidator {
    private MapValidator() {}

    public static void validate(GameMap map) throws InvalidMapException {
        if (map == null) {
            throw new InvalidMapException("Objek map bernilai null.");
        }
        if (map.getWidth() != GameMap.WIDTH || map.getHeight() != GameMap.HEIGHT) {
            throw new InvalidMapException("Ukuran map harus 14x10 tile.");
        }
        if (map.getPlayerSpawn() == null) {
            throw new InvalidMapException("Map harus memiliki tepat 1 titik spawn Player (P).");
        }
        if (map.getEnemySpawns().size() != 5) {
            throw new InvalidMapException(
                    "Map harus memiliki tepat 5 titik spawn Normal Enemy (E), ditemukan: "
                            + map.getEnemySpawns().size());
        }
        if (map.getBossSpawn() == null) {
            throw new InvalidMapException("Map harus memiliki tepat 1 titik spawn Boss (B).");
        }
        if (map.getExitPosition() == null) {
            throw new InvalidMapException("Map harus memiliki tepat 1 pintu keluar (X).");
        }

        // Validasi seluruh titik spawn berada pada tile yang tidak terhalang permanen & unik
        Set<Position> spawnPositions = new HashSet<>();
        validateSpawnTile(map, map.getPlayerSpawn(), spawnPositions, "Player");
        for (Position enemyPos : map.getEnemySpawns()) {
            validateSpawnTile(map, enemyPos, spawnPositions, "Normal Enemy");
        }
        validateSpawnTile(map, map.getBossSpawn(), spawnPositions, "Boss");
        validateSpawnTile(map, map.getExitPosition(), spawnPositions, "Exit");

        // Validasi jalur dengan BFS dari Player ke Boss dan Exit (mempertimbangkan Gate terbuka lewat Switch)
        boolean canReachBoss = hasValidPathBFS(map.getPlayerSpawn(), map.getBossSpawn(), map);
        if (!canReachBoss) {
            throw new InvalidMapException("Tidak ada jalur yang dapat dilalui Player menuju Boss.");
        }

        boolean canReachExit = hasValidPathBFS(map.getPlayerSpawn(), map.getExitPosition(), map);
        if (!canReachExit) {
            throw new InvalidMapException("Tidak ada jalur yang dapat dilalui Player menuju Exit.");
        }
    }

    private static void validateSpawnTile(
            GameMap map, Position pos, Set<Position> used, String label) throws InvalidMapException {
        if (!map.inBounds(pos) || map.getBaseTile(pos) == '#') {
            throw new InvalidMapException("Titik spawn " + label + " berada di luar map atau di atas dinding.");
        }
        if (!used.add(pos)) {
            throw new InvalidMapException("Titik spawn " + label + " saling menempati posisi " + pos + ".");
        }
    }

    // Cek jalur BFS dari start ke target.
    // Destructible Block (D) dapat dihancurkan dengan bomb dan Gate (G) dapat dibuka jika Switch (S) terjangkau dari start.
    public static boolean hasValidPathBFS(Position start, Position target, GameMap map) {
        boolean switchReachable = canReachAnySwitch(start, map);
        Set<Position> visited = new HashSet<>();
        Queue<Position> queue = new ArrayDeque<>();

        queue.add(start);
        visited.add(start);

        while (!queue.isEmpty()) {
            Position curr = queue.poll();
            if (curr.equals(target)) {
                return true;
            }
            for (Direction dir : Direction.values()) {
                Position next = curr.move(dir);
                if (!map.inBounds(next) || visited.contains(next)) {
                    continue;
                }
                char tile = map.getBaseTile(next);
                if (tile == '#') {
                    continue;
                }
                if (tile == 'G' && !switchReachable) {
                    continue;
                }
                visited.add(next);
                queue.add(next);
            }
        }
        return false;
    }

    private static boolean canReachAnySwitch(Position start, GameMap map) {
        if (map.getSwitches().isEmpty()) {
            return false;
        }
        Set<Position> visited = new HashSet<>();
        Queue<Position> queue = new ArrayDeque<>();
        queue.add(start);
        visited.add(start);

        while (!queue.isEmpty()) {
            Position curr = queue.poll();
            if (map.switchAt(curr).isPresent()) {
                return true;
            }
            for (Direction dir : Direction.values()) {
                Position next = curr.move(dir);
                if (!map.inBounds(next) || visited.contains(next)) {
                    continue;
                }
                char tile = map.getBaseTile(next);
                if (tile == '#' || tile == 'G') {
                    continue;
                }
                visited.add(next);
                queue.add(next);
            }
        }
        return false;
    }
}