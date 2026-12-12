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
    private enum GameState { TITLE, PLAYING }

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
    // Frame counter for periodic enemy spawning
    private int spawnCounter;
    // Random number generator for spawn positions
    private final Random random = new Random();

    private static final int SPAWN_INTERVAL = 300; // frames between enemy spawns (~5s at 60fps)
    private static final int ENEMY_SIZE = 20;
    private static final int ENEMY_SPEED = 4;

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
                    state = GameState.PLAYING;
                    keysDown.clear();
                }
            } else {
                // PLAYING state: update all sprites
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
                // Periodically spawn a new enemy
                spawnCounter++;
                if (spawnCounter >= SPAWN_INTERVAL && tileGrid != null && playerTarget != null) {
                    spawnCounter = 0;
                    spawnEnemy();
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

    // Method that draws based on current game state
    protected void paintComponent(Graphics g) {
        // This super call is required!
        super.paintComponent(g);
        Graphics2D g2d = (Graphics2D) g;

        if (state == GameState.TITLE) {
            drawTitleScreen(g2d, getWidth(), getHeight());
        } else {
            // PLAYING state: loop through sprites and call draw on each
            for (Sprite s : sprites) {
                s.draw(g2d, s.getX(), s.getY(), getWidth(), getHeight());
            }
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

}

