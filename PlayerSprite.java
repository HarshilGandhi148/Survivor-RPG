import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.Set;

/**
 * PlayerSprite class
 * A knight sprite that moves with the arrow keys, collides with walls
 * from a TileGrid, and stays within the frame. The knight is animated
 * from a set of walk frames loaded from the playerFrames/ directory.
 *
 * The hitbox is a rectangle shaped like the knight's body (not the whole
 * image, which includes a long lance), so walls and coins are touched
 * exactly where the knight visibly touches them.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 12, 2026
 */

public class PlayerSprite implements Sprite {
    private static final int MAX_HEALTH = 100;
    private static final String FRAME_DIR = "playerFrames";
    private static final int FRAME_COUNT = 7;
    private static final int ANIM_TICKS_PER_FRAME = 7; // how many game frames per walk step
    private static final int BODY_HEIGHT = 34;         // knight body (and hitbox) height in pixels

    private double x;      // hitbox top-left
    private double y;
    private final int width;  // hitbox size
    private final int height;
    private final int speed;
    private final Color color;
    private final TileGrid tileGrid;
    private int health;

    // Animation state
    private final SpriteFrames frames; // null if the images couldn't be loaded
    private int animFrame;
    private int animCounter;
    private boolean facingLeft;

    // Walk frames are loaded from disk once and shared by every knight
    private static SpriteFrames sharedFrames;
    private static boolean framesLoaded;

    /**
     * Returns the knight walk frames, loading them the first time.
     *
     * @return the frames, or null if the images couldn't be loaded
     */
    public static SpriteFrames walkFrames() {
        if (!framesLoaded) {
            sharedFrames = SpriteFrames.load(FRAME_DIR, "knight_walk_%d.png", FRAME_COUNT);
            framesLoaded = true;
        }
        return sharedFrames;
    }

    /**
     * Creates the player centered inside the box at (x, y) of the given size
     * (normally one map tile).
     *
     * @param x     pixel x of the box's top-left
     * @param y     pixel y of the box's top-left
     * @param size  box size in pixels; the hitbox fits inside it
     */
    public PlayerSprite(double x, double y, int size, int speed, Color color, TileGrid tileGrid) {
        this.speed = speed;
        this.color = color;
        this.tileGrid = tileGrid;
        this.health = MAX_HEALTH;

        this.frames = walkFrames();
        if (frames != null) {
            this.height = Math.min(size, BODY_HEIGHT);
            this.width = Math.min(size, frames.widthForHeight(height));
        } else {
            // Fallback: a solid square slightly smaller than the box
            this.width = size - 6;
            this.height = size - 6;
        }

        // Center the hitbox in the box (whole pixels, so it can sit flush against walls)
        this.x = Math.round(x) + (size - width) / 2;
        this.y = Math.round(y) + (size - height) / 2;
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
     * Returns the hitbox width in pixels.
     */
    public int getWidth() {
        return width;
    }

    /**
     * Returns the hitbox height in pixels.
     */
    public int getHeight() {
        return height;
    }

    /**
     * Resets health back to maximum (used on game restart).
     */
    public void resetHealth() {
        health = MAX_HEALTH;
    }

    /**
     * Draws an animated knight icon (walking in place) for menus like the
     * title screen. Falls back to a white square if the images are missing.
     *
     * @param cx     center x
     * @param cy     center y
     * @param height body height in pixels (width follows the image's proportions)
     * @param flip   true to face left
     */
    public static void drawIcon(Graphics2D g, double cx, double cy, int height, boolean flip) {
        SpriteFrames f = walkFrames();
        if (f == null) {
            g.setColor(Color.WHITE);
            g.fillRect((int) (cx - height / 2.0), (int) (cy - height / 2.0), height, height);
            return;
        }
        int width = f.widthForHeight(height);
        // ~16ms per game frame, so this matches the in-game walk speed
        int frame = (int) (System.currentTimeMillis() / (ANIM_TICKS_PER_FRAME * 16L) % f.count());
        f.draw(g, frame, cx - width / 2.0, cy - height / 2.0, width, height, flip);
    }

    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        if (frames == null) {
            g.setColor(color);
            g.fillRect((int) this.x, (int) this.y, width, height);
            return;
        }
        frames.draw(g, animFrame, this.x, this.y, width, height, facingLeft);
    }

