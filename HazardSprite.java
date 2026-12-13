import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.util.Set;

/**
 * HazardSprite class
 * A stationary spiked mine that arms itself, then explodes.
 * While arming, a red warning ring closes in on it, its core blinks faster
 * and faster, its spikes heat up from steel gray to orange, and it shakes
 * just before it goes off. Its 8 spikes point the same directions the
 * flying spikes will travel, so the player can see the danger lines.
 * When exploded, GamePanel checks isExploded() and spawns 8 SpikeSprites.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 12, 2026
 */

public class HazardSprite implements Sprite {
    private enum State { BLINKING, EXPLODED }

    private static final int BLINK_FRAMES = 40;   // time until explosion (~0.67s at 60fps)

    private static final Color STEEL = new Color(0x9A, 0x9A, 0xA8);
    private static final Color HOT = new Color(0xFF, 0x6A, 0x1A);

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

        drawMine(g, this.x + size / 2.0, this.y + size / 2.0, size, framesAlive, true);
    }

    /**
     * Draws a hazard icon for menus (title and end screens). It loops through
     * the arming animation without the warning ring, so it stays compact.
     *
     * @param cx   center x
     * @param cy   center y
     * @param size hazard size in pixels
     */
    public static void drawIcon(Graphics2D g, double cx, double cy, int size) {
        // ~16ms per game frame; loop the countdown with a short pause after it
        int loop = BLINK_FRAMES + 20;
        int frame = (int) (System.currentTimeMillis() / 16 % loop);
        drawMine(g, cx, cy, size, frame, false);
    }

    // Mine images, one per size/frame/ring, drawn once and reused
    private static final java.util.Map<Long, BufferedImage> MINE_CACHE = new java.util.HashMap<>();

    /**
     * Draws the mine centered at (cx, cy) as it looks the given number of
     * frames after it spawned. Each look is drawn once into an image and
     * reused, because the glow and smooth edges are slow to draw.
     *
     * @param frame frames since it spawned (drives the arming, blinking, and shaking)
     * @param ring  whether to draw the red warning ring on the floor
     */
    private static void drawMine(Graphics2D g, double cx, double cy, int size, int frame, boolean ring) {
        double p = Math.min(1.0, (double) frame / BLINK_FRAMES); // 0 → 1 as it arms
        // Shake in the last 30% of the countdown
        if (p > 0.7) {
            cx += (frame % 2 == 0) ? 1 : -1;
        }
        long key = ((long) size << 20) | ((long) frame << 1) | (ring ? 1 : 0);
        BufferedImage img = MINE_CACHE.get(key);
        if (img == null) {
            int r = imageRadius(size);
            img = new BufferedImage(r * 2, r * 2, BufferedImage.TYPE_INT_ARGB);
            Graphics2D gi = img.createGraphics();
            drawMineShape(gi, r, r, size, p, frame, ring);
            gi.dispose();
            MINE_CACHE.put(key, img);
        }
        int r = img.getWidth() / 2;
        g.drawImage(img, (int) Math.round(cx) - r, (int) Math.round(cy) - r, null);
    }

    // Half the side of a mine image: room for the widest warning ring
    private static int imageRadius(int size) {
        return (int) Math.ceil(size * 1.3) + 3;
    }

    /**
     * Draws the mine itself centered at (cx, cy).
     *
     * @param p     arming progress, 0 (just spawned) to 1 (about to explode)
     * @param frame frames since it spawned (drives the blinking)
     * @param ring  whether to draw the red warning ring on the floor
     */
    private static void drawMineShape(Graphics2D g, double cx, double cy, int size,
                                      double p, int frame, boolean ring) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Warning ring on the floor, closing in as the explosion gets near
        if (ring) {
            double ringR = size * (1.3 - 0.7 * p);
            g2.setColor(new Color(255, 60, 40, (int) (60 + 140 * p)));
            g2.setStroke(new BasicStroke(1.5f));
            g2.drawOval((int) (cx - ringR), (int) (cy - ringR), (int) (ringR * 2), (int) (ringR * 2));
        }

        // Orange glow that grows stronger
        float glowR = (float) (size * 0.9);
        g2.setPaint(new RadialGradientPaint(
            (float) cx, (float) cy, glowR,
            new float[]{0f, 1f},
            new Color[]{new Color(255, 120, 0, (int) (40 + 110 * p)), new Color(255, 120, 0, 0)}));
        g2.fillOval((int) (cx - glowR), (int) (cy - glowR), (int) (glowR * 2), (int) (glowR * 2));

        // 8 spikes, matching the directions the flying spikes will go;
        // they heat up from steel gray to orange
        Color spikeColor = blend(STEEL, HOT, p);
        double bodyR = size * 0.32;
        double tipR = size * (0.44 + 0.08 * p);
        double halfBase = Math.PI / 14; // half-width of each spike's base, in radians
        g2.setColor(spikeColor);
        for (int i = 0; i < 8; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 4;
            int[] px = {
                (int) Math.round(cx + Math.cos(a - halfBase) * bodyR),
                (int) Math.round(cx + Math.cos(a) * tipR),
                (int) Math.round(cx + Math.cos(a + halfBase) * bodyR)};
            int[] py = {
                (int) Math.round(cy + Math.sin(a - halfBase) * bodyR),
                (int) Math.round(cy + Math.sin(a) * tipR),
                (int) Math.round(cy + Math.sin(a + halfBase) * bodyR)};
            g2.fillPolygon(px, py, 3);
        }

        // Dark metal body with a top-left highlight
        int bd = (int) Math.round(size * 0.64);
        int bx = (int) Math.round(cx - bd / 2.0);
        int by = (int) Math.round(cy - bd / 2.0);
        g2.setPaint(new GradientPaint(bx, by, new Color(0x55, 0x55, 0x62),
                                      bx + bd, by + bd, new Color(0x1A, 0x1A, 0x22)));
        g2.fillOval(bx, by, bd, bd);
        g2.setColor(new Color(0x0E, 0x0E, 0x14));
        g2.setStroke(new BasicStroke(1f));
        g2.drawOval(bx, by, bd - 1, bd - 1);
        g2.setColor(new Color(255, 255, 255, 90));
        g2.drawArc(bx + 2, by + 2, bd - 6, bd - 6, 100, 70);

        // Core light: blinks faster as the explosion approaches (every 8 frames → every 2)
        int period = Math.max(2, (int) Math.round(8 - 6 * p));
        boolean lit = (frame / period) % 2 == 0;
        int cd = (int) Math.round(size * 0.28);
        int ccx = (int) Math.round(cx - cd / 2.0);
        int ccy = (int) Math.round(cy - cd / 2.0);
        if (lit) {
            g2.setColor(new Color(0xFF, 0xD0, 0x40));
            g2.fillOval(ccx, ccy, cd, cd);
            g2.setColor(new Color(255, 255, 220));
            g2.fillOval(ccx + cd / 4, ccy + cd / 4, cd / 2, cd / 2);
        } else {
            g2.setColor(new Color(0x7A, 0x1A, 0x10));
            g2.fillOval(ccx, ccy, cd, cd);
        }

        g2.dispose();
    }

    // Mixes two colors: t = 0 gives a, t = 1 gives b
    private static Color blend(Color a, Color b, double t) {
        return new Color(
            (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
            (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
            (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    @Override
    public java.awt.Rectangle getDrawBounds() {
        int r = imageRadius(size) + 2; // +1 for the shake, +1 for rounding
        int cx = (int) Math.round(x + size / 2.0);
        int cy = (int) Math.round(y + size / 2.0);
        return new java.awt.Rectangle(cx - r, cy - r, r * 2, r * 2);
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
