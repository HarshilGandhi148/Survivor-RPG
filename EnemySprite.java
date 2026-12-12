import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Set;

/**
 * EnemySprite class
 * A scorpion that greedily chases the player, one step at a time.
 * Each frame it picks the axis (X or Y) with the larger gap to the player,
 * tries to move; if blocked by a wall, it falls back to the other axis.
 * The scorpion is animated from a set of walk frames loaded from the
 * enemyFrames/ directory, and its hitbox is shaped like its body.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 12, 2026
 */

public class EnemySprite implements Sprite {
    private static final int MAX_LIFETIME = 600; // ~10 seconds at 60fps
    private static final String FRAME_DIR = "enemyFrames";
    private static final int FRAME_COUNT = 4;
    private static final int ANIM_TICKS_PER_FRAME = 6; // how many game frames per walk step
    private static final int BODY_WIDTH = 26;          // scorpion body (and hitbox) width in pixels

    private double x;      // hitbox top-left
    private double y;
    private final int width;  // hitbox size
    private final int height;
    private int framesAlive;
    private final int speed;
    private final TileGrid tileGrid;
    private final PlayerSprite target;
    private int stunFrames; // frames left frozen after hitting the player

    // Animation state
    private final SpriteFrames frames; // null if the images couldn't be loaded
    private int animFrame;
    private int animCounter;
    private boolean facingLeft;

    // Walk frames are loaded from disk once and shared by every scorpion
    private static SpriteFrames sharedFrames;
    private static boolean framesLoaded;

    /**
     * Returns the scorpion walk frames, loading them the first time.
     *
     * @return the frames, or null if the images couldn't be loaded
     */
    public static SpriteFrames walkFrames() {
        if (!framesLoaded) {
            sharedFrames = SpriteFrames.load(FRAME_DIR, "scorpion_walk_%d_1x.png", FRAME_COUNT);
            framesLoaded = true;
        }
        return sharedFrames;
    }

    /**
     * Creates an enemy centered inside the box at (x, y) of the given size
     * (normally one map tile).
     *
     * @param x    pixel x of the box's top-left
     * @param y    pixel y of the box's top-left
     * @param size box size in pixels; the hitbox fits inside it
     */
    public EnemySprite(double x, double y, int size, int speed, TileGrid tileGrid, PlayerSprite target) {
        this.framesAlive = 0;
        this.speed = speed;
        this.tileGrid = tileGrid;
        this.target = target;

        this.frames = walkFrames();
        if (frames != null) {
            this.width = Math.min(size, BODY_WIDTH);
            this.height = Math.min(size, frames.heightForWidth(width));
        } else {
            // Fallback: a solid square half the box size
            this.width = size / 2;
            this.height = size / 2;
        }

        // Center the hitbox in the box (whole pixels, so it can sit flush against walls)
        this.x = Math.round(x) + (size - width) / 2;
        this.y = Math.round(y) + (size - height) / 2;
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
     * Draws an animated scorpion icon (walking in place) for menus like the
     * title screen. Falls back to a red square if the images are missing.
     *
     * @param cx    center x
     * @param cy    center y
     * @param width body width in pixels (height follows the image's proportions)
     * @param flip  true to face left
     */
    public static void drawIcon(Graphics2D g, double cx, double cy, int width, boolean flip) {
        SpriteFrames f = walkFrames();
        if (f == null) {
            g.setColor(Color.RED);
            g.fillRect((int) (cx - width / 2.0), (int) (cy - width / 2.0), width, width);
            return;
        }
        int height = f.heightForWidth(width);
        // ~16ms per game frame, so this matches the in-game walk speed
        int frame = (int) (System.currentTimeMillis() / (ANIM_TICKS_PER_FRAME * 16L) % f.count());
        f.draw(g, frame, cx - width / 2.0, cy - height / 2.0, width, height, flip);
    }

    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        if (frames == null) {
            // Fallback: solid red square
            g.setColor(isStunned() ? new Color(255, 0, 0, 90) : Color.RED);
            g.fillRect((int) this.x, (int) this.y, width, height);
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        // Stunned enemies are drawn faded
        if (isStunned()) {
            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f));
        }
        frames.draw(g2, animFrame, this.x, this.y, width, height, facingLeft);
        g2.dispose();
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
            animCounter = 0;
            animFrame = 0;
            return;
        }

        // Chase center-to-center so the scorpion heads for the middle of the knight
        double gapX = (target.getX() + target.getWidth() / 2.0) - (x + width / 2.0);
        double gapY = (target.getY() + target.getHeight() / 2.0) - (y + height / 2.0);

        // Step at most 'speed', but never overshoot the target (prevents jitter)
        double stepX = Math.signum(gapX) * Math.min(speed, Math.abs(gapX));
        double stepY = Math.signum(gapY) * Math.min(speed, Math.abs(gapY));

        // Track horizontal facing for the animation
        if (gapX < 0) {
            facingLeft = true;
        } else if (gapX > 0) {
            facingLeft = false;
        }

        boolean moved;
        if (Math.abs(gapX) >= Math.abs(gapY)) {
            moved = moveX(stepX, frameW) || moveY(stepY, frameH); // X first, fall back to Y
        } else {
            moved = moveY(stepY, frameH) || moveX(stepX, frameW); // Y first, fall back to X
        }

        // Advance the walk animation only when actually moving
        if (moved && frames != null) {
            animCounter++;
            if (animCounter >= ANIM_TICKS_PER_FRAME) {
                animCounter = 0;
                animFrame = (animFrame + 1) % frames.count();
            }
        }
    }

    /**
     * Moves horizontally by up to 'step' pixels, stopping flush against walls.
     *
     * @return true if the enemy moved at all
     */
    private boolean moveX(double step, int frameW) {
        double start = x;
        int dir = (int) Math.signum(step);
        for (double left = Math.abs(step); left > 0 && dir != 0; left--) {
            double next = Math.max(0, Math.min(frameW - width, x + dir * Math.min(1, left)));
            if (next == x || tileGrid.collides(next, y, width, height)) {
                break;
            }
            x = next;
        }
        return x != start;
    }

    /**
     * Moves vertically by up to 'step' pixels, stopping flush against walls.
     *
     * @return true if the enemy moved at all
     */
    private boolean moveY(double step, int frameH) {
        double start = y;
        int dir = (int) Math.signum(step);
        for (double left = Math.abs(step); left > 0 && dir != 0; left--) {
            double next = Math.max(0, Math.min(frameH - height, y + dir * Math.min(1, left)));
            if (next == y || tileGrid.collides(x, next, width, height)) {
                break;
            }
            y = next;
        }
        return y != start;
    }
}
