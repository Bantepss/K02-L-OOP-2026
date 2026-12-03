package nangorblast.ui;

import java.util.List;
import java.util.Optional;

import nangorblast.block.Block;
import nangorblast.bomb.Bomb;
import nangorblast.bomb.BombType;
import nangorblast.bomb.Explosion;
import nangorblast.common.Position;
import nangorblast.enemy.Enemy;
import nangorblast.enemy.boss.Boss;
import nangorblast.enemy.boss.BossState;
import nangorblast.engine.GameState;
import nangorblast.engine.GameWorld;
import nangorblast.engine.RenderPort;
import nangorblast.map.GameMap;
import nangorblast.map.Gate;
import nangorblast.map.LaserState;
import nangorblast.map.LaserTrap;
import nangorblast.player.Player;
import nangorblast.powerup.PowerUp;

/**
 * Tampilan CLI bertema pixel (F09.3 Print Map). Satu tile map digambar sebagai dua
 * karakter berlatar warna; HUD, menu jeda, dan layar akhir memakai bingkai dan palet
 * yang sama lewat {@link Pixel}.
 */
public class Renderer implements RenderPort {
    private static final int LOW_TIME_SECONDS = 30;

    @Override
    public void render(GameWorld world) {
        if (world == null || !world.isInitialized()) {
            return;
        }
        StringBuilder sb = new StringBuilder(Pixel.frameStart());
        renderHud(world, sb);
        renderGrid(world, sb);
        renderLegend(sb);
        sb.append(Pixel.frameEnd());
        System.out.print(sb);
        System.out.flush();
    }

    // ---------------------------------------------------------------- HUD

    private void renderHud(GameWorld world, StringBuilder sb) {
        Player player = world.getPlayer();
        int seconds = (int) Math.ceil(world.getTimer().getRemainingSeconds());
        int score = world.getScore().getValue();
        int timeColor = seconds <= LOW_TIME_SECONDS ? Pixel.RED : Pixel.CYAN;

        Pixel.line(sb, Pixel.top(Pixel.AMBER));
        Pixel.line(sb, Pixel.row(" " + Pixel.bold(" BLACK FORTRESS ", Pixel.DARK, Pixel.AMBER), Pixel.AMBER));
        Pixel.line(sb, Pixel.divider(Pixel.AMBER));
        Pixel.line(sb, Pixel.row(" TIME " + Pixel.paint(String.format("%3ds", seconds), timeColor)
                + "  SCORE " + Pixel.paint(String.format("%06d", score), Pixel.GOLD), Pixel.AMBER));
        Pixel.line(sb, Pixel.row(" " + lives(player) + "  BOMB "
                + Pixel.paint((player != null ? player.getActiveBombs() : 0) + "/"
                + (player != null ? player.getBombCapacity() : 1), Pixel.GOLD)
                + "  RANGE " + Pixel.paint(String.valueOf(player != null ? player.getBlastRange() : 1),
                Pixel.GOLD), Pixel.AMBER));
        Pixel.line(sb, Pixel.row(" " + bombSelector(player), Pixel.AMBER));
        if (world.getPlayers().size() > 1) {
            Player second = world.getPlayers().get(1);
            Pixel.line(sb, Pixel.row(" P2 " + lives(second) + "  BOMB "
                    + Pixel.paint(second.getActiveBombs() + "/" + second.getBombCapacity(), Pixel.GOLD)
                    + "  RNG " + second.getBlastRange(), Pixel.AMBER));
            Pixel.line(sb, Pixel.row(" P2 " + Pixel.paint(second.getSelectedBombType().name(), Pixel.GOLD),
                    Pixel.AMBER));
        }
        if (world.getCurrentMap() instanceof GameMap gameMap && gameMap.isMechanismActive()) {
            Pixel.line(sb, Pixel.row(" " + Pixel.paint(String.format("GATE OPEN  LASER OFF %.1fs",
                    gameMap.getMechanismTimer()), Pixel.GREEN), Pixel.AMBER));
        }
        Pixel.line(sb, Pixel.bottom(Pixel.AMBER));
    }

