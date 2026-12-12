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
     */
    @Override
    public void update(int frameW, int frameH, Set<Integer> keysDown) {
        // --- Horizontal movement ---
        double newX = x;
        if (keysDown.contains(KeyEvent.VK_LEFT)) {
            newX -= speed;
        }
        if (keysDown.contains(KeyEvent.VK_RIGHT)) {
            newX += speed;
        }
        // Clamp to frame and check wall collision on X axis
        newX = Math.max(0, Math.min(frameW - size, newX));
        if (!tileGrid.collides(newX, y, size, size)) {
            x = newX;
        }

        // --- Vertical movement ---
        double newY = y;
        if (keysDown.contains(KeyEvent.VK_UP)) {
            newY -= speed;
        }
        if (keysDown.contains(KeyEvent.VK_DOWN)) {
            newY += speed;
        }
        // Clamp to frame and check wall collision on Y axis
        newY = Math.max(0, Math.min(frameH - size, newY));
        if (!tileGrid.collides(x, newY, size, size)) {
            y = newY;
        }
    }
}