    @Override
    public java.awt.Rectangle getDrawBounds() {
        if (frames == null) {
            return new java.awt.Rectangle((int) this.x - 1, (int) this.y - 1, width + 2, height + 2);
        }
        return frames.drawnBounds(this.x, this.y, width, height, facingLeft);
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
     * Moves the knight based on held arrow keys.
     * Uses axis-separated collision: try moving X, revert if blocked;
     * try moving Y, revert if blocked. This gives natural wall-sliding.
     * If a full step would hit a wall, the knight moves right up against
     * the wall instead of stopping a few pixels short.
     *
     * Corner assist: when a move is blocked but there's an opening at the
     * nearest tile-centered position, the knight is nudged sideways toward
     * it, so lining up with a doorway doesn't need pixel-perfect input.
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

        // Track horizontal facing for the animation
        if (dx < 0) {
            facingLeft = true;
        } else if (dx > 0) {
            facingLeft = false;
        }

        boolean moving = dx != 0 || dy != 0;
        advanceAnimation(moving);

        // --- Horizontal movement ---
        if (dx != 0) {
            double newX = moveUntilBlocked(x, dx, frameW - width, true);
            if (newX != x) {
                x = newX;
            } else if (dy == 0) {
                // Blocked: slide vertically toward the nearest tile-centered row if it has an opening
                double alignedY = nearestAligned(y, height);
                if (alignedY != y && !tileGrid.collides(x + Math.signum(dx), alignedY, width, height)) {
                    double nudgedY = stepToward(y, alignedY);
                    if (!tileGrid.collides(x, nudgedY, width, height)) {
                        y = nudgedY;
                    }
                }
            }
        }

        // --- Vertical movement ---
        if (dy != 0) {
            double newY = moveUntilBlocked(y, dy, frameH - height, false);
            if (newY != y) {
                y = newY;
            } else if (dx == 0) {
                // Blocked: slide horizontally toward the nearest tile-centered column if it has an opening
                double alignedX = nearestAligned(x, width);
                if (alignedX != x && !tileGrid.collides(alignedX, y + Math.signum(dy), width, height)) {
                    double nudgedX = stepToward(x, alignedX);
                    if (!tileGrid.collides(nudgedX, y, width, height)) {
                        x = nudgedX;
                    }
                }
            }
        }
    }

    /**
     * Moves along one axis by up to 'delta' pixels, stopping flush against a
     * wall instead of refusing the whole step.
     *
     * @param pos        current coordinate on this axis
     * @param delta      requested movement (signed)
     * @param max        largest allowed coordinate (frame edge)
     * @param horizontal true for the x axis, false for y
     * @return the new coordinate (equal to pos if fully blocked)
     */
    private double moveUntilBlocked(double pos, int delta, double max, boolean horizontal) {
        int dir = delta > 0 ? 1 : -1;
        double result = pos;
        // Step one pixel at a time (at most 'speed' checks per frame)
        for (int i = 0; i < Math.abs(delta); i++) {
            double next = Math.max(0, Math.min(max, result + dir));
            boolean hit = horizontal
                    ? tileGrid.collides(next, y, width, height)
                    : tileGrid.collides(x, next, width, height);
            if (hit || next == result) {
                break;
            }
            result = next;
        }
        return result;
    }

    /**
     * Steps through the walk cycle while moving, and resets to the idle
     * pose when stationary.
     */
    private void advanceAnimation(boolean moving) {
        if (frames == null) {
            return;
        }
        if (moving) {
            animCounter++;
            if (animCounter >= ANIM_TICKS_PER_FRAME) {
                animCounter = 0;
                animFrame = (animFrame + 1) % frames.count();
            }
        } else {
            // Idle: snap to the first pose and hold it
            animCounter = 0;
            animFrame = 0;
        }
    }

    // Returns the coordinate closest to v that centers a box of 'extent' pixels in a tile
    private double nearestAligned(double v, int extent) {
        int tile = tileGrid.getTileSize();
        int inset = (tile - extent) / 2; // same centering as the constructor
        return Math.round((v - inset) / tile) * (double) tile + inset;
    }

    // Moves from 'from' toward 'to' by at most one speed step
    private double stepToward(double from, double to) {
        double diff = to - from;
        return from + Math.signum(diff) * Math.min(speed, Math.abs(diff));
    }
}
