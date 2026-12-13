import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Set;

/**
 * ExitSprite class
 * A portal drawn at the map edge. While LOCKED (coins remain), it renders
 * as a dim gray ring. Once all coins are collected, GamePanel calls
 * activate() and the portal pulses with a green glow.
 * The player completes the level by overlapping the active exit.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 12, 2026
 */

public class ExitSprite implements Sprite {

    private enum State { LOCKED, ACTIVE }

    private final double x;
    private final double y;
    private final int size;
    private State state;
    private int frame; // animation counter for pulsing

    /**
     * Creates an exit portal at the given pixel position (top-left corner).
     *
     * @param x    pixel x of top-left
     * @param y    pixel y of top-left
     * @param size pixel size of the portal
     */
    public ExitSprite(double x, double y, int size) {
        this.x = x;
        this.y = y;
        this.size = size;
        this.state = State.LOCKED;
        this.frame = 0;
    }

    /**
     * Returns true if the portal is active (all coins collected).
     */
    public boolean isActive() {
        return state == State.ACTIVE;
    }

    /**
     * Activates the portal so the player can pass through it.
     */
    public void activate() {
        this.state = State.ACTIVE;
    }

    /**
     * Re-locks the portal (used when loading a new level).
     */
    public void lock() {
        this.state = State.LOCKED;
        this.frame = 0;
    }

    /**
     * Returns the pixel size of the portal's bounding box.
     */
    public int getSize() {
        return size;
    }

    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        int ix = (int) this.x;
        int iy = (int) this.y;
        int s = size;

        if (state == State.LOCKED) {
            // Dim gray ring with a lock bar
            g.setColor(new Color(0x55, 0x55, 0x66, 160));
            g.drawRoundRect(ix, iy, s - 1, s - 1, 12, 12);
            g.setColor(new Color(0x44, 0x44, 0x55, 120));
            int inset = s / 4;
            g.fillRect(ix + inset, iy + inset, s - inset * 2, s - inset * 2);
            // Vertical bar suggesting "locked"
            g.setColor(new Color(0x77, 0x77, 0x88, 180));
            int barW = Math.max(2, s / 8);
            g.fillRect(ix + s / 2 - barW / 2, iy + inset, barW, s - inset * 2);
        } else {
            // Pulsing green portal
            double pulse = 0.5 + 0.5 * Math.sin(frame / 6.0);

            // Outer glow ring
            int glow = (int) (4 + pulse * 4);
            g.setColor(new Color(0x4C, 0xAF, 0x50, (int) (80 + 100 * pulse)));
            g.drawRoundRect(ix - glow, iy - glow, s + glow * 2 - 1, s + glow * 2 - 1, 16, 16);

            // Bright green body
            g.setColor(new Color(0x2E, 0x7D, 0x32));
            g.fillRoundRect(ix, iy, s - 1, s - 1, 12, 12);

            // Inner bright core
            int inset = s / 3;
            int coreSize = (int) (s - inset * 2);
            g.setColor(new Color(0x66, 0xFF, 0x66));
            g.fillRoundRect(ix + inset, iy + inset, coreSize, coreSize, 8, 8);

            // White highlight
            int hlInset = s / 2 - s / 6;
            g.setColor(new Color(0xCC, 0xFF, 0xCC, 200));
            g.fillRoundRect(ix + hlInset, iy + hlInset, s / 6, s / 6, 4, 4);
        }
    }

    @Override
    public java.awt.Rectangle getDrawBounds() {
        // The active portal's pulsing ring reaches 8px outside the tile
        return new java.awt.Rectangle((int) x - 10, (int) y - 10, size + 20, size + 20);
    }

    @Override
    public double getX() {
        return x;
    }

    @Override
    public double getY() {
        return y;
    }

    // No movement — the exit is static; just advance the pulse animation
    // here (not in draw) so its speed doesn't depend on how often Swing repaints
    @Override
    public void update(int frameW, int frameH, Set<Integer> keysDown) {
        if (state == State.ACTIVE) {
            frame++;
        }
    }
}
