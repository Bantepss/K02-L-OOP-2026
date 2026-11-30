package nangorblast.engine;

/**
 * Memuat dan memvalidasi map dari file (F00.2, F00.3). Dilengkapi oleh Nasywa
 * (MapLoader.loadMap). Melempar exception bila map tidak valid; pesannya
 * ditampilkan ke pemain dan permainan tidak dimulai.
 */
@FunctionalInterface
public interface MapLoaderPort {

    MapPort loadMap(String filePath, GameWorld world) throws Exception;
}
