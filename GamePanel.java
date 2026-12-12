import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

/**
 * GamePanel class
 * A class that extends JPanel
 * Constructor sets background color, initializes the sprite array, and starts an animation timer
 * Tracks keyboard input and calls each sprite's update method every frame
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 11, 2026
 */

class GamePanel extends JPanel {

    /**
     * Enum representing the game states.
     */
    private enum GameState { TITLE, PLAYING, GAME_OVER }

    // A list that contains the sprites to be animated
    private final ArrayList<Sprite> sprites;
    // A set that tracks which keys are currently held down
    private final Set<Integer> keysDown;
    // Current game state
    private GameState state;
    // Reference to the tile grid for wall collision checks
    private TileGrid tileGrid;
    // Reference to the player sprite (enemies chase this)
    private Sprite playerTarget;
    // Direct reference to the player for health/damage access
    private PlayerSprite player;
    // Frame counter for periodic enemy spawning
    private int spawnCounter;
    // Random number generator for spawn positions
    private final Random random = new Random();
    // Tracks how many coins the player has collected
    private int coinsCollected;

    private static final int SPAWN_INTERVAL = 300; // frames between enemy spawns (~5s at 60fps)
    private static final int ENEMY_SIZE = 20;
    private static final int ENEMY_SPEED = 4;

    private static final int HAZARD_SPAWN_INTERVAL = 450; // frames between hazard spawns (~7.5s at 60fps)
    private static final int HAZARD_SIZE = 24;
    private static final int SPIKE_SIZE = 10;
    private static final int SPIKE_SPEED = 5;
    private static final int MIN_SPAWN_DIST = 120; // min pixel distance from player when spawning a hazard
    private static final int DAMAGE_TICK_INTERVAL = 20; // frames between damage ticks (~0.33s)
    private static final int DAMAGE_PER_TICK = 10;     // HP lost per tick
    private static final int SPIKE_DAMAGE = 15;        // fixed damage dealt by a single spike hit
    private int hazardSpawnCounter;
    private int damageTickCounter; // counts frames of enemy contact; resets on tick

    public GamePanel(Color color) {
        sprites = new ArrayList<>();
        keysDown = new HashSet<>();
        state = GameState.TITLE;
        setFocusable(true);
        setBackground(color);

        // Track key presses and releases so sprites can respond to held keys
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                keysDown.add(e.getKeyCode());
            }

