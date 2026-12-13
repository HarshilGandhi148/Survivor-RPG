import java.awt.*;
import java.util.Set;

/**
 * Interface Sprite
 * Default methods to implement 2d sprite objects
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 11, 2026
 */

public interface Sprite {

    // Draw method -> allows inheritors to call draw
    void draw(Graphics2D g, double x, double y, int frameW, int frameH);

    // Allows inheritors to have getX and Y methods
    double getX();

    double getY();

    /**
     * Update method called each frame before drawing.
     * Sprites can override this to change their state (position, animation, etc).
     *
     * @param frameW   current frame width in pixels
     * @param frameH   current frame height in pixels
     * @param keysDown set of currently pressed key codes
     */
    default void update(int frameW, int frameH, Set<Integer> keysDown) {
        // default no-op
    }

    // The screen area this sprite draws on, so GamePanel only redraws the
    // parts of the screen that change. null means "unknown": redraw everything.
    default Rectangle getDrawBounds() {
        return null;
    }
}
