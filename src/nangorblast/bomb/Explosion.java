package nangorblast.bomb;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import nangorblast.common.Entity;
import nangorblast.common.Position;
import nangorblast.player.Player;

/**
 * Efek ledakan yang berlangsung 0,5 detik (F03). Area yang terkena dihitung oleh
 * ExplosionResolver lalu diisikan lewat setAffectedTiles().
 */
public class Explosion extends Entity {
    public static final double DURATION = 0.5;

    private final int blastRange;
    private final double duration;
    private final Player owner;
    private final int damage;
    private final boolean destroysReinforced;
    private final Set<Object> alreadyHit = new HashSet<>();
    private double elapsed;
    private boolean active = true;
    private Set<Position> affectedTiles = Collections.emptySet();

    public Explosion(Position center, int blastRange, int damage, boolean destroysReinforced, Player owner) {
        super(center);
        this.blastRange = blastRange;
        this.duration = DURATION;
        this.damage = damage;
        this.destroysReinforced = destroysReinforced;
        this.owner = owner;
    }

    /** Membuat Explosion dari bomb yang baru meledak. */
    public static Explosion from(Bomb bomb) {
        return new Explosion(bomb.getPosition(), bomb.getBlastRange(), bomb.getDamage(),
                bomb.canDestroyReinforced(), bomb.getOwner());
    }

    @Override
    public synchronized void update(double deltaTime) {
        if (!active) {
            return;
        }
        elapsed += deltaTime;
        if (elapsed >= duration) {
            active = false;
        }
    }

    public synchronized boolean covers(Position pos) {
        return active && affectedTiles.contains(pos);
    }

    /**
     * Mencatat bahwa entity ini sudah terkena ledakan ini. Mengembalikan true hanya
     * pada pemanggilan pertama, sehingga satu ledakan tidak memberi damage berulang
     * (F01.2.2 aturan 2).
     */
    public synchronized boolean markHit(Object entity) {
        return alreadyHit.add(entity);
    }

    public synchronized void setAffectedTiles(Set<Position> tiles) {
        this.affectedTiles = Collections.unmodifiableSet(new HashSet<>(tiles));
    }

    public synchronized Set<Position> getAffectedTiles() { return affectedTiles; }
    public synchronized boolean isActive() { return active; }
    public int getBlastRange() { return blastRange; }
    public double getDuration() { return duration; }
    public synchronized double getElapsed() { return elapsed; }
    public Player getOwner() { return owner; }
    public int getDamage() { return damage; }
    public boolean destroysReinforced() { return destroysReinforced; }
}
