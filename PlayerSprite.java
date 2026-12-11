import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.Set;

/**
 * PlayerSprite class
 * A square sprite that moves with the arrow keys and stays within the frame.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 11, 2026
 */

public class PlayerSprite implements Sprite {
    private double x;
    private double y;
    private final int size;
    private final int speed;
    private final Color color;

    public PlayerSprite(double x, double y, int size, int speed, Color color) {
        this.x = x;
        this.y = y;
        this.size = size;
        this.speed = speed;
        this.color = color;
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

    // Moves the square based on the currently held arrow keys, clamped to the frame
    @Override
    public void update(int frameW, int frameH, Set<Integer> keysDown) {
        if (keysDown.contains(KeyEvent.VK_LEFT)) {
            x -= speed;
        }
        if (keysDown.contains(KeyEvent.VK_RIGHT)) {
            x += speed;
        }
        if (keysDown.contains(KeyEvent.VK_UP)) {
            y -= speed;
        }
        if (keysDown.contains(KeyEvent.VK_DOWN)) {
            y += speed;
        }
        // Keep the square inside the frame
        x = Math.max(0, Math.min(frameW - size, x));
        y = Math.max(0, Math.min(frameH - size, y));
    }
}
