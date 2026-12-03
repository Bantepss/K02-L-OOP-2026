package nangorblast.map;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import nangorblast.block.DestructibleBlock;
import nangorblast.block.IndestructibleBlock;
import nangorblast.common.Position;
import nangorblast.engine.GameWorld;
import nangorblast.engine.MapLoaderPort;
import nangorblast.powerup.PowerUp;
import nangorblast.powerup.PowerUpType;

public class MapLoader implements MapLoaderPort {

    @Override
    public GameMap loadMap(String filePath, GameWorld world) throws InvalidMapException {
        List<String> lines;
        try {
            lines = Files.readAllLines(Path.of(filePath));
        } catch (IOException e) {
            throw new InvalidMapException("Gagal membaca file map: " + filePath, e);
        }

        // Hapus baris kosong di akhir jika ada
        List<String> rows = new ArrayList<>();
        for (String line : lines) {
            if (!line.trim().isEmpty()) {
                rows.add(line.trim());
            }
        }

        if (rows.size() != GameMap.HEIGHT) {
            throw new InvalidMapException(
                    "Jumlah baris map harus " + GameMap.HEIGHT + ", ditemukan: " + rows.size());
        }

        char[][] baseTiles = new char[GameMap.HEIGHT][GameMap.WIDTH];
        Position playerSpawn = null;
        List<Position> enemySpawns = new ArrayList<>();
        Position bossSpawn = null;
        Position exitPosition = null;
        List<Switch> switches = new ArrayList<>();
        List<Gate> gates = new ArrayList<>();
        List<LaserTrap> laserTraps = new ArrayList<>();

        for (int y = 0; y < GameMap.HEIGHT; y++) {
            String row = rows.get(y);
            if (row.length() != GameMap.WIDTH) {
                throw new InvalidMapException(
                        "Panjang baris ke-" + (y + 1) + " harus " + GameMap.WIDTH + ", ditemukan: " + row.length());
            }

            for (int x = 0; x < GameMap.WIDTH; x++) {
                char symbol = row.charAt(x);
                Position pos = new Position(x, y);
                baseTiles[y][x] = symbol;

                switch (symbol) {
                    case '#' -> {
                        if (world != null) {
                            world.addBlock(new IndestructibleBlock(pos));
                        }
                    }
                    case 'D' -> {
                        baseTiles[y][x] = '.';
                        if (world != null) {
                            world.addBlock(new DestructibleBlock(pos));
                        }
                    }
                    case 'P' -> {
                        if (playerSpawn != null) {
                            throw new InvalidMapException("Ditemukan lebih dari satu titik spawn Player (P).");
                        }
                        playerSpawn = pos;
                        baseTiles[y][x] = '.';
                    }
                    case 'E' -> {
                        enemySpawns.add(pos);
                        baseTiles[y][x] = '.';
                    }
                    case 'B' -> {
                        if (bossSpawn != null) {
                            throw new InvalidMapException("Ditemukan lebih dari satu titik spawn Boss (B).");
                        }
                        bossSpawn = pos;
                        baseTiles[y][x] = '.';
                    }
                    case 'X' -> {
                        if (exitPosition != null) {
                            throw new InvalidMapException("Ditemukan lebih dari satu pintu keluar (X).");
                        }
                        exitPosition = pos;
                        baseTiles[y][x] = 'X';
                    }
                    case 'S' -> switches.add(new Switch(pos));
                    case 'G' -> gates.add(new Gate(pos));
                    case 'L' -> laserTraps.add(new LaserTrap(pos));
                    case '.' -> {} // jalan kosong yang bisa dilewati
                    case '+', 'f', 's', 'r', 'h' -> {
                        baseTiles[y][x] = '.';
                        if (world != null) {
                            world.addPowerUp(new PowerUp(powerUpType(symbol), pos));
                        }
                    }
                    default -> throw new InvalidMapException(
                            "Simbol tidak dikenal '" + symbol + "' pada koordinat (" + x + "," + y + ").");
                }
            }
        }

        GameMap gameMap = new GameMap(
                baseTiles,
                playerSpawn,
                enemySpawns,
                bossSpawn,
                exitPosition,
                switches,
                gates,
                laserTraps
        );

        MapValidator.validate(gameMap);
        return gameMap;
    }

    private static PowerUpType powerUpType(char symbol) {
        return switch (symbol) {
            case '+' -> PowerUpType.BOMB_UP;
            case 'f' -> PowerUpType.FIRE_UP;
            case 's' -> PowerUpType.SPEED_UP;
            case 'r' -> PowerUpType.REMOTE_DETONATOR;
            default -> PowerUpType.HEART;
        };
    }
}
