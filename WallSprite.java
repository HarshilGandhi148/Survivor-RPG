import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Set;

/**
 * WallSprite class
 * Renders all wall tiles from a TileGrid as stone brick walls.
 * Each wall tile gets staggered bricks with slight color variation,
 * mortar lines, beveled edges where the wall meets the floor, and a soft
 * shadow cast onto the floor below and to the right.
 * Static — no movement or state. The walls never change during a level,
 * so they are drawn once into an image and that image is reused every frame.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 12, 2026
 */

public class WallSprite implements Sprite {
    private static final int BRICK_W = 40; // brick width in pixels
    private static final int BRICK_H = 20; // brick height in pixels (2 rows per 40px tile)
    private static final int SHADOW = 8;   // depth of the shadow cast onto the floor

    private final TileGrid tileGrid;
    private final Color wallColor;
    private BufferedImage cache; // pre-rendered walls, built on first draw

    public WallSprite(TileGrid tileGrid, Color wallColor) {
        this.tileGrid = tileGrid;
        this.wallColor = wallColor;
    }

    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        if (cache == null) {
            cache = render();
        }
        g.drawImage(cache, 0, 0, null);
    }

    /**
     * Draws every wall tile (and the floor shadows next to them) into one image.
     */
    private BufferedImage render() {
        int ts = tileGrid.getTileSize();
        int rows = tileGrid.getRows();
        int cols = tileGrid.getCols();
        BufferedImage img = new BufferedImage(cols * ts, rows * ts, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();

        // Shadows first, so the walls are drawn on top of them
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (!tileGrid.isWall(c, r)) {
                    drawFloorShadow(g, c, r, ts);
                }
            }
        }
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (tileGrid.isWall(c, r)) {
                    drawWallTile(g, c, r, ts);
                }
            }
        }
        g.dispose();
        return img;
    }

    /**
     * Darkens the top and left edges of a floor tile that sits just below
     * or to the right of a wall, so walls look like they stand up off the floor.
     */
    private void drawFloorShadow(Graphics2D g, int c, int r, int ts) {
        int x = c * ts;
        int y = r * ts;
        Color dark = new Color(0, 0, 0, 110);
        Color clear = new Color(0, 0, 0, 0);
        if (tileGrid.isWall(c, r - 1)) {
            g.setPaint(new GradientPaint(0, y, dark, 0, y + SHADOW, clear));
            g.fillRect(x, y, ts, SHADOW);
        }
        if (tileGrid.isWall(c - 1, r)) {
            g.setPaint(new GradientPaint(x, 0, dark, x + SHADOW, 0, clear));
            g.fillRect(x, y, SHADOW, ts);
        }
    }

    /**
     * Draws one wall tile: mortar background, staggered bricks, and edge bevels.
     */
    private void drawWallTile(Graphics2D g, int c, int r, int ts) {
        int x = c * ts;
        int y = r * ts;

        // Mortar fills the tile; bricks are drawn on top with 1px gaps
        g.setColor(shade(wallColor, -18));
        g.fillRect(x, y, ts, ts);

        // Bricks use map coordinates, so the pattern runs seamlessly across tiles
        g.setClip(x, y, ts, ts);
        for (int by = y; by < y + ts; by += BRICK_H) {
            int course = by / BRICK_H;
            int offset = (course % 2 == 0) ? 0 : BRICK_W / 2; // stagger every other row
            // Leftmost brick edge at or before x that lines up with this row's stagger
            int startX = x - Math.floorMod(x - offset, BRICK_W);
            for (int bx = startX; bx < x + ts; bx += BRICK_W) {
                drawBrick(g, bx, by);
            }
        }
        g.setClip(null);

        // Bevel the edges that face open floor: lit on top/left, shaded on bottom/right
        if (!tileGrid.isWall(c, r - 1)) {
            g.setColor(shade(wallColor, 40));
            g.fillRect(x, y, ts, 2);
        }
        if (!tileGrid.isWall(c - 1, r)) {
            g.setColor(shade(wallColor, 25));
            g.fillRect(x, y, 2, ts);
        }
        if (!tileGrid.isWall(c, r + 1)) {
            // Front face of the wall: a darker band along the bottom
            g.setColor(shade(wallColor, -28));
            g.fillRect(x, y + ts - 6, ts, 6);
            g.setColor(shade(wallColor, -40));
            g.fillRect(x, y + ts - 1, ts, 1);
        }
        if (!tileGrid.isWall(c + 1, r)) {
            g.setColor(shade(wallColor, -30));
            g.fillRect(x + ts - 2, y, 2, ts);
        }

    }

    /**
     * Draws one brick whose top-left is (bx, by), with a slight random tint.
     * The 1px gap left on the right and bottom shows the mortar.
     */
    private void drawBrick(Graphics2D g, int bx, int by) {
        int variation = hash(bx, by) % 7 - 3; // -3..+3 brightness
        g.setColor(shade(wallColor, variation));
        g.fillRect(bx, by, BRICK_W - 1, BRICK_H - 1);
    }

    // Brightens (amount > 0) or darkens (amount < 0) a color, clamped to 0..255
    private static Color shade(Color c, int amount) {
        return new Color(
            clamp(c.getRed() + amount),
            clamp(c.getGreen() + amount),
            clamp(c.getBlue() + amount),
            c.getAlpha());
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    // Deterministic non-negative hash so the walls look the same every frame
    private static int hash(int a, int b) {
        int h = a * 73856093 ^ b * 19349663;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return h & 0x7fffffff;
    }

    @Override
    public double getX() {
        return 0;
    }

    @Override
    public double getY() {
        return 0;
    }

    // No movement — walls are static
    @Override
    public void update(int frameW, int frameH, Set<Integer> keysDown) {
        // no-op
    }
}
