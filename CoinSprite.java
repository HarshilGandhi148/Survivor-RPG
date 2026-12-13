import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Set;

/**
 * CoinSprite class
 * An animated gold coin that the player can collect by overlapping it.
 * The coin spins in place, bobs gently above a shadow, and glows.
 * When collected it floats up, fades, and bursts
 * into a ring of sparkles.
 * All coins exist from the start of the game; none are spawned later.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 12, 2026
 */

public class CoinSprite implements Sprite {
    private static final int SPIN_PERIOD = 80;     // frames per full spin (~1.3s)
    private static final int BOB_PERIOD = 110;     // frames per bob up and down
    private static final double BOB_HEIGHT = 2.5;  // pixels the coin bobs up and down
    private static final int COLLECT_FRAMES = 24;  // length of the pickup animation

    private static final Color GOLD_LIGHT = new Color(0xFF, 0xF1, 0x8A);
    private static final Color GOLD = new Color(0xFF, 0xD7, 0x00);
    private static final Color GOLD_DARK = new Color(0xC8, 0x8A, 0x00);
    private static final Color GOLD_EDGE = new Color(0x8A, 0x5A, 0x00);

    private final double x;
    private final double y;
    private final int size;
    private final int phase; // per-coin animation offset so coins don't spin in sync
    private int frame;
    private boolean collected;
    private int collectFrame; // frames since collected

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
        this.phase = Math.floorMod((int) x * 31 + (int) y * 17, 997);
        this.collected = false;
    }

    /**
     * Returns true if this coin has been collected.
     */
    public boolean isCollected() {
        return collected;
    }

    /**
     * Marks this coin as collected and starts its pickup animation.
     */
    public void collect() {
        this.collected = true;
        this.collectFrame = 0;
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
        this.collectFrame = 0;
    }

    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        if (collected && collectFrame >= COLLECT_FRAMES) return; // pickup animation finished

        if (collected) {
            // Draw on a copy so antialiasing and transparency don't leak into other sprites
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            drawPickup(g2);
            g2.dispose();
        } else {
            drawIdle(g);
        }
    }

    /**
     * Draws the coin spinning and bobbing in place.
     */
    private void drawIdle(Graphics2D g) {
        int t = frame + phase;
        double bob = Math.sin(2 * Math.PI * t / BOB_PERIOD); // -1..1
        double cx = this.x + size / 2.0;
        double cy = this.y + size / 2.0 - bob * BOB_HEIGHT;

        // Shadow on the floor: smaller and fainter while the coin is higher
        double shadowW = size * (0.75 - 0.1 * bob);
        int shadowAlpha = (int) (70 - 20 * bob);
        g.setColor(new Color(0, 0, 0, shadowAlpha));
        g.fillOval((int) (this.x + size / 2.0 - shadowW / 2), (int) (this.y + size + 1),
                   (int) shadowW, 4);

        drawIcon(g, cx, cy, size, 2 * Math.PI * t / SPIN_PERIOD, true);
    }

    /**
     * Draws the pickup animation: the coin rises, spins fast, and fades
     * while a ring and sparkles burst outward.
     */
    private void drawPickup(Graphics2D g) {
        double p = (double) collectFrame / COLLECT_FRAMES; // 0 → 1
        double cx = this.x + size / 2.0;
        double cy = this.y + size / 2.0 - 14 * p;
        float fade = (float) (1 - p);

        // Expanding ring
        double ringR = size / 2.0 + 14 * p;
        g.setColor(new Color(255, 230, 120, (int) (200 * fade)));
        g.setStroke(new BasicStroke(2f));
        g.drawOval((int) (cx - ringR), (int) (cy - ringR), (int) (ringR * 2), (int) (ringR * 2));

        // Sparkles flying out diagonally
        double dist = size / 2.0 + 16 * p;
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + i * Math.PI / 2;
            drawSparkle(g, cx + Math.cos(a) * dist, cy + Math.sin(a) * dist,
                        4 * fade, (int) (255 * fade));
        }

        // The coin itself, spinning quickly, growing slightly, and fading out
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, fade));
        drawCoin(g, cx, cy, size * (1 + 0.3 * p), 2 * Math.PI * (frame + phase) / 12.0);
    }

    /**
     * Draws a coin icon in the same style as the in-game coins, for use on
     * the title screen, end screens, and HUD.
     *
     * @param g        graphics context (left unchanged)
     * @param cx       center x
     * @param cy       center y
     * @param diameter coin diameter in pixels
     * @param angle    spin angle in radians (0 = facing the viewer)
     * @param glow     whether to draw the soft golden glow behind it
     */
    public static void drawIcon(Graphics2D g, double cx, double cy, double diameter,
                                double angle, boolean glow) {
        int d = (int) Math.round(diameter);
        int step = Math.floorMod((int) Math.round(angle / (2 * Math.PI) * SPIN_STEPS), SPIN_STEPS);
        BufferedImage img = coinImage(d, glow, step);
        int r = img.getWidth() / 2;
        g.drawImage(img, (int) Math.round(cx) - r, (int) Math.round(cy) - r, null);
    }

    // How many different spin angles are drawn (one image each)
    private static final int SPIN_STEPS = 40;
    // Coin images, drawn once per size/glow/angle and reused every frame
    private static final java.util.Map<Long, BufferedImage> COIN_CACHE = new java.util.HashMap<>();

    /**
     * Returns the image of a coin of diameter d at spin step (0..SPIN_STEPS-1),
     * with its glow if asked. The coin is centered in the image. Gradients and
     * smooth edges are slow to draw, so each image is drawn only once.
     */
    private static BufferedImage coinImage(int d, boolean glow, int step) {
        long key = ((long) d << 20) | ((long) step << 1) | (glow ? 1 : 0);
        BufferedImage img = COIN_CACHE.get(key);
        if (img == null) {
            int r = imageRadius(d, glow);
            img = new BufferedImage(r * 2, r * 2, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (glow) {
                int glowR = (int) Math.round(d * 0.95);
                g.setPaint(new RadialGradientPaint(
                    r, r, glowR,
                    new float[]{0f, 1f},
                    new Color[]{new Color(255, 215, 0, 70), new Color(255, 215, 0, 0)}));
                g.fillOval(r - glowR, r - glowR, glowR * 2, glowR * 2);
            }
            drawCoin(g, r, r, d, 2 * Math.PI * step / SPIN_STEPS);
            g.dispose();
            COIN_CACHE.put(key, img);
        }
        return img;
    }

    // Half the side of a coin image: room for the glow, or just the coin
    private static int imageRadius(int d, boolean glow) {
        int coinR = (d + 1) / 2 + 3;
        return glow ? Math.max(coinR, (int) Math.round(d * 0.95)) : coinR;
    }

    /**
     * Draws the coin centered at (cx, cy), turned by the given spin angle.
     * The face narrows as the coin turns, and the edge shows as a darker rim
     * on one side to give it thickness.
     *
     * @param d     coin diameter in pixels
     * @param angle spin angle in radians (0 = facing the viewer)
     */
    private static void drawCoin(Graphics2D g, double cx, double cy, double d, double angle) {
        double turn = Math.cos(angle);                  // 1 = face-on, 0 = edge-on
        double w = Math.max(2, d * Math.abs(turn));     // visible face width
        double thick = Math.min(3, d * 0.18) * Math.sin(angle); // edge shows to the side

        int top = (int) Math.round(cy - d / 2);
        int h = (int) Math.round(d);

        // Coin edge (thickness)
        g.setColor(GOLD_EDGE);
        g.fillOval((int) Math.round(cx - w / 2 + thick), top, (int) Math.round(w), h);
        if (Math.abs(thick) > 0.5) {
            int ex = (int) Math.round(Math.min(cx, cx + thick));
            g.fillRect(ex, top, (int) Math.ceil(Math.abs(thick)), h);
        }

        int fx = (int) Math.round(cx - w / 2);
        int fw = (int) Math.round(w);
        boolean front = turn >= 0;

        // Face: diagonal gold gradient (the back face is a little darker)
        g.setPaint(new GradientPaint(
            fx, top, front ? GOLD_LIGHT : GOLD,
            fx + fw, top + h, front ? GOLD_DARK : GOLD_EDGE));
        g.fillOval(fx, top, fw, h);

        // Rim
        g.setColor(GOLD_DARK);
        g.setStroke(new BasicStroke(1f));
        g.drawOval(fx, top, fw - 1, h - 1);

        // Details only show once the face is wide enough to read
        if (fw >= 7) {
            // Diamond emblem in the center
            double ew = d * 0.16 * Math.abs(turn);
            double eh = d * 0.24;
            int[] px = {(int) cx, (int) (cx + ew), (int) cx, (int) (cx - ew)};
            int[] py = {(int) (cy - eh), (int) cy, (int) (cy + eh), (int) cy};
            g.setColor(front ? GOLD_DARK : GOLD_EDGE);
            g.fillPolygon(px, py, 4);

            // Shine on the upper-left of the face
            g.setColor(new Color(255, 255, 255, front ? 190 : 90));
            g.setStroke(new BasicStroke(1.5f));
            g.drawArc(fx + 2, top + 2, Math.max(1, fw - 6), h - 6, 110, 70);
        }
    }

    /**
     * Draws a four-point star sparkle centered at (sx, sy).
     */
    private static void drawSparkle(Graphics2D g, double sx, double sy, double r, int alpha) {
        if (r < 0.5 || alpha <= 0) return;
        double k = r * 0.3; // pinch at the center
        int[] px = {(int) sx, (int) (sx + k), (int) (sx + r), (int) (sx + k),
                    (int) sx, (int) (sx - k), (int) (sx - r), (int) (sx - k)};
        int[] py = {(int) (sy - r), (int) (sy - k), (int) sy, (int) (sy + k),
                    (int) (sy + r), (int) (sy + k), (int) sy, (int) (sy - k)};
        g.setColor(new Color(255, 255, 220, Math.min(255, alpha)));
        g.fillPolygon(px, py, 8);
    }

    @Override
    public java.awt.Rectangle getDrawBounds() {
        int cx = (int) Math.round(x + size / 2.0);
        int cy = (int) Math.round(y + size / 2.0);
        if (collected && collectFrame >= COLLECT_FRAMES) {
            return new java.awt.Rectangle(cx, cy, 0, 0); // nothing drawn anymore
        }
        if (collected) {
            // Pickup: rises 14px while the ring and sparkles spread ~30px out
            return new java.awt.Rectangle(cx - 36, cy - 52, 72, 88);
        }
        int r = imageRadius(size, true);
        // Bobbing moves it up to 3px; the shadow sits just below the coin
        int bottom = Math.max(cy + r + 4, (int) (y + size) + 7);
        return new java.awt.Rectangle(cx - r - 2, cy - r - 5, r * 2 + 4, bottom - (cy - r - 5));
    }

    @Override
    public double getX() {
        return x;
    }

    @Override
    public double getY() {
        return y;
    }

    // Coins don't move — this just advances the animation
    @Override
    public void update(int frameW, int frameH, Set<Integer> keysDown) {
        frame++;
        if (collected && collectFrame < COLLECT_FRAMES) {
            collectFrame++;
        }
    }
}
