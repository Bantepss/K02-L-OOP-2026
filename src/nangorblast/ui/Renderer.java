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

public class Renderer implements RenderPort {

    @Override
    public void render(GameWorld world) {
        if (world == null || !world.isInitialized()) {
            return;
        }
        StringBuilder sb = new StringBuilder();
        // Clear screen & mengembalikan kursor ke pojok kiri atas
        sb.append("\033[H\033[2J");

        renderHUD(world, sb);
        renderGrid(world, sb);
        renderLegend(sb);

        System.out.print(sb);
        System.out.flush();
    }

    private void renderHUD(GameWorld world, StringBuilder sb) {
        Player player = world.getPlayer();
        int lives = player != null ? player.getLives() : 0;
        int score = world.getScore().getValue();
        int remainingSec = (int) Math.ceil(world.getTimer().getRemainingSeconds());
        BombType selectedBomb = player != null ? player.getSelectedBombType() : BombType.NORMAL;

        sb.append("====================================================\n");
        sb.append(String.format(" NANGOR BLAST - BLACK FORTRESS | Time: %3ds | Score: %d%n",
                remainingSec, score));
        sb.append(String.format(" Lives: %d | Bomb: %-6s | Active: %d/%d | Range: %d%n",
                lives,
                selectedBomb,
                player != null ? player.getActiveBombs() : 0,
                player != null ? player.getBombCapacity() : 1,
                player != null ? player.getBlastRange() : 1));

        if (world.getCurrentMap() instanceof GameMap gameMap && gameMap.isMechanismActive()) {
            sb.append(String.format(" [SECURITY OVERRIDE] Gate OPEN & Laser OFF: %.1fs%n",
                    gameMap.getMechanismTimer()));
        }
        sb.append("====================================================\n");
    }

    private void renderGrid(GameWorld world, StringBuilder sb) {
        GameMap map = (GameMap) world.getCurrentMap();
        int width = map.getWidth();
        int height = map.getHeight();

        for (int y = 0; y < height; y++) {
            sb.append("  ");
            for (int x = 0; x < width; x++) {
                Position pos = new Position(x, y);
                char symbol = resolveSymbol(pos, world, map);
                sb.append(symbol).append(' ');
            }
            sb.append('\n');
        }
    }

    private char resolveSymbol(Position pos, GameWorld world, GameMap map) {
        // 1. Efek Explosion (*) paling prioritas agar terlihat jelas
        for (Explosion exp : world.getExplosions()) {
            if (exp.isActive() && exp.getAffectedTiles().contains(pos)) {
                return '*';
            }
        }

        // 2. Player (P)
        Player player = world.getPlayer();
        if (player != null && player.isAlive() && player.getPosition().equals(pos)) {
            return 'P';
        }

        // 3. Boss (B) & Normal Enemy (E)
        Boss boss = world.getCurrentBoss();
        if (boss != null && boss.isActive() && boss.getPosition().equals(pos)) {
            return 'B';
        }
        for (Enemy enemy : world.getEnemies()) {
            if (enemy.isActive() && enemy.getPosition().equals(pos)) {
                return 'E';
            }
        }

        // Area serangan boss: '!' saat peringatan, '*' saat serangan aktif (F05.3.1)
        if (boss != null && boss.isActive() && boss.getTargetTiles().contains(pos)) {
            return boss.getState() == BossState.WARNING ? '!' : '*';
        }

        // 4. Bomb aktif (visualnya beda per jenis)
        Optional<Bomb> bombOpt = world.bombAt(pos);
        if (bombOpt.isPresent()) {
            return switch (bombOpt.get().getType()) {
                case NORMAL -> 'o';
                case PUMPED -> 'O';
                case REMOTE -> '@';
            };
        }

        // 5. Block aktif (# / D)
        for (Block block : world.getBlocks()) {
            if (block.isActive() && block.getPosition().equals(pos)) {
                return block.isDestructible() ? 'D' : '#';
            }
        }

        // 6. Power-Up (+, f, s, r, h)
        for (PowerUp pu : world.getPowerUps()) {
            if (pu.isActive() && pu.getPosition().equals(pos)) {
                return switch (pu.getType()) {
                    case BOMB_UP -> '+';
                    case FIRE_UP -> 'f';
                    case SPEED_UP -> 's';
                    case REMOTE_DETONATOR -> 'r';
                    case HEART -> 'h';
                };
            }
        }

        // 7. Mekanisme lingkungan Black Fortress (Gate, Laser Trap, Switch)
        Optional<Gate> gateOpt = map.gateAt(pos);
        if (gateOpt.isPresent()) {
            return gateOpt.get().isClosed() ? 'G' : 'g';
        }

        Optional<LaserTrap> trapOpt = map.laserTrapAt(pos);
        if (trapOpt.isPresent()) {
            LaserState state = trapOpt.get().getState();
            if (state == LaserState.WARNING) {
                return '!';
            } else if (state == LaserState.ACTIVE) {
                return 'L';
            }
            return '.';
        }

        if (map.switchAt(pos).isPresent()) {
            return 'S';
        }

        // 8. Exit (X) atau tile dasar (.)
        if (map.isExit(pos)) {
            return 'X';
        }
        return map.getBaseTile(pos);
    }

    private void renderLegend(StringBuilder sb) {
        sb.append("----------------------------------------------------\n");
        sb.append(" [P]Player [E]Enemy [B]Boss [X]Exit [#]Wall [D]Box\n");
        sb.append(" [S]Switch [G/g]Gate [L]Laser [!]Warning [o/O/@]Bomb [*]Blast\n");
    }

    @Override
    public void renderPauseMenu(List<String> options, int selectedIndex) {
        StringBuilder sb = new StringBuilder();
        sb.append("\033[H\033[2J");
        sb.append("====================================\n");
        sb.append("            GAME PAUSED             \n");
        sb.append("====================================\n");
        for (int i = 0; i < options.size(); i++) {
            String prefix = (i == selectedIndex) ? " > " : "   ";
            sb.append(prefix).append(options.get(i)).append('\n');
        }
        sb.append("====================================\n");
        System.out.print(sb);
        System.out.flush();
    }

    @Override
    public void renderGameOver(GameState result, int finalScore) {
        StringBuilder sb = new StringBuilder();
        sb.append("\033[H\033[2J");
        sb.append("====================================\n");
        if (result == GameState.WIN) {
            sb.append("       CONGRATULATIONS - WIN!       \n");
        } else {
            sb.append("             GAME OVER              \n");
        }
        sb.append("====================================\n");
        sb.append(" Final Score: ").append(finalScore).append('\n');
        sb.append("====================================\n");
        System.out.print(sb);
        System.out.flush();
    }
}