import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Set;

/**
 * EnemySprite class
 * A red square that greedily chases the player, one step at a time.
 * Each frame it picks the axis (X or Y) with the larger gap to the player,
 * tries to move; if blocked by a wall, it falls back to the other axis.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 11, 2026
 */

public class EnemySprite implements Sprite {
    private static final int MAX_LIFETIME = 600; // ~10 seconds at 60fps

    private double x;
    private double y;
    private int framesAlive;
    private final int size;
    private final int speed;
    private final Color color;
    private final Color outlineColor;
    private final TileGrid tileGrid;
    private final Sprite target;
    private int stunFrames; // frames left frozen after hitting the player

    public EnemySprite(double x, double y, int size, int speed, TileGrid tileGrid, Sprite target) {
        this.x = x;
        this.y = y;
        this.framesAlive = 0;
        this.size = size;
        this.speed = speed;
        this.color = Color.RED;
        this.outlineColor = new Color(0x8B0000);
        this.tileGrid = tileGrid;
        this.target = target;
    }

    /**
     * Returns true if this enemy has exceeded its maximum lifetime.
     */
    public boolean isExpired() {
        return framesAlive >= MAX_LIFETIME;
    }

    /**
     * Freezes this enemy in place for the given number of frames.
     * Called after it hits the player so the player has time to escape.
     *
     * @param frames how long to stay frozen
     */
    public void stun(int frames) {
        stunFrames = frames;
    }

    /**
     * Returns true while this enemy is frozen (it cannot move or deal damage).
     */
    public boolean isStunned() {
        return stunFrames > 0;
    }

    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        // Stunned enemies are drawn faded so the player can tell they're harmless
        g.setColor(isStunned() ? new Color(255, 0, 0, 90) : color);
        g.fillRect((int) this.x, (int) this.y, size, size);
        g.setColor(isStunned() ? new Color(0x8B, 0, 0, 90) : outlineColor);
        g.drawRect((int) this.x, (int) this.y, size - 1, size - 1);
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
     * Greedy chase: move toward the target along the axis with the larger gap.
     * Falls back to the other axis if the primary is blocked by a wall.
     */
    @Override
    public void update(int frameW, int frameH, Set<Integer> keysDown) {
        framesAlive++;

        // Frozen after hitting the player: don't move
        if (stunFrames > 0) {
            stunFrames--;
            return;
        }

        double targetX = target.getX();
        double targetY = target.getY();

        double gapX = targetX - x;
        double gapY = targetY - y;

        // Step at most 'speed', but never overshoot the target (prevents jitter)
        double stepX = Math.signum(gapX) * Math.min(speed, Math.abs(gapX));
        double stepY = Math.signum(gapY) * Math.min(speed, Math.abs(gapY));

        boolean xFirst = Math.abs(gapX) >= Math.abs(gapY);
        boolean moved = false;

        if (xFirst) {
            // Try X first
            if (stepX != 0) {
                double newX = x + stepX;
                newX = Math.max(0, Math.min(frameW - size, newX));
                if (!tileGrid.collides(newX, y, size, size)) {
                    x = newX;
                    moved = true;
                }
            }
            // Fall back to Y if X didn't work
            if (!moved && stepY != 0) {
                double newY = y + stepY;
                newY = Math.max(0, Math.min(frameH - size, newY));
                if (!tileGrid.collides(x, newY, size, size)) {
                    y = newY;
                }
            }
        } else {
            // Try Y first
            if (stepY != 0) {
                double newY = y + stepY;
                newY = Math.max(0, Math.min(frameH - size, newY));
                if (!tileGrid.collides(x, newY, size, size)) {
                    y = newY;
                    moved = true;
                }
            }
            // Fall back to X if Y didn't work
            if (!moved && stepX != 0) {
                double newX = x + stepX;
                newX = Math.max(0, Math.min(frameW - size, newX));
                if (!tileGrid.collides(newX, y, size, size)) {
                    x = newX;
                }
            }
        }
    }
}
