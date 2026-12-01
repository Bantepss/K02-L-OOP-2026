package nangorblast.enemy.boss;

import java.util.List;

import nangorblast.common.Position;

/** Design pattern Strategy: setiap pola serangan boss menghitung areanya sendiri. */
public interface AttackPattern {

    String getName();

    /** Lama peringatan (Warning) sebelum serangan aktif. */
    default double getWarningDuration() {
        return Boss.WARNING_TIME;
    }

    /** Lama serangan aktif. */
    double getActiveDuration();

    /** Apakah pola ini boleh dipilih pada fase tertentu. */
    default boolean isAvailableIn(int phase) {
        return true;
    }

    /** Apakah boss menjadi rentan setelah serangan ini selesai. */
    default boolean grantsVulnerability() {
        return true;
    }

    /** Tile yang akan terkena serangan. Dihitung saat Warning dimulai dan tidak berubah sampai selesai. */
    List<Position> computeTargets(Boss boss);
}
