import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;

import javax.imageio.ImageIO;

/**
 * SpriteFrames class
 * Loads a numbered sequence of animation frames and draws them so that the
 * character's body lines up exactly with its collision hitbox.
 *
 * Frame images often contain transparent padding or long props (like a
 * lance) that shouldn't count for collisions. On load, this class finds the
 * "body" of the character: the widest solid run of columns, ignoring thin
 * pieces that stick out. When drawing, that body box is scaled onto the
 * hitbox, and anything outside it (the lance, a tail tip) just overhangs.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 12, 2026
 */

public class SpriteFrames {
    // A column counts as "body" if at least this fraction of its pixels are solid
    private static final double BODY_COLUMN_FILL = 0.15;
    // Alpha above which a pixel counts as solid
    private static final int ALPHA_SOLID = 40;

    private final BufferedImage[] frames;
    private final Rectangle body; // body box in image pixels (same for every frame)
    // Frames already resized for a hitbox size (see scaled())
    private final java.util.Map<Long, BufferedImage> scaledCache = new java.util.HashMap<>();

    private SpriteFrames(BufferedImage[] frames, Rectangle body) {
        this.frames = frames;
        this.body = body;
    }

    /**
     * Loads frames named by nameFormat (with %d = 1..count) from dir.
     *
     * @return the loaded frames, or null if any frame is missing or unreadable
     */
    public static SpriteFrames load(String dir, String nameFormat, int count) {
        BufferedImage[] imgs = new BufferedImage[count];
        Rectangle body = null;
        for (int i = 0; i < count; i++) {
            String path = dir + "/" + String.format(nameFormat, i + 1);
            try {
                imgs[i] = ImageIO.read(new File(path));
            } catch (Exception e) {
                imgs[i] = null;
            }
            if (imgs[i] == null) {
                return null;
            }
            // Use one box that covers the body in every frame, so the
            // character doesn't jitter or change size while walking
            Rectangle b = findBody(imgs[i]);
            body = (body == null) ? b : body.union(b);
        }
        return new SpriteFrames(imgs, body);
    }

    /**
     * Finds the body box of one image: the longest run of columns that are
     * at least BODY_COLUMN_FILL solid, and the rows that are solid within it.
     */
    private static Rectangle findBody(BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        int minFill = Math.max(2, (int) Math.ceil(h * BODY_COLUMN_FILL));

        // Longest run of "body" columns
        int bestStart = 0;
        int bestLen = 0;
        int runStart = -1;
        for (int x = 0; x <= w; x++) {
            boolean isBody = x < w && solidInColumn(img, x) >= minFill;
            if (isBody && runStart < 0) {
                runStart = x;
            } else if (!isBody && runStart >= 0) {
                if (x - runStart > bestLen) {
                    bestStart = runStart;
                    bestLen = x - runStart;
                }
                runStart = -1;
            }
        }
        if (bestLen == 0) {
            return new Rectangle(0, 0, w, h); // nothing solid: use the whole image
        }

        // Top and bottom of the solid pixels inside those columns
        int top = h;
        int bottom = -1;
        for (int y = 0; y < h; y++) {
            for (int x = bestStart; x < bestStart + bestLen; x++) {
                if ((img.getRGB(x, y) >>> 24) > ALPHA_SOLID) {
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y);
                    break;
                }
            }
        }
        return new Rectangle(bestStart, top, bestLen, bottom - top + 1);
    }

    private static int solidInColumn(BufferedImage img, int x) {
        int n = 0;
        for (int y = 0; y < img.getHeight(); y++) {
            if ((img.getRGB(x, y) >>> 24) > ALPHA_SOLID) {
                n++;
            }
        }
        return n;
    }

    /**
     * Returns the number of frames.
     */
    public int count() {
        return frames.length;
    }

    /**
     * Returns the hitbox width that keeps the body's proportions for a given height.
     */
    public int widthForHeight(int height) {
        return Math.max(1, (int) Math.round(height * body.width / (double) body.height));
    }

    /**
     * Returns the hitbox height that keeps the body's proportions for a given width.
     */
    public int heightForWidth(int width) {
        return Math.max(1, (int) Math.round(width * body.height / (double) body.width));
    }

    /**
     * Draws frame i so the body box exactly covers the hitbox (x, y, w, h).
     * Parts of the image outside the body overhang the hitbox.
     *
     * @param flip mirror horizontally (around the hitbox center), e.g. when facing left
     */
    public void draw(Graphics2D g, int i, double x, double y, int w, int h, boolean flip) {
        BufferedImage img = scaled(i, w, h, flip);
        g.drawImage(img, (int) Math.round(originX(x, w, img.getWidth(), flip)),
                    (int) Math.round(originY(y, h)), null);
    }

    /**
     * Returns the screen area frame images cover when drawn on the hitbox
     * (x, y, w, h), so the game knows which part of the screen to redraw.
     */
    public Rectangle drawnBounds(double x, double y, int w, int h, boolean flip) {
        BufferedImage img = scaled(0, w, h, flip);
        int ox = (int) Math.round(originX(x, w, img.getWidth(), flip));
        int oy = (int) Math.round(originY(y, h));
        return new Rectangle(ox - 1, oy - 1, img.getWidth() + 2, img.getHeight() + 2);
    }

    // Left edge of the drawn image, so the body box lands on the hitbox
    private double originX(double x, int w, int imgW, boolean flip) {
        double sx = w / (double) body.width;
        return flip ? x + w + sx * body.x - imgW : x - sx * body.x;
    }

    // Top edge of the drawn image
    private double originY(double y, int h) {
        return y - (h / (double) body.height) * body.y;
    }

    /**
     * Returns frame i resized for a w x h hitbox (and mirrored if flip).
     * Resizing is slow, so each size is made once and then reused; after
     * that, drawing a frame is a plain image copy.
     */
    private BufferedImage scaled(int i, int w, int h, boolean flip) {
        long key = ((long) w << 40) | ((long) h << 20) | ((long) i << 1) | (flip ? 1 : 0);
        BufferedImage img = scaledCache.get(key);
        if (img == null) {
            double sx = w / (double) body.width;
            double sy = h / (double) body.height;
            int iw = Math.max(1, (int) Math.ceil(frames[i].getWidth() * sx));
            int ih = Math.max(1, (int) Math.ceil(frames[i].getHeight() * sy));
            img = new BufferedImage(iw, ih, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g2 = img.createGraphics();
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                                RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            if (flip) {
                g2.translate(iw, 0);
                g2.scale(-1, 1);
            }
            g2.scale(sx, sy);
            g2.drawImage(frames[i], 0, 0, null);
            g2.dispose();
            scaledCache.put(key, img);
        }
        return img;
    }
}
