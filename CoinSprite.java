import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Set;

/**
 * CoinSprite class
 * A static gold circle that the player can collect by overlapping it.
 * All coins exist from the start of the game; none are spawned later.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 12, 2026
 */

public class CoinSprite implements Sprite {
    private final double x;
    private final double y;
    private final int size;
    private final Color color;
    private final Color shineColor;
    private boolean collected;

    /**
     * Creates a coin at the given pixel position (top-left of its bounding box).
     *
     * @param x    pixel x of top-left
     * @param y    pixel y of top-left
     * @param size pixel diameter of the coin circle
     */
    public CoinSprite(double x, double y, int size) {
        this.x = x;
        this.y = y;
        this.size = size;
        this.color = new Color(255, 215, 0); // gold
        this.shineColor = new Color(0xFFE680);
        this.collected = false;
    }

    /**
     * Returns true if this coin has been collected.
     */
    public boolean isCollected() {
        return collected;
    }

    /**
     * Marks this coin as collected.
     */
    public void collect() {
        this.collected = true;
    }

    /**
     * Returns the pixel size (diameter) of the coin.
     */
    public int getSize() {
        return size;
    }

    /**
     * Marks this coin as not collected (used on game reset).
     */
    public void uncollect() {
        this.collected = false;
    }

    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        if (collected) return;

        int ix = (int) this.x;
        int iy = (int) this.y;

        // Gold fill
        g.setColor(color);
        g.fillOval(ix, iy, size, size);

        // Darker gold outline
        g.setColor(new Color(0xB8860B));
        g.drawOval(ix, iy, size - 1, size - 1);

        // Shine highlight (small arc in the top-left)
        int shineR = size / 2;
        g.setColor(shineColor);
        g.drawArc(ix + 2, iy + 2, shineR, shineR, 200, 90);
    }

    @Override
    public double getX() {
        return x;
    }

    @Override
    public double getY() {
        return y;
    }

    // No movement — coins are static
    @Override
    public void update(int frameW, int frameH, Set<Integer> keysDown) {
        // no-op
    }
}
