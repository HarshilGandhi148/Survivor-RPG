import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.image.BufferedImage;
import java.awt.event.KeyEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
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
    private enum GameState { TITLE, INSTRUCTIONS, PLAYING, GAME_OVER, YOU_WON }

    // A list that contains the sprites to be animated
    private final ArrayList<Sprite> sprites;
    // A set that tracks which keys are currently held down
    private final Set<Integer> keysDown;
    // Current game state
    private GameState state;
    // Reference to the tile grid for wall collision checks
    private TileGrid tileGrid;
    // Direct reference to the player for health/damage access
    private PlayerSprite player;
    // Frame counter for periodic enemy spawning
    private int spawnCounter;
    // Random number generator for spawn positions
    private final Random random = new Random();
    // Tracks how many coins the player has collected
    private int coinsCollected;
    // Total number of coins in the level (for win condition)
    private int totalCoins;
    // Current level index (0-based)
    private int currentLevel = 0;
    // Current level's configuration (difficulty, layout, spawn positions)
    private LevelConfig levelConfig;
    // Reference to the exit portal for level-completion checks
    private ExitSprite exit;
    // The map's background + walls, drawn once per level (they never change)
    // and copied to the screen each frame instead of being redrawn
    private BufferedImage mapLayer;
    // The menu background, drawn once (it never changes)
    private BufferedImage menuBackground;

    // Only the parts of the screen that change are redrawn each frame. On a
    // remote display like Ed, redrawing and sending the whole window 60 times
    // a second is what made the game lag.
    private boolean fullRepaintNeeded = true;
    private GameState lastPaintedState;
    // Where each sprite was drawn last frame (so its old spot gets cleared)
    private Map<Sprite, Rectangle> lastBounds = new IdentityHashMap<>();
    // The HUD's values last frame; the HUD is only redrawn when they change
    private String lastHud = "";
    // On menu screens: the area with animations (icons, pulsing prompt)
    private Rectangle menuAnim;
    // True once the current menu screen has been drawn in full
    private boolean menuPainted;

    // HUD fonts, created once instead of every frame
    private static final Font HUD_HP_FONT = new Font("Arial", Font.BOLD, 14);
    private static final Font HUD_COIN_FONT = new Font("Arial", Font.BOLD, 16);
    private static final Font HUD_LEVEL_FONT = new Font("Arial", Font.BOLD, 11);
    private static final Font[] HUD_NAME_FONTS = new Font[19]; // index = point size
    static {
        for (int size = 10; size <= 18; size++) {
            HUD_NAME_FONTS[size] = new Font("Arial", Font.BOLD, size);
        }
    }

    // Play-field dimensions. The window is taller by HEADER so the HUD
    // occupies a reserved strip and never overlaps the map.
    private static final int MAP_W = 800;
    private static final int MAP_H = 600;
    private static final int HEADER = 60;

    private static final int COIN_GRAB_INSET = 3; // coin hitbox is the gold disc minus this margin
    private static final int HAZARD_SIZE = 24;
    private static final int SPIKE_SIZE = 10;
    private static final double SPIKE_SPEED = 3.5; // px/frame (slower than the player's 5)
    private static final int MIN_SPAWN_DIST = 120; // min pixel distance from player when spawning a hazard
    private static final int MAX_HAZARD_DIST = 280; // hazards prefer to spawn within this distance (7 tiles)
    private static final int MIN_ENEMY_SPAWN_DIST = 200; // min pixel distance from player when spawning an enemy
    private static final int ENEMY_HIT_DAMAGE = 10;    // HP lost when an enemy touches the player
    private static final int ENEMY_STUN_FRAMES = 60;   // enemy freezes for ~1s after a hit
    private static final int HIT_COOLDOWN_FRAMES = 45; // ~0.75s where the player can't be hit by enemies
    private static final int SPIKE_DAMAGE = 15;        // fixed damage dealt by a single spike hit
    private int hazardSpawnCounter;
    private static final int FIRST_HAZARD_DELAY = 24; // first hazard spawns ~0.4s into each level
    private int hitCooldown; // frames left before enemies can hit the player again
    private static final int HUD_COIN_SPIN_FRAMES = 24; // length of the HUD coin's pickup spin (~0.4s)
    private int hudCoinSpin; // frames left in the HUD coin's pickup spin (0 = facing forward)
    private boolean firstEnemySpawned;
    private boolean skipLevelRequested; // set when N is pressed during play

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
                // add() returns false if the key was already held, so holding N
                // (which auto-repeats) only skips one level
                boolean newPress = keysDown.add(e.getKeyCode());
                if (newPress && e.getKeyCode() == KeyEvent.VK_N && state == GameState.PLAYING) {
                    skipLevelRequested = true;
                }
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
                    loadLevel(0);
                    state = GameState.PLAYING;
                    keysDown.clear();
                } else if (keysDown.contains(KeyEvent.VK_I)) {
                    // I opens the instructions page
                    state = GameState.INSTRUCTIONS;
                    keysDown.clear();
                }
            } else if (state == GameState.INSTRUCTIONS) {
                // Esc (or Backspace) goes back to the title screen
                if (keysDown.contains(KeyEvent.VK_ESCAPE) || keysDown.contains(KeyEvent.VK_BACK_SPACE)) {
                    state = GameState.TITLE;
                    keysDown.clear();
                }
            } else if (state == GameState.PLAYING) {
                // Update all sprites
                for (Sprite s : sprites) {
                    s.update(MAP_W, MAP_H, keysDown);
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

                // Check enemy ↔ player overlap. An enemy that touches the player
                // deals one hit, then is stunned (frozen) so the player can escape.
                // After any hit, the player briefly can't be hit again so
                // stacked enemies don't all land at once.
                if (hitCooldown > 0) {
                    hitCooldown--;
                }
                for (Sprite s : sprites) {
                    if (s instanceof EnemySprite) {
                        EnemySprite enemy = (EnemySprite) s;
                        if (hitCooldown == 0 && !enemy.isStunned() && touchesPlayer(
                                enemy.getX(), enemy.getY(), enemy.getWidth(), enemy.getHeight())) {
                            player.damage(ENEMY_HIT_DAMAGE);
                            enemy.stun(ENEMY_STUN_FRAMES);
                            hitCooldown = HIT_COOLDOWN_FRAMES;
                        }
                    }
                }

                // Check spike ↔ player overlap: deal a fixed amount of damage once per spike,
                // then consume that spike so it cannot hit again.
                for (Sprite s : sprites) {
                    if (s instanceof SpikeSprite && !((SpikeSprite) s).isHit()
                            && touchesPlayer(s.getX(), s.getY(), SPIKE_SIZE, SPIKE_SIZE)) {
                        ((SpikeSprite) s).markHit();
                        player.damage(SPIKE_DAMAGE);
                    }
                }

                // Check coin ↔ player overlap and collect
                if (hudCoinSpin > 0) {
                    hudCoinSpin--;
                }
                // The coin hitbox is slightly inside the gold disc, so the knight
                // has to actually touch the coin rather than its empty corners
                for (Sprite s : sprites) {
                    if (!(s instanceof CoinSprite)) continue;
                    CoinSprite coin = (CoinSprite) s;
                    int grab = coin.getSize() - COIN_GRAB_INSET * 2;
                    if (!coin.isCollected() && touchesPlayer(
                            coin.getX() + COIN_GRAB_INSET, coin.getY() + COIN_GRAB_INSET, grab, grab)) {
                        coin.collect();
                        coinsCollected++;
                        hudCoinSpin = HUD_COIN_SPIN_FRAMES; // spin the HUD coin icon
                    }
                }

                // Activate the exit once all coins are collected
                if (exit != null && !exit.isActive()
                        && coinsCollected >= totalCoins && totalCoins > 0) {
                    exit.activate();
                }

                // Level complete: all coins collected AND player reaches the active exit,
                // or the player pressed N to skip the level
                boolean reachedExit = exit != null && exit.isActive()
                        && touchesPlayer(exit.getX(), exit.getY(), exit.getSize(), exit.getSize());
                if (reachedExit || skipLevelRequested) {
                    skipLevelRequested = false;
                    if (currentLevel + 1 < Levels.COUNT) {
                        loadLevel(currentLevel + 1);
                    } else {
                        state = GameState.YOU_WON;
                        keysDown.clear();
                    }
                }

                // Periodically spawn a new enemy (only if below the level's max)
                spawnCounter++;
                int currentInterval = firstEnemySpawned
                        ? levelConfig.getEnemySpawnInterval()
                        : levelConfig.getFirstEnemyDelay();
                if (spawnCounter >= currentInterval && tileGrid != null) {
                    spawnCounter = 0;
                    int enemyCount = 0;
                    for (Sprite s : sprites) {
                        if (s instanceof EnemySprite) enemyCount++;
                    }
                    if (enemyCount < levelConfig.getMaxEnemies()) {
                        spawnEnemy();
                    }
                    firstEnemySpawned = true;
                }

                // Periodically spawn a new hazard
                hazardSpawnCounter++;
                if (hazardSpawnCounter >= levelConfig.getHazardSpawnInterval() && tileGrid != null) {
                    hazardSpawnCounter = 0;
                    spawnHazard();
                }

                // Check for game over
                if (player.isDead()) {
                    state = GameState.GAME_OVER;
                    keysDown.clear();
                }
            } else if (state == GameState.GAME_OVER || state == GameState.YOU_WON) {
                // Check for Enter or Space to return to title
                if (keysDown.contains(KeyEvent.VK_ENTER) || keysDown.contains(KeyEvent.VK_SPACE)) {
                    state = GameState.TITLE;
                    keysDown.clear();
                }
            }
            refreshScreen();
            SwingUtilities.invokeLater(() -> Toolkit.getDefaultToolkit().sync());
        }).start();
    }

    // Method to add sprites to the game panel
    public void addSprite(Sprite s) {
        this.sprites.add(s);
    }

    /**
     * Loads the given level (0-based index), rebuilding the tile grid,
     * walls, player, coins, and exit portal. Resets all dynamic game
     * state so each level starts fresh with full player health.
     *
     * @param levelIndex 0, 1, or 2
     */
    public void loadLevel(int levelIndex) {
        this.currentLevel = levelIndex;
        this.levelConfig = Levels.get(levelIndex);

        // Rebuild the tile grid from the new layout
        this.tileGrid = new TileGrid(levelConfig.getLayout());
        int tileSize = tileGrid.getTileSize();

        // Clear all sprites and rebuild the static + player + coin + exit set
        sprites.clear();

        // Background + walls are drawn once into mapLayer (behind everything)
        WallSprite walls = new WallSprite(tileGrid, new Color(0x2a, 0x2a, 0x4a));
        mapLayer = new BufferedImage(MAP_W, MAP_H, BufferedImage.TYPE_INT_RGB);
        Graphics2D mg = mapLayer.createGraphics();
        drawMapBackground(mg, MAP_W, MAP_H);
        walls.draw(mg, 0, 0, MAP_W, MAP_H);
        mg.dispose();

        // Player centered in the configured start cell, full health
        int[] start = levelConfig.getPlayerStart();
        PlayerSprite p = new PlayerSprite(
            start[0] * tileSize, start[1] * tileSize, tileSize, 5, Color.WHITE, tileGrid);
        this.player = p;
        p.resetHealth();
        sprites.add(p);

        // Coins spread across the map
        int coinSize = 20;
        int coinOffset = (tileSize - coinSize) / 2;
        for (int[] cell : levelConfig.getCoinCells()) {
            int px = cell[0] * tileSize + coinOffset;
            int py = cell[1] * tileSize + coinOffset;
            sprites.add(new CoinSprite(px, py, coinSize));
        }
        totalCoins = levelConfig.getCoinCells().length;
        coinsCollected = 0;

        // Exit portal on the edge (locked until all coins are collected)
        int[] ex = levelConfig.getExitCell();
        ExitSprite e = new ExitSprite(ex[0] * tileSize, ex[1] * tileSize, tileSize);
        this.exit = e;
        sprites.add(e);

        // Reset all dynamic counters
        spawnCounter = 0;
        // Start the hazard timer nearly full so the first hazard appears
        // FIRST_HAZARD_DELAY frames into the level instead of a full interval in
        hazardSpawnCounter = levelConfig.getHazardSpawnInterval() - FIRST_HAZARD_DELAY;
        hitCooldown = 0;
        hudCoinSpin = 0;
        fullRepaintNeeded = true;
        skipLevelRequested = false;
        firstEnemySpawned = false;
    }

    /**
     * Returns true if two axis-aligned rectangles overlap.
     */
    private static boolean overlaps(double ax, double ay, int aw, int ah,
                                    double bx, double by, int bw, int bh) {
        return ax < bx + bw && ax + aw > bx
            && ay < by + bh && ay + ah > by;
    }

    /**
     * Returns true if the given rectangle overlaps the player's hitbox.
     */
    private boolean touchesPlayer(double bx, double by, int bw, int bh) {
        return overlaps(player.getX(), player.getY(), player.getWidth(), player.getHeight(),
                        bx, by, bw, bh);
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

        // Don't spawn enemies right on top of the player (coins sit on border cells)
        candidates.removeIf(c -> distToPlayerCenter(c[0], c[1]) < MIN_ENEMY_SPAWN_DIST);

        if (candidates.isEmpty()) return;

        int[] cell = candidates.get(random.nextInt(candidates.size()));
        // Add random jitter (±4px) so overlapping enemies are visually distinguishable.
        // The enemy centers its own hitbox inside the tile.
        int jitterX = random.nextInt(9) - 4;
        int jitterY = random.nextInt(9) - 4;
        int px = cell[0] * tileSize + jitterX;
        int py = cell[1] * tileSize + jitterY;

        EnemySprite enemy = new EnemySprite(px, py, tileSize, levelConfig.getEnemySpeed(), tileGrid, player);
        sprites.add(enemy);
    }

    /**
     * Spawns a new HazardSprite on an open cell the player can actually walk
     * to (never inside a sealed-off area), between MIN_SPAWN_DIST and
     * MAX_HAZARD_DIST pixels from the player so it's close enough to matter.
     * If no cell fits that range, any reachable cell at least MIN_SPAWN_DIST
     * away is used instead.
     */
    private void spawnHazard() {
        int rows = tileGrid.getRows();
        int cols = tileGrid.getCols();
        int tileSize = tileGrid.getTileSize();
        boolean[][] reachable = reachableFromPlayer();

        ArrayList<int[]> nearby = new ArrayList<>();
        ArrayList<int[]> fallback = new ArrayList<>();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (!reachable[r][c]) continue;
                double dist = distToPlayerCenter(c, r);
                if (dist < MIN_SPAWN_DIST) continue;
                fallback.add(new int[]{c, r});
                if (dist <= MAX_HAZARD_DIST) {
                    nearby.add(new int[]{c, r});
                }
            }
        }

        ArrayList<int[]> candidates = nearby.isEmpty() ? fallback : nearby;
        if (candidates.isEmpty()) return;

        int[] cell = candidates.get(random.nextInt(candidates.size()));
        int offset = (tileSize - HAZARD_SIZE) / 2;
        int px = cell[0] * tileSize + offset;
        int py = cell[1] * tileSize + offset;

        sprites.add(new HazardSprite(px, py, HAZARD_SIZE));
    }

    /**
     * Flood-fills the open cells starting from the player's cell.
     *
     * @return reachable[row][col] is true if the player can walk to that cell
     */
    private boolean[][] reachableFromPlayer() {
        int rows = tileGrid.getRows();
        int cols = tileGrid.getCols();
        boolean[][] reachable = new boolean[rows][cols];
        int[] start = tileGrid.pixelToGrid(player.getX() + player.getWidth() / 2.0,
                                           player.getY() + player.getHeight() / 2.0);
        if (tileGrid.isWall(start[0], start[1])) return reachable;

        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(start);
        reachable[start[1]][start[0]] = true;
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            int[] cell = queue.poll();
            for (int[] d : dirs) {
                int c = cell[0] + d[0];
                int r = cell[1] + d[1];
                if (!tileGrid.isWall(c, r) && !reachable[r][c]) {
                    reachable[r][c] = true;
                    queue.add(new int[]{c, r});
                }
            }
        }
        return reachable;
    }

    /**
     * Returns the pixel distance from the center of grid cell (col, row)
     * to the center of the player.
     */
    private double distToPlayerCenter(int col, int row) {
        int tileSize = tileGrid.getTileSize();
        double cellX = col * tileSize + tileSize / 2.0;
        double cellY = row * tileSize + tileSize / 2.0;
        double dx = cellX - (player.getX() + player.getWidth() / 2.0);
        double dy = cellY - (player.getY() + player.getHeight() / 2.0);
        return Math.sqrt(dx * dx + dy * dy);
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
        // SpikeSprite takes its top-left corner, so offset by half its size to center it
        double half = SPIKE_SIZE / 2.0;
        for (double[] dir : dirs) {
            sprites.add(new SpikeSprite(cx - half, cy - half, dir[0], dir[1], SPIKE_SIZE, tileGrid));
        }
    }

    // Method that draws based on current game state
    protected void paintComponent(Graphics g) {
        // This super call is required!
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;

        int w = getWidth();
        int h = getHeight();
        // The part of the screen being redrawn (often just a small area)
        Rectangle clip = g2d.getClipBounds();
        if (clip == null) {
            clip = new Rectangle(0, 0, w, h);
        }

        if (state == GameState.TITLE) {
            menuAnim = null;
            drawTitleScreen(g2d, w, h);
            menuPainted = true;
        } else if (state == GameState.INSTRUCTIONS) {
            menuAnim = null;
            drawInstructionsScreen(g2d, w, h);
            menuPainted = true;
        } else if (state == GameState.PLAYING) {
            // Reserved header strip for the HUD (map is offset below it)
            boolean headerVisible = clip.y <= HEADER;
            if (headerVisible) {
                g2d.setColor(new Color(0x0a, 0x0a, 0x14));
                g2d.fillRect(0, 0, w, HEADER);
                g2d.setColor(new Color(0x33, 0x33, 0x55));
                g2d.drawLine(0, HEADER, w, HEADER);
            }

            // Render the map in the original 800x600 space, shifted down
            g2d.translate(0, HEADER);
            g2d.drawImage(mapLayer, 0, 0, null); // pre-drawn background + walls
            Rectangle mapClip = new Rectangle(clip.x, clip.y - HEADER, clip.width, clip.height);
            for (Sprite s : sprites) {
                // Skip sprites outside the area being redrawn
                Rectangle b = s.getDrawBounds();
                if (b == null || b.intersects(mapClip)) {
                    s.draw(g2d, s.getX(), s.getY(), MAP_W, MAP_H);
                }
            }
            g2d.translate(0, -HEADER);

            // HUD panels live in the header strip
            if (headerVisible) {
                drawHUD(g2d, w, HEADER);
            }
        } else if (state == GameState.GAME_OVER) {
            // GAME_OVER: themed end screen (draws its own background)
            menuAnim = null;
            drawGameOverScreen(g2d, w, h);
            menuPainted = true;
        } else if (state == GameState.YOU_WON) {
            // YOU_WON: themed end screen (draws its own background)
            menuAnim = null;
            drawWinScreen(g2d, w, h);
            menuPainted = true;
        }
    }

    /**
     * Redraws only what changed since the last frame. The whole window is
     * redrawn only when the screen or level changes. During play, just the
     * areas around sprites (where they were and where they are now) and the
     * HUD (when its numbers change) are redrawn. On menus, just the animated
     * icons and prompt are redrawn.
     */
    private void refreshScreen() {
        List<Rectangle> areas = changedAreas();
        if (areas == null) {
            repaint(); // redraw the whole window
            return;
        }
        for (Rectangle r : areas) {
            paintImmediately(r); // redraw just this area, right now
        }
    }

    /**
     * Returns the areas of the screen that changed since the last frame, or
     * null if the whole window should be redrawn.
     */
    private List<Rectangle> changedAreas() {
        boolean full = fullRepaintNeeded || state != lastPaintedState
            || (state != GameState.PLAYING && !menuPainted);
        if (state != lastPaintedState) {
            menuAnim = null; // recorded again when the new screen is drawn
            menuPainted = false;
        }
        fullRepaintNeeded = false;
        lastPaintedState = state;

        if (state != GameState.PLAYING) {
            if (full) {
                return null;
            }
            List<Rectangle> areas = new ArrayList<>();
            if (menuAnim != null) {
                areas.add(menuAnim); // a screen with no animation needs nothing
            }
            return areas;
        }

        // Work out which areas of the map changed
        List<Rectangle> dirty = new ArrayList<>();
        Map<Sprite, Rectangle> now = new IdentityHashMap<>();
        for (Sprite s : sprites) {
            Rectangle r = s.getDrawBounds();
            if (r == null) {
                full = true; // unknown size: just redraw everything
                continue;
            }
            now.put(s, r);
            Rectangle old = lastBounds.get(s);
            Rectangle area = (old == null || old.isEmpty()) ? r : (r.isEmpty() ? old : old.union(r));
            if (!area.isEmpty()) {
                dirty.add(new Rectangle(area.x, area.y + HEADER, area.width, area.height));
            }
        }
        // Sprites that were removed: clear where they were
        for (Map.Entry<Sprite, Rectangle> e : lastBounds.entrySet()) {
            Rectangle old = e.getValue();
            if (!now.containsKey(e.getKey()) && !old.isEmpty()) {
                dirty.add(new Rectangle(old.x, old.y + HEADER, old.width, old.height));
            }
        }
        lastBounds = now;

        String hud = player.getHealth() + "," + coinsCollected + "," + totalCoins
            + "," + hudCoinSpin + "," + currentLevel;
        if (!hud.equals(lastHud)) {
            lastHud = hud;
            dirty.add(new Rectangle(0, 0, getWidth(), HEADER + 1));
        }

        if (full) {
            return null;
        }

        // Join areas that touch, so each spot is only redrawn once
        Rectangle screen = new Rectangle(0, 0, getWidth(), getHeight());
        boolean merged = true;
        while (merged) {
            merged = false;
            for (int i = 0; i < dirty.size() && !merged; i++) {
                Rectangle a = dirty.get(i);
                Rectangle grown = new Rectangle(a.x - 4, a.y - 4, a.width + 8, a.height + 8);
                for (int j = i + 1; j < dirty.size(); j++) {
                    if (grown.intersects(dirty.get(j))) {
                        dirty.set(i, a.union(dirty.get(j)));
                        dirty.remove(j);
                        merged = true;
                        break;
                    }
                }
            }
        }

        long area = 0;
        for (Rectangle r : dirty) {
            area += (long) r.width * r.height;
        }
        if (area > (long) screen.width * screen.height / 2) {
            return null; // most of the screen changed anyway
        }
        List<Rectangle> areas = new ArrayList<>();
        for (Rectangle r : dirty) {
            Rectangle onScreen = r.intersection(screen);
            if (!onScreen.isEmpty()) {
                areas.add(onScreen);
            }
        }
        return areas;
    }

    // Records an animated area of a menu screen so only it gets redrawn
    private void markAnimated(Rectangle r) {
        menuAnim = (menuAnim == null) ? r : menuAnim.union(r);
    }

    // Marks a line of centered text (like a pulsing prompt) as animated
    private void markAnimatedText(String text, int centerX, int y, FontMetrics fm) {
        int sw = fm.stringWidth(text);
        markAnimated(new Rectangle(centerX - sw / 2 - 3, y - fm.getAscent() - 3,
                                   sw + 6, fm.getAscent() + fm.getDescent() + 6));
    }

    /**
     * Draws the title screen with the game name, goal, controls, and start prompt.
     */
    private void drawTitleScreen(Graphics2D g, int width, int height) {
        // Shared themed background
        drawBackground(g, width, height);

        int centerX = width / 2;
        int y = height / 2 - 140;

        // --- Title with drop shadow ---
        g.setFont(new Font("Arial", Font.BOLD, 56));
        FontMetrics fm = g.getFontMetrics();

        // Shadow
        g.setColor(new Color(0, 0, 0, 120));
        drawCentered(g, "SURVIVOR RPG", centerX + 3, y + 3, fm);

        // Main title (white)
        g.setColor(Color.WHITE);
        drawCentered(g, "SURVIVOR RPG", centerX, y, fm);

        // --- Gold accent divider ---
        int dividerY = y + 22;
        drawGoldDivider(g, centerX, dividerY, 340);

        // --- Decorative sprite row (knight, scorpion, coin, hazard) ---
        y = dividerY + 45;
        drawSpriteIcons(g, centerX, y, 1.0);

        // --- Goal ---
        y += 40;
        g.setColor(new Color(0x66, 0xff, 0x66));
        g.setFont(new Font("Arial", Font.PLAIN, 18));
        fm = g.getFontMetrics();
        drawCentered(g, "Goal: Collect all coins, then reach the exit portal!", centerX, y, fm);

        // --- Controls ---
        g.setColor(new Color(0x66, 0xcc, 0xff));
        g.setFont(new Font("Arial", Font.PLAIN, 16));
        fm = g.getFontMetrics();
        y += 32;
        drawCentered(g, "Controls: Arrow Keys to Move", centerX, y, fm);

        // --- Pulsing start prompt ---
        double pulse = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 400.0);
        int alpha = (int) (120 + 135 * pulse); // oscillates 120–255
        g.setColor(new Color(0xdd, 0xdd, 0xdd, alpha));
        g.setFont(new Font("Arial", Font.BOLD, 22));
        fm = g.getFontMetrics();
        y += 60;
        drawCentered(g, "Press Enter to Start", centerX, y, fm);
        markAnimatedText("Press Enter to Start", centerX, y, fm);

        // --- Instructions prompt: "Press [I] for Instructions" with I on a key cap ---
        y += 40;
        drawKeyPrompt(g, "Press ", "I", " for Instructions", centerX, y);
    }

    /**
     * Draws a centered prompt like "Press [I] for Instructions", with the key
     * shown on a small key-cap box so it stands out from the text.
     *
     * @param y text baseline
     */
    private void drawKeyPrompt(Graphics2D g, String before, String key, String after,
                               int centerX, int y) {
        Font textFont = new Font("Arial", Font.BOLD, 18);
        // Monospaced so a capital I has crossbars and can't be mistaken for an l
        Font keyFont = new Font(Font.MONOSPACED, Font.BOLD, 20);
        FontMetrics textFm = g.getFontMetrics(textFont);
        FontMetrics keyFm = g.getFontMetrics(keyFont);

        int padX = 8;
        int gap = 4; // space between the key cap and the text on each side
        int keyW = keyFm.stringWidth(key) + padX * 2;
        int keyH = textFm.getAscent() + 10;
        int beforeW = textFm.stringWidth(before);
        int totalW = beforeW + gap + keyW + gap + textFm.stringWidth(after);
        int x = centerX - totalW / 2;

        Color textColor = new Color(0xcc, 0xcc, 0xee);
        g.setFont(textFont);
        g.setColor(textColor);
        g.drawString(before, x, y);

        // Key cap
        int keyX = x + beforeW + gap;
        int keyY = y - textFm.getAscent() - 4;
        g.setColor(new Color(0x2a, 0x2a, 0x4a));
        g.fillRoundRect(keyX, keyY, keyW, keyH, 8, 8);
        g.setColor(new Color(0xFF, 0xD5, 0x4A)); // gold outline and letter, like the level name
        g.drawRoundRect(keyX, keyY, keyW - 1, keyH - 1, 8, 8);
        g.setFont(keyFont);
        int keyTextY = keyY + (keyH + keyFm.getAscent() - keyFm.getDescent()) / 2;
        g.drawString(key, keyX + padX, keyTextY);

        g.setFont(textFont);
        g.setColor(textColor);
        g.drawString(after, keyX + keyW + gap, y);
    }

    /**
     * Draws a simple instructions page: the goal, the controls, and what to avoid.
     */
    private void drawInstructionsScreen(Graphics2D g, int width, int height) {
        drawBackground(g, width, height);

        int centerX = width / 2;
        int y = 110;

        // Heading
        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 40));
        drawCentered(g, "HOW TO PLAY", centerX, y, g.getFontMetrics());
        drawGoldDivider(g, centerX, y + 18, 300);

        String[] lines = {
            "Use the Arrow Keys to move.",
            "Collect every coin in the level.",
            "Then walk into the green exit portal.",
            "Avoid the scorpions. Each hit costs 10 HP.",
            "Avoid the spiked mines. They explode into 8 flying spikes.",
            "If your health reaches 0, you lose.",
            "Clear all 3 levels to win!",
            "Press N to skip a level.",
        };

        // Left-aligned list, with the block centered on the screen
        g.setFont(new Font("Arial", Font.PLAIN, 18));
        FontMetrics fm = g.getFontMetrics();
        int blockW = 0;
        for (String line : lines) {
            blockW = Math.max(blockW, fm.stringWidth(line));
        }
        int x = centerX - blockW / 2;
        y += 70;
        g.setColor(new Color(0xdd, 0xdd, 0xdd));
        for (String line : lines) {
            g.drawString("-  " + line, x - fm.stringWidth("-  "), y);
            y += 34;
        }

        // Back prompt
        g.setColor(new Color(0xaa, 0xaa, 0xcc));
        g.setFont(new Font("Arial", Font.BOLD, 18));
        drawCentered(g, "Press Esc to go back", centerX, height - 70, g.getFontMetrics());
    }

    /**
     * Helper to draw a centered string at a given baseline y.
     */
    private void drawCentered(Graphics2D g, String text, int centerX, int y, FontMetrics fm) {
        int textWidth = fm.stringWidth(text);
        g.drawString(text, centerX - textWidth / 2, y);
    }

    /**
     * Draws the map background (gradient + tile grid, no border frame).
     * Called in the translated coordinate space during PLAYING.
     */
    private void drawMapBackground(Graphics2D g, int width, int height) {
        g.setPaint(new GradientPaint(
            0, 0, new Color(0x0a, 0x0a, 0x14),
            0, height, new Color(0x1a, 0x1a, 0x35)
        ));
        g.fillRect(0, 0, width, height);

        // Subtle tile grid (40px)
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.04f));
        g.setColor(Color.WHITE);
        for (int gx = 0; gx < width; gx += 40) {
            g.drawLine(gx, 0, gx, height);
        }
        for (int gy = 0; gy < height; gy += 40) {
            g.drawLine(0, gy, width, gy);
        }
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));
    }

    /**
     * Draws the themed dungeon background: a vertical night→navy gradient,
     * a faint grid matching the tile size, and a double indigo border frame.
     * Shared by every screen for visual consistency.
     */
    private void drawBackground(Graphics2D g, int width, int height) {
        // Drawn once into an image, then just copied (it never changes)
        if (menuBackground == null || menuBackground.getWidth() != width
                || menuBackground.getHeight() != height) {
            menuBackground = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
            Graphics2D bg = menuBackground.createGraphics();
            renderBackground(bg, width, height);
            bg.dispose();
        }
        g.drawImage(menuBackground, 0, 0, null);
    }

    // Draws the background itself (used once, to fill menuBackground)
    private void renderBackground(Graphics2D g, int width, int height) {
        // Vertical gradient: deep night → dark navy
        g.setPaint(new GradientPaint(
            0, 0, new Color(0x0a, 0x0a, 0x14),
            0, height, new Color(0x1a, 0x1a, 0x35)
        ));
        g.fillRect(0, 0, width, height);

        // Subtle grid pattern (matches 40px tile size)
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.04f));
        g.setColor(Color.WHITE);
        for (int gx = 0; gx < width; gx += 40) {
            g.drawLine(gx, 0, gx, height);
        }
        for (int gy = 0; gy < height; gy += 40) {
            g.drawLine(0, gy, width, gy);
        }
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1.0f));

        // Double indigo border frame
        g.setColor(new Color(0x33, 0x33, 0x55));
        g.drawRect(20, 20, width - 41, height - 41);
        g.setColor(new Color(0x44, 0x44, 0x66));
        g.drawRect(22, 22, width - 45, height - 45);
    }

    /**
     * Draws a gold divider line that fades in from the edges and peaks in the
     * center (two half-gradients: transparent → gold → transparent).
     *
     * @param width the total width of the divider in pixels
     */
    private void drawGoldDivider(Graphics2D g, int centerX, int y, int width) {
        int halfW = width / 2;
        int leftX = centerX - halfW;
        int rightX = centerX;

        // Left half: transparent → gold
        g.setPaint(new GradientPaint(
            leftX, y, new Color(255, 215, 0, 0),
            rightX, y, new Color(255, 215, 0, 180)
        ));
        g.fillRect(leftX, y, halfW, 2);

        // Right half: gold → transparent
        g.setPaint(new GradientPaint(
            rightX, y, new Color(255, 215, 0, 180),
            rightX + halfW, y, new Color(255, 215, 0, 0)
        ));
        g.fillRect(rightX, y, halfW, 2);
    }

    /**
     * Draws a decorative row of the four gameplay motifs (knight, scorpion, coin,
     * hazard) centered horizontally. Reused on the title and end screens.
     *
     * @param scale a multiplier for icon size (1 = default)
     */
    private void drawSpriteIcons(Graphics2D g, int centerX, int y, double scale) {
        int spacing = (int) (64 * scale); // wide enough for the knight's lance to clear the scorpion
        int startX = centerX - (spacing * 3) / 2;
        int margin = (int) (60 * scale); // room for the lance, glow, and mine spikes
        markAnimated(new Rectangle(startX - margin, y - (int) (50 * scale),
                                   spacing * 3 + margin * 2, (int) (100 * scale)));

        // Player: the knight, walking in place, facing right toward the scorpion
        PlayerSprite.drawIcon(g, startX, y, (int) (34 * scale), false);

        // Enemy: the scorpion, walking in place, facing left toward the knight
        EnemySprite.drawIcon(g, startX + spacing, y, (int) (26 * scale), true);

        // Coin (same spinning, glowing coin as in-game; ~1.3s per spin like the level coins)
        double spin = 2 * Math.PI * (System.currentTimeMillis() % 1300) / 1300.0;
        CoinSprite.drawIcon(g, startX + spacing * 2, y, 20 * scale, spin, true);

        // Hazard: the spiked mine, looping through its arming animation
        HazardSprite.drawIcon(g, startX + spacing * 3, y, (int) (26 * scale));
    }

    /**
     * Draws the HUD: health bar + HP number in the top-left,
     * coin count in the top-right.
     */
    private void drawHUD(Graphics2D g, int width, int height) {
        int panelPad = 12;
        int barWidth = 180;
        int barHeight = 18;
        int panelH = barHeight + panelPad * 2;
        // Vertically center the panels within the reserved header strip
        int margin = (height - panelH) / 2;

        // Pre-measure text to size the panels
        g.setFont(HUD_HP_FONT);
        FontMetrics fm = g.getFontMetrics();
        String hpText = player.getHealth() + " / " + player.getMaxHealth();
        int hpTextW = fm.stringWidth(hpText);

        g.setFont(HUD_COIN_FONT);
        fm = g.getFontMetrics();
        String coinText = "Coins: " + coinsCollected + "/" + totalCoins;
        int iconSize = 16;
        int coinIconW = iconSize + 6; // icon + gap
        int coinTextW = fm.stringWidth(coinText);

        int healthPanelW = barWidth + 10 + hpTextW + panelPad * 2;
        int coinPanelW = coinIconW + coinTextW + panelPad * 2;

        // --- Translucent health panel (top-left) ---
        drawHUDPanel(g, margin, margin, healthPanelW, panelH);
        int barX = margin + panelPad;
        int barY = margin + panelPad;

        // --- Health bar track ---
        g.setColor(new Color(0x10, 0x10, 0x1e));
        g.fillRoundRect(barX, barY, barWidth, barHeight, 6, 6);

        // --- Health bar fill (green → yellow → red as HP drops) ---
        double hpRatio = (double) player.getHealth() / player.getMaxHealth();
        int fillW = (int) (barWidth * hpRatio);
        Color hpColor;
        if (hpRatio > 0.5) {
            hpColor = new Color(0x4C, 0xAF, 0x50);   // green
        } else if (hpRatio > 0.25) {
            hpColor = new Color(0xFF, 0xC1, 0x07);   // yellow
        } else {
            hpColor = new Color(0xE5, 0x39, 0x35);   // red
        }
        if (fillW > 0) {
            g.setColor(hpColor);
            g.fillRoundRect(barX, barY, fillW, barHeight, 6, 6);
        }

        // --- Health bar outline (indigo) ---
        g.setColor(new Color(0x55, 0x55, 0x88));
        g.drawRoundRect(barX, barY, barWidth - 1, barHeight - 1, 6, 6);

        // --- HP text (cyan) ---
        g.setFont(HUD_HP_FONT);
        fm = g.getFontMetrics();
        g.setColor(new Color(0x66, 0xCC, 0xFF));
        int hpTextX = barX + barWidth + 10;
        int hpTextY = barY + barHeight / 2 + fm.getAscent() / 2 - 2;
        g.drawString(hpText, hpTextX, hpTextY);

        // --- Translucent coin panel (top-right) ---
        int coinPanelX = width - margin - coinPanelW;
        drawHUDPanel(g, coinPanelX, margin, coinPanelW, panelH);

        // Coin icon: faces forward, and does one full spin right after a pickup
        int iconX = coinPanelX + panelPad;
        int iconCenterY = margin + panelPad + barHeight / 2;
        double spin = 2 * Math.PI * hudCoinSpin / HUD_COIN_SPIN_FRAMES;
        CoinSprite.drawIcon(g, iconX + iconSize / 2.0, iconCenterY, iconSize, spin, false);

        // Coin text (gold)
        g.setFont(HUD_COIN_FONT);
        fm = g.getFontMetrics();
        g.setColor(new Color(255, 215, 0));
        g.drawString(coinText, iconX + iconSize + 6, iconCenterY + fm.getAscent() / 2 - 2);

        // Level indicator goes in the space between the two panels
        int healthPanelRight = margin + healthPanelW;
        drawLevelIndicator(g, width, height, healthPanelRight, coinPanelX);
    }

    /**
     * Draws the current level as two stacked lines ("LEVEL X / 3" above the
     * level name), centered in the header strip. The name's font shrinks if
     * needed so the text never runs into the health or coin panels.
     *
     * @param leftLimit  x where the health panel ends
     * @param rightLimit x where the coin panel begins
     */
    private void drawLevelIndicator(Graphics2D g, int width, int height,
                                    int leftLimit, int rightLimit) {
        int centerX = width / 2;
        int gap = 12; // breathing room next to each panel
        // Widest text that stays centered without crossing either panel
        int maxW = 2 * Math.min(centerX - leftLimit, rightLimit - centerX) - gap * 2;

        String levelText = "LEVEL " + (currentLevel + 1) + " / " + Levels.COUNT;
        String name = levelConfig.getLevelName();

        Font levelFont = HUD_LEVEL_FONT;
        FontMetrics levelFm = g.getFontMetrics(levelFont);

        // Start at 18pt and shrink until the name fits
        int nameSize = 18;
        Font nameFont = HUD_NAME_FONTS[nameSize];
        while (g.getFontMetrics(nameFont).stringWidth(name) > maxW && nameSize > 10) {
            nameSize--;
            nameFont = HUD_NAME_FONTS[nameSize];
        }
        FontMetrics nameFm = g.getFontMetrics(nameFont);

        // Vertically center the two-line block in the header
        int lineGap = 4;
        int blockH = levelFm.getAscent() + lineGap + nameFm.getAscent();
        int levelY = (height - blockH) / 2 + levelFm.getAscent();
        int nameY = levelY + lineGap + nameFm.getAscent();

        // "LEVEL X / 3" (muted indigo)
        g.setFont(levelFont);
        g.setColor(new Color(0x99, 0x99, 0xCC));
        drawCentered(g, levelText, centerX, levelY, levelFm);

        // Level name (gold) with drop shadow
        g.setFont(nameFont);
        g.setColor(new Color(0, 0, 0, 120));
        drawCentered(g, name, centerX + 2, nameY + 2, nameFm);
        g.setColor(new Color(0xFF, 0xD5, 0x4A));
        drawCentered(g, name, centerX, nameY, nameFm);
    }

    /**
     * Draws a semi-transparent dark rounded panel with an indigo outline,
     * used as the backing for HUD elements.
     */
    private void drawHUDPanel(Graphics2D g, int x, int y, int w, int h) {
        g.setColor(new Color(0x12, 0x12, 0x2a, 200));
        g.fillRoundRect(x, y, w, h, 10, 10);
        g.setColor(new Color(0x55, 0x55, 0x88));
        g.drawRoundRect(x, y, w - 1, h - 1, 10, 10);
    }

    /**
     * Draws the themed "You Lose" end screen.
     */
    private void drawGameOverScreen(Graphics2D g, int width, int height) {
        // Themed background + dim the frozen world behind it
        drawBackground(g, width, height);
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(0, 0, width, height);

        int centerX = width / 2;
        int y = height / 2 - 120;

        // "YOU LOSE" (red) with drop shadow
        g.setFont(new Font("Arial", Font.BOLD, 52));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(new Color(0, 0, 0, 140));
        drawCentered(g, "YOU LOSE", centerX + 3, y + 3, fm);
        g.setColor(new Color(0xE5, 0x39, 0x35));
        drawCentered(g, "YOU LOSE", centerX, y, fm);

        // Gold divider
        int dividerY = y + 22;
        drawGoldDivider(g, centerX, dividerY, 340);

        // Decorative sprite row
        drawSpriteIcons(g, centerX, dividerY + 40, 0.8);

        // Coin summary (gold)
        g.setColor(new Color(255, 215, 0));
        g.setFont(new Font("Arial", Font.BOLD, 24));
        fm = g.getFontMetrics();
        y = dividerY + 83; // leaves room below the knight icon
        drawCentered(g, "Coins collected: " + coinsCollected + "/" + totalCoins, centerX, y, fm);

        // Pulsing restart prompt
        double pulse = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 400.0);
        int alpha = (int) (120 + 135 * pulse);
        g.setColor(new Color(0xdd, 0xdd, 0xdd, alpha));
        g.setFont(new Font("Arial", Font.BOLD, 20));
        fm = g.getFontMetrics();
        y += 55;
        drawCentered(g, "Press Enter to return to title", centerX, y, fm);
        markAnimatedText("Press Enter to return to title", centerX, y, fm);
    }

    /**
     * Draws the themed "You Won" end screen.
     */
    private void drawWinScreen(Graphics2D g, int width, int height) {
        // Themed background + dim the frozen world behind it
        drawBackground(g, width, height);
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(0, 0, width, height);

        int centerX = width / 2;
        int y = height / 2 - 120;

        // "YOU WON" (green) with drop shadow
        g.setFont(new Font("Arial", Font.BOLD, 52));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(new Color(0, 0, 0, 140));
        drawCentered(g, "YOU WON", centerX + 3, y + 3, fm);
        g.setColor(new Color(0x4C, 0xAF, 0x50));
        drawCentered(g, "YOU WON", centerX, y, fm);

        // Gold divider
        int dividerY = y + 22;
        drawGoldDivider(g, centerX, dividerY, 340);

        // Decorative sprite row
        drawSpriteIcons(g, centerX, dividerY + 40, 0.8);

        // Completion summary (gold) — shown after all three levels are cleared
        g.setColor(new Color(255, 215, 0));
        g.setFont(new Font("Arial", Font.BOLD, 24));
        fm = g.getFontMetrics();
        y = dividerY + 83; // leaves room below the knight icon
        drawCentered(g, "All " + Levels.COUNT + " levels cleared!", centerX, y, fm);

        // Pulsing restart prompt
        double pulse = 0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 400.0);
        int alpha = (int) (120 + 135 * pulse);
        g.setColor(new Color(0xdd, 0xdd, 0xdd, alpha));
        g.setFont(new Font("Arial", Font.BOLD, 20));
        fm = g.getFontMetrics();
        y += 55;
        drawCentered(g, "Press Enter to return to title", centerX, y, fm);
        markAnimatedText("Press Enter to return to title", centerX, y, fm);
    }

}

