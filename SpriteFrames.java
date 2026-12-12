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
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                            RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.translate(x, y);
        if (flip) {
            // Mirror around the hitbox so the body stays in the same place
            g2.translate(w, 0);
            g2.scale(-1, 1);
        }
        g2.scale(w / (double) body.width, h / (double) body.height);
        g2.translate(-body.x, -body.y);
        g2.drawImage(frames[i], 0, 0, null);
        g2.dispose();
    }
}
