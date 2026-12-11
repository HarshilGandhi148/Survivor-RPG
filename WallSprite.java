import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Set;

/**
 * WallSprite class
 * Renders all wall tiles from a TileGrid as filled rectangles.
 * Static — no movement or state.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 11, 2026
 */

public class WallSprite implements Sprite {
    private final TileGrid tileGrid;
    private final Color wallColor;

    public WallSprite(TileGrid tileGrid, Color wallColor) {
        this.tileGrid = tileGrid;
        this.wallColor = wallColor;
    }

    @Override
    public void draw(Graphics2D g, double x, double y, int frameW, int frameH) {
        g.setColor(wallColor);
        int tileSize = tileGrid.getTileSize();
        for (int r = 0; r < tileGrid.getRows(); r++) {
            for (int c = 0; c < tileGrid.getCols(); c++) {
                if (tileGrid.isWall(c, r)) {
                    g.fillRect(c * tileSize, r * tileSize, tileSize, tileSize);
                }
            }
        }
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
