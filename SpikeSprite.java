import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Set;

/**
 * SpikeSprite class
 * A small projectile that travels in a straight line at constant velocity.
 * Dies when it hits a wall or exceeds its maximum lifetime.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 12, 2026
 */

public class SpikeSprite implements Sprite {
    private static final Color OUTER = new Color(255, 60, 0);
    private static final Color INNER = new Color(255, 200, 100);
    private static final int MAX_LIFETIME = 120; // ~2 seconds at 60fps (spikes are slower, so they live a bit longer)

    private double x;
    private double y;
    private final double vx;
    private final double vy;
    private final int size;
    private final TileGrid tileGrid;
    private int framesAlive;
    private boolean dead;
    private boolean hit; // true once this spike has struck the player (consumes it)

    public SpikeSprite(double x, double y, double vx, double vy, int size, TileGrid tileGrid) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.size = size;
        this.tileGrid = tileGrid;
        this.framesAlive = 0;
        this.dead = false;
    }

    /**
     * Returns true if this spike has hit a wall or timed out.
     */
    public boolean isDead() {
        return dead;
    }

    /**
     * Returns true if this spike has already struck the player.
     * A hit spike is consumed so it deals damage exactly once.
     */
    public boolean isHit() {
        return hit;
    }

    /**
     * Marks this spike as having struck the player.
     */
    public void markHit() {
        this.hit = true;
        this.dead = true;
    }

    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        if (dead) return;

        // Draw as a small diamond (rotated square) centered at position
        int cx = (int) (this.x + size / 2.0);
        int cy = (int) (this.y + size / 2.0);
        int half = size / 2;
        int inner = half - 2;

        // Outer diamond (red-orange)
        int[] ox = {cx, cx + half, cx, cx - half};
        int[] oy = {cy - half, cy, cy + half, cy};
        g.setColor(OUTER);
        g.fillPolygon(ox, oy, 4);

        // Inner diamond (bright highlight)
        int[] ix = {cx, cx + inner, cx, cx - inner};
        int[] iy = {cy - inner, cy, cy + inner, cy};
        g.setColor(INNER);
        g.fillPolygon(ix, iy, 4);
    }

    @Override
    public java.awt.Rectangle getDrawBounds() {
        return new java.awt.Rectangle((int) Math.floor(x) - 1, (int) Math.floor(y) - 1, size + 3, size + 3);
    }

    @Override
    public double getX() {
        return x;
    }

    @Override
    public double getY() {
        return y;
    }

    @Override
    public void update(int frameW, int frameH, Set<Integer> keysDown) {
        if (dead) return;

        framesAlive++;
        x += vx;
        y += vy;

        // Check wall collision
        if (tileGrid.collides(x, y, size, size)) {
            dead = true;
            return;
        }

        // Check timeout
        if (framesAlive >= MAX_LIFETIME) {
            dead = true;
        }
    }
}
