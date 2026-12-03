package nangorblast.gui;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import nangorblast.map.GameMap;
import nangorblast.map.InvalidMapException;
import nangorblast.map.MapLoader;

/** Model Map Maker (B03): isi map yang sedang disunting, tanpa ketergantungan pada Swing. */
public class MapDraft {
    /** Simbol yang hanya boleh ada satu pada map. */
    private static final String UNIQUE = "PBX";

    private final char[][] cells = new char[GameMap.HEIGHT][GameMap.WIDTH];

    public MapDraft() {
        clear();
    }

    /** Map kosong dengan dinding di sekeliling. */
    public void clear() {
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            Arrays.fill(cells[y], '.');
            for (int x = 0; x < GameMap.WIDTH; x++) {
                if (x == 0 || y == 0 || x == GameMap.WIDTH - 1 || y == GameMap.HEIGHT - 1) {
                    cells[y][x] = '#';
                }
            }
        }
    }

    public char get(int x, int y) {
        return cells[y][x];
    }

    /** Mengisi satu tile. Player, Boss, dan pintu keluar dipindahkan, bukan digandakan. */
    public void set(int x, int y, char symbol) {
        if (x < 0 || y < 0 || x >= GameMap.WIDTH || y >= GameMap.HEIGHT) {
            return;
        }
        if (UNIQUE.indexOf(symbol) >= 0) {
            for (char[] row : cells) {
                for (int i = 0; i < row.length; i++) {
                    if (row[i] == symbol) {
                        row[i] = '.';
                    }
                }
            }
        }
        cells[y][x] = symbol;
    }

    public List<String> toLines() {
        List<String> lines = new ArrayList<>();
        for (char[] row : cells) {
            lines.add(new String(row));
        }
        return lines;
    }

    public void load(Path path) throws IOException, InvalidMapException {
        List<String> lines = Files.readAllLines(path).stream().map(String::trim).filter(l -> !l.isEmpty()).toList();
        if (lines.size() != GameMap.HEIGHT || lines.stream().anyMatch(l -> l.length() != GameMap.WIDTH)) {
            throw new InvalidMapException("Ukuran map harus " + GameMap.WIDTH + " x " + GameMap.HEIGHT);
        }
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            cells[y] = lines.get(y).toCharArray();
        }
    }

    public void save(Path path) throws IOException {
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }
        Files.write(path, toLines());
    }

    /** Validasi dengan aturan yang sama seperti saat permainan dimulai (F00.3). */
    public Optional<String> validate() {
        try {
            Path temp = Files.createTempFile("nangor-map", ".txt");
            try {
                Files.write(temp, toLines());
                new MapLoader().loadMap(temp.toString(), null);
                return Optional.empty();
            } finally {
                Files.deleteIfExists(temp);
            }
        } catch (InvalidMapException e) {
            return Optional.of(e.getMessage());
        } catch (IOException e) {
            return Optional.of("Map tidak dapat diperiksa: " + e.getMessage());
        }
    }
}