            @Override
            public void keyReleased(KeyEvent e) {
                keysDown.remove(e.getKeyCode());
            }
        });

        // Sets a basic timer that updates sprites and calls repaint on a set interval (~60 FPS)
        new Timer(16, e -> {
            if (state == GameState.TITLE) {
                // Check for Enter or Space to start the game
                if (keysDown.contains(KeyEvent.VK_ENTER) || keysDown.contains(KeyEvent.VK_SPACE)) {
                    resetGame();
                    state = GameState.PLAYING;
                    keysDown.clear();
                }
            } else if (state == GameState.PLAYING) {
                // Update all sprites
                for (Sprite s : sprites) {
                    s.update(getWidth(), getHeight(), keysDown);
                }

                // Remove expired enemies (iterate in reverse to avoid index issues)
                for (int i = sprites.size() - 1; i >= 0; i--) {
                    Sprite s = sprites.get(i);
                    if (s instanceof EnemySprite && ((EnemySprite) s).isExpired()) {
                        sprites.remove(i);
                    }
                }

                // Remove dead spikes (wall hit or timeout)
                for (int i = sprites.size() - 1; i >= 0; i--) {
                    Sprite s = sprites.get(i);
                    if (s instanceof SpikeSprite && ((SpikeSprite) s).isDead()) {
                        sprites.remove(i);
                    }
                }

                // Convert exploded hazards into 8 spikes, then remove the hazard
                for (int i = sprites.size() - 1; i >= 0; i--) {
                    Sprite s = sprites.get(i);
                    if (s instanceof HazardSprite && ((HazardSprite) s).isExploded()) {
                        double cx = s.getX() + HAZARD_SIZE / 2.0;
                        double cy = s.getY() + HAZARD_SIZE / 2.0;
                        spawnSpikes(cx, cy);
                        sprites.remove(i);
                    }
                }

                // Check enemy ↔ player overlap and apply tick-based damage
                int pSize = player.getSize();
                boolean enemyTouching = false;
                for (Sprite s : sprites) {
                    if (s instanceof EnemySprite && overlaps(
                            player.getX(), player.getY(), pSize,
                            s.getX(), s.getY(), ENEMY_SIZE)) {
                        enemyTouching = true;
                        break;
                    }
                }
                if (enemyTouching) {
                    damageTickCounter++;
                    if (damageTickCounter >= DAMAGE_TICK_INTERVAL) {
                        damageTickCounter = 0;
                        player.damage(DAMAGE_PER_TICK);
                    }
                } else {
                    damageTickCounter = 0;
                }

                // Check spike ↔ player overlap: deal a fixed amount of damage once per spike,
                // then consume that spike so it cannot hit again.
                for (Sprite s : sprites) {
                    if (s instanceof SpikeSprite && !((SpikeSprite) s).isHit()
                            && overlaps(
                            player.getX(), player.getY(), pSize,
                            s.getX(), s.getY(), SPIKE_SIZE)) {
                        ((SpikeSprite) s).markHit();
                        player.damage(SPIKE_DAMAGE);
                    }
                }

                // Check coin ↔ player overlap and collect
                for (Sprite s : sprites) {
                    if (s instanceof CoinSprite && !((CoinSprite) s).isCollected()
                            && overlaps(
                            player.getX(), player.getY(), pSize,
                            s.getX(), s.getY(), ((CoinSprite) s).getSize())) {
                        ((CoinSprite) s).collect();
                        coinsCollected++;
                    }
                }

                // Remove collected coins
                for (int i = sprites.size() - 1; i >= 0; i--) {
                    Sprite s = sprites.get(i);
                    if (s instanceof CoinSprite && ((CoinSprite) s).isCollected()) {
                        sprites.remove(i);
                    }
                }

                // Periodically spawn a new enemy
                spawnCounter++;
                if (spawnCounter >= SPAWN_INTERVAL && tileGrid != null) {
                    spawnCounter = 0;
                    spawnEnemy();
                }

                // Periodically spawn a new hazard
                hazardSpawnCounter++;
                if (hazardSpawnCounter >= HAZARD_SPAWN_INTERVAL && tileGrid != null) {
                    hazardSpawnCounter = 0;
                    spawnHazard();
                }

                // Check for game over
                if (player.isDead()) {
                    state = GameState.GAME_OVER;
                    keysDown.clear();
                }
            } else if (state == GameState.GAME_OVER) {
                // Check for Enter or Space to return to title
                if (keysDown.contains(KeyEvent.VK_ENTER) || keysDown.contains(KeyEvent.VK_SPACE)) {
                    state = GameState.TITLE;
                    keysDown.clear();
                }
            }
            repaint();
        }).start();
    }

    // Method to add sprites to the game panel
    public void addSprite(Sprite s) {
        this.sprites.add(s);
    }

    /**
     * Sets the game context needed for enemy spawning.
     * Must be called after the player sprite is created.
     *
     * @param grid   the tile grid for wall collision checks
     * @param player the player sprite that enemies will chase
     */
    public void setGameContext(TileGrid grid, Sprite player) {
        this.tileGrid = grid;
        this.playerTarget = player;
        this.player = (PlayerSprite) player;
    }

    /**
     * Resets all dynamic game state so the game can be restarted.
     * Clears spawned enemies/hazards/spikes, resets counters,
     * restores health, and un-collects any remaining coins.
     */
    private void resetGame() {
        // Remove all dynamic sprites (enemies, spikes, hazards)
        ArrayList<Sprite> toRemove = new ArrayList<>();
        for (Sprite s : sprites) {
            if (s instanceof EnemySprite || s instanceof SpikeSprite || s instanceof HazardSprite) {
                toRemove.add(s);
            }
        }
        sprites.removeAll(toRemove);

        // Reset player
        player.resetHealth();
        coinsCollected = 0;
        spawnCounter = 0;
        hazardSpawnCounter = 0;
        damageTickCounter = 0;

        // Uncollect any coins still in the list (shouldn't happen since we remove them,
        // but safe to do in case of re-entry)
        for (Sprite s : sprites) {
            if (s instanceof CoinSprite) {
                ((CoinSprite) s).uncollect();
            }
        }
    }

    /**
     * Returns true if two axis-aligned bounding boxes overlap.
     */
    private static boolean overlaps(double ax, double ay, int asize,
                                    double bx, double by, int bsize) {
        return ax < bx + bsize && ax + asize > bx
            && ay < by + bsize && ay + asize > by;
    }

    /**
     * Spawns a new EnemySprite at a random open cell along the inner border
     * (row 1, last row-1, col 1, or last col-1), skipping cells that are walls.
     */
    private void spawnEnemy() {
        int rows = tileGrid.getRows();
        int cols = tileGrid.getCols();
        int tileSize = tileGrid.getTileSize();

        // Candidate edge cells: top row, bottom row, left col, right col (inner border)
        ArrayList<int[]> candidates = new ArrayList<>();

        // Top edge (row 1)
        for (int c = 1; c < cols - 1; c++) {
            if (!tileGrid.isWall(c, 1)) candidates.add(new int[]{c, 1});
        }
        // Bottom edge (row rows-2)
        for (int c = 1; c < cols - 1; c++) {
            if (!tileGrid.isWall(c, rows - 2)) candidates.add(new int[]{c, rows - 2});
        }
        // Left edge (col 1)
        for (int r = 2; r < rows - 2; r++) {
            if (!tileGrid.isWall(1, r)) candidates.add(new int[]{1, r});
        }
        // Right edge (col cols-2)
        for (int r = 2; r < rows - 2; r++) {
            if (!tileGrid.isWall(cols - 2, r)) candidates.add(new int[]{cols - 2, r});
        }

        if (candidates.isEmpty()) return;

        int[] cell = candidates.get(random.nextInt(candidates.size()));
        int offset = (tileSize - ENEMY_SIZE) / 2;
        // Add random jitter (±4px) so overlapping enemies are visually distinguishable
        int jitterX = random.nextInt(9) - 4;
        int jitterY = random.nextInt(9) - 4;
        int px = cell[0] * tileSize + offset + jitterX;
        int py = cell[1] * tileSize + offset + jitterY;

        EnemySprite enemy = new EnemySprite(px, py, ENEMY_SIZE, ENEMY_SPEED, tileGrid, playerTarget);
        sprites.add(enemy);
    }

    /**
     * Spawns a new HazardSprite at a random open interior cell that is at least
     * MIN_SPAWN_DIST pixels away from the player.
     */
    private void spawnHazard() {
        int rows = tileGrid.getRows();
        int cols = tileGrid.getCols();
        int tileSize = tileGrid.getTileSize();

        ArrayList<int[]> candidates = new ArrayList<>();
        for (int r = 2; r < rows - 2; r++) {
            for (int c = 2; c < cols - 2; c++) {
                if (tileGrid.isWall(c, r)) continue;
                // Center of this cell
                double cellX = c * tileSize + tileSize / 2.0;
                double cellY = r * tileSize + tileSize / 2.0;
                double dx = cellX - playerTarget.getX();
                double dy = cellY - playerTarget.getY();
                if (dx * dx + dy * dy < (double) MIN_SPAWN_DIST * MIN_SPAWN_DIST) continue;
                candidates.add(new int[]{c, r});
            }
        }

        if (candidates.isEmpty()) return;

        int[] cell = candidates.get(random.nextInt(candidates.size()));
        int offset = (tileSize - HAZARD_SIZE) / 2;
        int px = cell[0] * tileSize + offset;
        int py = cell[1] * tileSize + offset;

        sprites.add(new HazardSprite(px, py, HAZARD_SIZE));
    }

    /**
     * Spawns 8 spikes flying outward from (cx, cy) in all cardinal and
     * diagonal directions at equal speed.
     */
    private void spawnSpikes(double cx, double cy) {
        double s = SPIKE_SPEED;
        double d = s / Math.sqrt(2.0); // normalized diagonal component
        double[][] dirs = {
            {0, -s}, {d, -d}, {s, 0}, {d, d},
            {0, s},  {-d, d}, {-s, 0}, {-d, -d}
        };
        for (double[] dir : dirs) {
            sprites.add(new SpikeSprite(cx, cy, dir[0], dir[1], SPIKE_SIZE, tileGrid));
        }
    }

    // Method that draws based on current game state
    protected void paintComponent(Graphics g) {
        // This super call is required!
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;

        if (state == GameState.TITLE) {
            drawTitleScreen(g2d, getWidth(), getHeight());
        } else if (state == GameState.PLAYING) {
            // Draw all sprites
            for (Sprite s : sprites) {
                s.draw(g2d, s.getX(), s.getY(), getWidth(), getHeight());
            }
            // Draw HUD overlay
            drawHUD(g2d, getWidth(), getHeight());
        } else {
            // GAME_OVER: still draw the world behind the overlay
            for (Sprite s : sprites) {
                s.draw(g2d, s.getX(), s.getY(), getWidth(), getHeight());
            }
            drawGameOverScreen(g2d, getWidth(), getHeight());
        }
    }

    /**
     * Draws the title screen with the game name, goal, controls, and start prompt.
     */
    private void drawTitleScreen(Graphics2D g, int width, int height) {
        // Dark navy background
        g.setColor(new Color(0x1a, 0x1a, 0x2e));
        g.fillRect(0, 0, width, height);

        int centerX = width / 2;

        // Title: "Survivor RPG"
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 48));
        FontMetrics fm = g.getFontMetrics();
        int y = height / 2 - 100;
        drawCentered(g, "Survivor RPG", centerX, y, fm);

        // Goal
        g.setColor(new Color(0x66, 0xff, 0x66));
        g.setFont(new Font("Arial", Font.PLAIN, 18));
        fm = g.getFontMetrics();
        y += 50;
        drawCentered(g, "Goal: Survive the maze and avoid the walls!", centerX, y, fm);

        // Controls
        g.setColor(new Color(0x66, 0xcc, 0xff));
        g.setFont(new Font("Arial", Font.PLAIN, 18));
        fm = g.getFontMetrics();
        y += 40;
        drawCentered(g, "Controls: Arrow Keys to Move", centerX, y, fm);

        // Start prompt
        g.setColor(new Color(0xcc, 0xcc, 0xcc));
        g.setFont(new Font("Arial", Font.BOLD, 22));
        fm = g.getFontMetrics();
        y += 60;
        drawCentered(g, "Press Enter to Start", centerX, y, fm);
    }

    /**
     * Helper to draw a centered string at a given baseline y.
     */
    private void drawCentered(Graphics2D g, String text, int centerX, int y, FontMetrics fm) {
        int textWidth = fm.stringWidth(text);
        g.drawString(text, centerX - textWidth / 2, y);
    }

    /**
     * Draws the HUD: health bar + HP number in the top-left,
     * coin count in the top-right.
     */
    private void drawHUD(Graphics2D g, int width, int height) {
        int margin = 10;
        int barWidth = 180;
        int barHeight = 18;
        int barX = margin;
        int barY = margin;

        // --- Health bar background (dark) ---
        g.setColor(new Color(0x33, 0x33, 0x33));
        g.fillRoundRect(barX, barY, barWidth, barHeight, 6, 6);

        // --- Health bar fill (green → red as HP drops) ---
        double hpRatio = (double) player.getHealth() / player.getMaxHealth();
        int fillW = (int) (barWidth * hpRatio);
        Color hpColor;
        if (hpRatio > 0.5) {
            hpColor = new Color(0x4C, 0xAF, 0x50);   // green
        } else if (hpRatio > 0.25) {
            hpColor = new Color(0xFF, 0xC1, 0x07);   // yellow
        } else {
            hpColor = new Color(0xF4, 0x43, 0x36);   // red
        }
        if (fillW > 0) {
            g.setColor(hpColor);
            g.fillRoundRect(barX, barY, fillW, barHeight, 6, 6);
        }

        // --- Health bar outline ---
        g.setColor(Color.WHITE);
        g.drawRoundRect(barX, barY, barWidth - 1, barHeight - 1, 6, 6);

        // --- HP text ---
        g.setFont(new Font("Arial", Font.BOLD, 14));
        FontMetrics fm = g.getFontMetrics();
        String hpText = player.getHealth() + " / " + player.getMaxHealth();
        g.setColor(Color.WHITE);
        int hpTextX = barX + barWidth + 10;
        int hpTextY = barY + barHeight / 2 + fm.getAscent() / 2 - 2;
        g.drawString(hpText, hpTextX, hpTextY);

        // --- Coin count (top-right) ---
        g.setFont(new Font("Arial", Font.BOLD, 16));
        fm = g.getFontMetrics();
        String coinText = "Coins: " + coinsCollected;
        int coinTextW = fm.stringWidth(coinText);
        g.setColor(new Color(255, 215, 0)); // gold
        g.drawString(coinText, width - coinTextW - margin, barY + barHeight / 2 + fm.getAscent() / 2 - 2);

        // Small coin icon next to the text
        int iconSize = 12;
        int iconX = width - coinTextW - margin - iconSize - 6;
        int iconY = barY + barHeight / 2 - iconSize / 2;
        g.setColor(new Color(255, 215, 0)); // gold
        g.fillOval(iconX, iconY, iconSize, iconSize);
        g.setColor(new Color(0xB8, 0x86, 0x0B));
        g.drawOval(iconX, iconY, iconSize - 1, iconSize - 1);
    }

    /**
     * Draws a semi-transparent game over overlay.
     */
    private void drawGameOverScreen(Graphics2D g, int width, int height) {
        // Dim the background
        g.setColor(new Color(0, 0, 0, 160));
        g.fillRect(0, 0, width, height);

        int centerX = width / 2;

        // "Game Over"
        g.setColor(new Color(0xF4, 0x43, 0x36));
        g.setFont(new Font("Arial", Font.BOLD, 52));
        FontMetrics fm = g.getFontMetrics();
        int y = height / 2 - 40;
        drawCentered(g, "Game Over", centerX, y, fm);

        // Coin summary
        g.setColor(new Color(255, 215, 0)); // gold
        g.setFont(new Font("Arial", Font.BOLD, 24));
        fm = g.getFontMetrics();
        y += 50;
        drawCentered(g, "Coins collected: " + coinsCollected, centerX, y, fm);

        // Restart prompt
        g.setColor(new Color(0xcc, 0xcc, 0xcc));
        g.setFont(new Font("Arial", Font.PLAIN, 18));
        fm = g.getFontMetrics();
        y += 50;
        drawCentered(g, "Press Enter to return to title", centerX, y, fm);
    }

}

