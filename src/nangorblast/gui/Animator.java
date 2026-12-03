package nangorblast.gui;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * Menghaluskan gerak: posisi gambar tiap objek mendekati tile tujuannya dengan kecepatan
 * objek itu, sehingga karakter meluncur antar tile alih-alih melompat.
 */
class Animator {
    /** Jarak (tile) yang dianggap pindah seketika, misalnya respawn. */
    private static final double TELEPORT_DISTANCE = 1.6;

    /** Posisi gambar dan arah hadap satu objek. */
    static final class Motion {
        double x;
        double y;
        int faceX;
        int faceY = 1;
        boolean moving;
    }

    private final Map<Object, Motion> motions = new IdentityHashMap<>();

    void clear() {
        motions.clear();
    }

    /** Memajukan semua posisi gambar sejauh waktu yang berlalu. */
    void advance(List<Snapshot.Actor> actors, double deltaSeconds) {
        Map<Object, Motion> next = new IdentityHashMap<>();
        for (Snapshot.Actor actor : actors) {
            Motion m = motions.get(actor.id());
            if (m == null) {
                m = new Motion();
                m.x = actor.x();
                m.y = actor.y();
            }
            double dx = actor.x() - m.x;
            double dy = actor.y() - m.y;
            double distance = Math.hypot(dx, dy);
            m.moving = distance > 0.001;
            if (m.moving) {
                if (Math.abs(dx) > Math.abs(dy)) {
                    m.faceX = (int) Math.signum(dx);
                    m.faceY = 0;
                } else {
                    m.faceX = 0;
                    m.faceY = (int) Math.signum(dy);
                }
                double step = actor.speed() * deltaSeconds;
                if (distance <= step || distance > TELEPORT_DISTANCE) {
                    m.x = actor.x();
                    m.y = actor.y();
                } else {
                    m.x += dx / distance * step;
                    m.y += dy / distance * step;
                }
            }
            next.put(actor.id(), m);
        }
        motions.clear();
        motions.putAll(next);
    }

    Motion of(Snapshot.Actor actor) {
        return motions.get(actor.id());
    }
}