    private String lives(Player player) {
        int count = player != null ? player.getLives() : 0;
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Player.MAX_LIVES; i++) {
            sb.append(i < count ? Pixel.paint("♥", Pixel.RED) : Pixel.paint("·", Pixel.MUTED));
        }
        return sb.toString();
    }

    /** Pilihan jenis bomb. Remote terkunci sampai Remote Detonator diambil (F02.3 aturan 3). */
    private String bombSelector(Player player) {
        BombType selected = player != null ? player.getSelectedBombType() : BombType.NORMAL;
        boolean remoteReady = player != null && player.isRemoteUnlocked();
        return slot("1 NRM", selected == BombType.NORMAL, true) + " "
                + slot("2 PMP", selected == BombType.PUMPED, true) + " "
                + slot("3 RMT", selected == BombType.REMOTE, remoteReady);
    }

    private String slot(String label, boolean selected, boolean available) {
        if (!available) {
            return Pixel.paint(label.charAt(0) + " ---", Pixel.MUTED);
        }
        return selected ? Pixel.bold("[" + label + "]", Pixel.DARK, Pixel.GOLD)
                : Pixel.paint(" " + label + " ", Pixel.INK);
    }

    // ---------------------------------------------------------------- map

    private void renderGrid(GameWorld world, StringBuilder sb) {
        GameMap map = (GameMap) world.getCurrentMap();
        Pixel.line(sb, Pixel.top(Pixel.WALL));
        for (int y = 0; y < map.getHeight(); y++) {
            StringBuilder row = new StringBuilder();
            for (int x = 0; x < map.getWidth(); x++) {
                row.append(resolveTile(new Position(x, y), world, map));
            }
            Pixel.line(sb, Pixel.row(row.toString(), Pixel.WALL));
        }
        Pixel.line(sb, Pixel.bottom(Pixel.WALL));
    }

    /** Urutan prioritas sama seperti sebelumnya: efek paling atas, lantai paling bawah. */
    private String resolveTile(Position pos, GameWorld world, GameMap map) {
        for (Explosion exp : world.getExplosions()) {
            if (exp.isActive() && exp.getAffectedTiles().contains(pos)) {
                return Pixel.tile("▓▓", Pixel.GOLD, 202);
            }
        }

        Optional<Player> occupant = world.playerAt(pos);
        if (occupant.isPresent()) {
            boolean second = occupant.get() != world.getPlayer();
            String glyph = second ? "P2" : " P";
            // Player kebal tampil lebih gelap supaya terlihat sedang dilindungi.
            return occupant.get().isInvulnerable()
                    ? Pixel.tile(glyph, Pixel.INK, 24)
                    : Pixel.tile(glyph, Pixel.DARK, second ? Pixel.GREEN : Pixel.CYAN);
        }

        Boss boss = world.getCurrentBoss();
        if (boss != null && boss.isActive() && boss.getPosition().equals(pos)) {
            return Pixel.tile(" B", Pixel.INK, 201);
        }
        for (Enemy enemy : world.getEnemies()) {
            if (enemy.isActive() && enemy.getPosition().equals(pos)) {
                return Pixel.tile(" E", Pixel.INK, Pixel.RED);
            }
        }

        if (boss != null && boss.isActive() && boss.getTargetTiles().contains(pos)) {
            return boss.getState() == BossState.WARNING
                    ? Pixel.tile(" !", Pixel.DARK, Pixel.GOLD)
                    : Pixel.tile("▓▓", Pixel.GOLD, 202);
        }

        Optional<Bomb> bomb = world.bombAt(pos);
        if (bomb.isPresent()) {
            return switch (bomb.get().getType()) {
                case NORMAL -> Pixel.tile(" o", Pixel.GOLD, 238);
                case PUMPED -> Pixel.tile(" O", 208, 238);
                case REMOTE -> Pixel.tile(" @", 213, 238);
            };
        }

        for (Block block : world.getBlocks()) {
            if (block.isActive() && block.getPosition().equals(pos)) {
                return block.isDestructible()
                        ? Pixel.tile("▒▒", 172, 94)
                        : Pixel.tile("██", Pixel.WALL, 17);
            }
        }

        for (PowerUp pu : world.getPowerUps()) {
            if (pu.isActive() && pu.getPosition().equals(pos)) {
                String glyph = switch (pu.getType()) {
                    case BOMB_UP -> " +";
                    case FIRE_UP -> " f";
                    case SPEED_UP -> " s";
                    case REMOTE_DETONATOR -> " r";
                    case HEART -> " h";
                };
                return Pixel.tile(glyph, Pixel.INK, 98);
            }
        }

        Optional<Gate> gate = map.gateAt(pos);
        if (gate.isPresent()) {
            return gate.get().isClosed()
                    ? Pixel.tile("▐▌", Pixel.AMBER, 94)
                    : Pixel.tile("::", 94, Pixel.FLOOR_A);
        }

        Optional<LaserTrap> trap = map.laserTrapAt(pos);
        if (trap.isPresent()) {
            LaserState state = trap.get().getState();
            if (state == LaserState.WARNING) {
                return Pixel.tile(" !", Pixel.DARK, Pixel.GOLD);
            }
            if (state == LaserState.ACTIVE) {
                return Pixel.tile("══", Pixel.INK, 160);
            }
            return Pixel.floor(pos.x(), pos.y());
        }

        if (map.switchAt(pos).isPresent()) {
            return Pixel.tile(" S", Pixel.DARK, 40);
        }

        if (map.isExit(pos)) {
            return Pixel.tile(" X", Pixel.DARK, 255);
        }

        if (map.getBaseTile(pos) == '#') {
            return Pixel.tile("██", Pixel.WALL, 17);
        }
        return Pixel.floor(pos.x(), pos.y());
    }

    private void renderLegend(StringBuilder sb) {
        Pixel.line(sb, " " + Pixel.tile(" P", Pixel.DARK, Pixel.CYAN) + " player "
                + Pixel.tile(" E", Pixel.INK, Pixel.RED) + " enemy "
                + Pixel.tile(" B", Pixel.INK, 201) + " boss "
                + Pixel.tile(" X", Pixel.DARK, 255) + " exit");
        Pixel.line(sb, " " + Pixel.tile(" S", Pixel.DARK, 40) + " switch "
                + Pixel.tile("▐▌", Pixel.AMBER, 94) + " gate "
                + Pixel.tile("══", Pixel.INK, 160) + " laser "
                + Pixel.tile(" !", Pixel.DARK, Pixel.GOLD) + " warning");
        Pixel.line(sb, " " + Pixel.tile("▒▒", 172, 94) + " box "
                + Pixel.tile(" o", Pixel.GOLD, 238) + Pixel.tile(" O", 208, 238)
                + Pixel.tile(" @", 213, 238) + " bomb "
                + Pixel.tile("▓▓", Pixel.GOLD, 202) + " blast "
                + Pixel.tile(" +", Pixel.INK, 98) + " item");
    }

    // ---------------------------------------------------------------- menu jeda

    @Override
    public void renderPauseMenu(List<String> options, int selectedIndex) {
        StringBuilder sb = new StringBuilder(Pixel.frameStart());
        Pixel.line(sb, Pixel.top(Pixel.AMBER));
        Pixel.line(sb, Pixel.row(Pixel.center(Pixel.bold(" PAUSED ", Pixel.DARK, Pixel.AMBER)), Pixel.AMBER));
        Pixel.line(sb, Pixel.divider(Pixel.AMBER));
        for (int i = 0; i < options.size(); i++) {
            String label = i == selectedIndex
                    ? Pixel.bold(" > " + options.get(i) + " ", Pixel.DARK, Pixel.GOLD)
                    : Pixel.paint("   " + options.get(i) + " ", Pixel.INK);
            Pixel.line(sb, Pixel.row(" " + label, Pixel.AMBER));
        }
        Pixel.line(sb, Pixel.divider(Pixel.AMBER));
        Pixel.line(sb, Pixel.row(Pixel.paint(" W/S pilih  Enter ok", Pixel.MUTED), Pixel.AMBER));
        Pixel.line(sb, Pixel.bottom(Pixel.AMBER));
        sb.append(Pixel.frameEnd());
        System.out.print(sb);
        System.out.flush();
    }

    // ---------------------------------------------------------------- layar akhir

    @Override
    public void renderGameOver(GameState result, int finalScore) {
        boolean win = result == GameState.WIN;
        int color = win ? Pixel.GREEN : Pixel.RED;
        StringBuilder sb = new StringBuilder(Pixel.frameStart());
        Pixel.line(sb, Pixel.top(color));
        Pixel.line(sb, Pixel.row(Pixel.center(
                Pixel.bold(win ? " YOU WIN " : " GAME OVER ", Pixel.DARK, color)), color));
        Pixel.line(sb, Pixel.divider(color));
        Pixel.line(sb, Pixel.row(Pixel.center(Pixel.paint("FINAL SCORE", Pixel.INK)), color));
        Pixel.line(sb, Pixel.row(Pixel.center(
                Pixel.paint(String.format("%06d", finalScore), Pixel.GOLD)), color));
        Pixel.line(sb, Pixel.divider(color));
        Pixel.line(sb, Pixel.row(Pixel.paint(" Enter kembali ke menu", Pixel.MUTED), color));
        Pixel.line(sb, Pixel.bottom(color));
        sb.append(Pixel.frameEnd());
        System.out.print(sb);
        System.out.flush();
    }
}
