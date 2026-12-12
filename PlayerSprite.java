import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.Set;

/**
 * PlayerSprite class
 * A square sprite that moves with the arrow keys, collides with walls
 * from a TileGrid, and stays within the frame.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 11, 2026
 */

public class PlayerSprite implements Sprite {
    private static final int MAX_HEALTH = 100;

    private double x;
    private double y;
    private final int size;
    private final int speed;
    private final Color color;
    private final TileGrid tileGrid;
    private int health;

    public PlayerSprite(double x, double y, int size, int speed, Color color, TileGrid tileGrid) {
        this.x = x;
        this.y = y;
        this.size = size;
        this.speed = speed;
        this.color = color;
        this.tileGrid = tileGrid;
        this.health = MAX_HEALTH;
    }

    /**
     * Applies damage to the player, clamping health at 0.
     *
     * @param amount the amount of health to subtract
     */
    public void damage(int amount) {
        health = Math.max(0, health - amount);
    }

    /**
     * Returns true if the player has no health remaining.
     */
    public boolean isDead() {
        return health <= 0;
    }

    /**
     * Returns the player's current health.
     */
    public int getHealth() {
        return health;
    }

    /**
     * Returns the player's maximum health.
     */
    public int getMaxHealth() {
        return MAX_HEALTH;
    }

    /**
     * Returns the pixel size of the player square.
     */
    public int getSize() {
        return size;
    }

    /**
     * Resets health back to maximum (used on game restart).
     */
    public void resetHealth() {
        health = MAX_HEALTH;
    }

    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        g.setColor(color);
        g.fillRect((int) x, (int) y, size, size);
    }

    @Override
    public double getX() {
        return x;
    }

    @Override
    public double getY() {
        return y;
    }

    /**
     * Moves the square based on held arrow keys.
     * Uses axis-separated collision: try moving X, revert if blocked;
     * try moving Y, revert if blocked. This gives natural wall-sliding.
     *
     * Corner assist: the player is exactly one tile wide, so entering a
     * one-tile corridor would otherwise need pixel-perfect alignment. When a
     * move is blocked but an opening exists at the nearest tile-aligned
     * position, the player is nudged sideways toward that opening.
     */
    @Override
    public void update(int frameW, int frameH, Set<Integer> keysDown) {
        int dx = 0;
        int dy = 0;
        if (keysDown.contains(KeyEvent.VK_LEFT)) {
            dx -= speed;
        }
        if (keysDown.contains(KeyEvent.VK_RIGHT)) {
            dx += speed;
        }
        if (keysDown.contains(KeyEvent.VK_UP)) {
            dy -= speed;
        }
        if (keysDown.contains(KeyEvent.VK_DOWN)) {
            dy += speed;
        }

        // --- Horizontal movement ---
        if (dx != 0) {
            double newX = clamp(x + dx, frameW - size);
            if (!tileGrid.collides(newX, y, size, size)) {
                x = newX;
            } else if (dy == 0) {
                // Blocked: slide vertically toward the nearest aligned row if it has an opening
                double alignedY = nearestAligned(y);
                if (alignedY != y && !tileGrid.collides(newX, alignedY, size, size)) {
                    double nudgedY = stepToward(y, alignedY);
                    if (!tileGrid.collides(x, nudgedY, size, size)) {
                        y = nudgedY;
                    }
                }
            }
        }

        // --- Vertical movement ---
        if (dy != 0) {
            double newY = clamp(y + dy, frameH - size);
            if (!tileGrid.collides(x, newY, size, size)) {
                y = newY;
            } else if (dx == 0) {
                // Blocked: slide horizontally toward the nearest aligned column if it has an opening
                double alignedX = nearestAligned(x);
                if (alignedX != x && !tileGrid.collides(alignedX, newY, size, size)) {
                    double nudgedX = stepToward(x, alignedX);
                    if (!tileGrid.collides(nudgedX, y, size, size)) {
                        x = nudgedX;
                    }
                }
            }
        }
    }

    // Clamps a coordinate to [0, max]
    private static double clamp(double v, double max) {
        return Math.max(0, Math.min(max, v));
    }

    // Returns the tile-aligned coordinate closest to v
    private double nearestAligned(double v) {
        int tile = tileGrid.getTileSize();
        return Math.round(v / tile) * (double) tile;
    }

    // Moves from 'from' toward 'to' by at most one speed step
    private double stepToward(double from, double to) {
        double diff = to - from;
        return from + Math.signum(diff) * Math.min(speed, Math.abs(diff));
    }
}
