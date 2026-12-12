import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Set;

/**
 * HazardSprite class
 * A stationary hazard that blinks on and off a few times, then explodes.
 * When exploded, GamePanel checks isExploded() and spawns 8 SpikeSprites.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 12, 2026
 */

public class HazardSprite implements Sprite {
    private enum State { BLINKING, EXPLODED }

    private static final int BLINK_FRAMES = 40;   // total blink duration (~0.67s at 60fps)
    private static final int BLINK_TOGGLE = 5;    // toggle visibility every 5 frames

    private final double x;
    private final double y;
    private final int size;
    private int framesAlive;
    private State state;

    public HazardSprite(double x, double y, int size) {
        this.x = x;
        this.y = y;
        this.size = size;
        this.framesAlive = 0;
        this.state = State.BLINKING;
    }

    /**
     * Returns true once the hazard has finished blinking and is ready to explode.
     */
    public boolean isExploded() {
        return state == State.EXPLODED;
    }

    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        if (state == State.EXPLODED) return; // spikes will be drawn instead

        // Blinking: visible every other toggle period
        int cycle = (framesAlive / BLINK_TOGGLE) % 2;
        int ix = (int) this.x;
        int iy = (int) this.y;
        if (cycle == 1) {
            // "Off" phase: draw a faint outline only
            g.setColor(new Color(255, 165, 0, 60));
            g.drawOval(ix, iy, size, size);
            return;
        }

        // "On" phase: pulsing filled circle that grows as explosion approaches
        double progress = (double) framesAlive / BLINK_FRAMES; // 0.0 → 1.0
        int pulse = (int) (size * (0.6 + 0.4 * progress));
        int px = ix + (size - pulse) / 2;
        int py = iy + (size - pulse) / 2;

        // Outer glow
        g.setColor(new Color(255, 100, 0, 100));
        g.fillOval(px - 2, py - 2, pulse + 4, pulse + 4);

        // Main body
        g.setColor(Color.ORANGE);
        g.fillOval(px, py, pulse, pulse);

        // Inner hot core (gets brighter as explosion approaches)
        int coreSize = (int) (pulse * (0.3 + 0.4 * progress));
        int cx = px + (pulse - coreSize) / 2;
        int cy = py + (pulse - coreSize) / 2;
        g.setColor(Color.YELLOW);
        g.fillOval(cx, cy, coreSize, coreSize);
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
        framesAlive++;
        if (state == State.BLINKING && framesAlive >= BLINK_FRAMES) {
            state = State.EXPLODED;
        }
    }
}
