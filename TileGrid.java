import java.util.Arrays;

/**
 * TileGrid class
 * A 2D grid of tiles where each cell is either a wall (true) or open (false).
 * Tile size is 40px, matching the player size, so the player occupies exactly one cell.
 * This grid doubles as the A* pathfinding map — call getGrid() to export it.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 11, 2026
 */

public class TileGrid {
    private static final int TILE_SIZE = 40;

    // true = wall, false = open
    private final boolean[][] grid;
    private final int rows;
    private final int cols;

    /**
     * Constructs a TileGrid from a 2D int array.
     * 1 = wall, 0 = open.
     *
     * @param level 2D array of ints (1 or 0) representing the level layout
     */
    public TileGrid(int[][] level) {
        this.rows = level.length;
        this.cols = level[0].length;
        this.grid = new boolean[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                grid[r][c] = (level[r][c] == 1);
            }
        }
    }

    /**
     * Returns true if the cell at (col, row) is a wall.
     * Returns true for out-of-bounds cells (treats them as walls).
     *
     * @param col column index
     * @param row row index
     * @return true if wall or out of bounds
     */
    public boolean isWall(int col, int row) {
        if (row < 0 || row >= rows || col < 0 || col >= cols) {
            return true; // treat outside the grid as wall
        }
        return grid[row][col];
    }

    /**
     * Returns true if any cell overlapped by the given pixel rectangle is a wall.
     * The rectangle is defined by its top-left corner (px, py) and its width/height.
     *
     * @param px     pixel x of top-left
     * @param py     pixel y of top-left
     * @param width  pixel width
     * @param height pixel height
     * @return true if the rectangle overlaps at least one wall tile
     */
    public boolean collides(double px, double py, int width, int height) {
        // Compute the range of tiles the rectangle overlaps
        int leftCol = (int) (px / TILE_SIZE);
        int topRow = (int) (py / TILE_SIZE);
        int rightCol = (int) ((px + width - 1) / TILE_SIZE);
        int bottomRow = (int) ((py + height - 1) / TILE_SIZE);

        for (int r = topRow; r <= bottomRow; r++) {
            for (int c = leftCol; c <= rightCol; c++) {
                if (isWall(c, r)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Returns the raw boolean grid for A* pathfinding.
     * true = wall (blocked), false = open (walkable).
     *
     * @return 2D boolean array [row][col]
     */
    public boolean[][] getGrid() {
        // Return a deep copy to prevent external mutation
        boolean[][] copy = new boolean[rows][];
        for (int r = 0; r < rows; r++) {
            copy[r] = Arrays.copyOf(grid[r], cols);
        }
        return copy;
    }

    public int getRows() {
        return rows;
    }

    public int getCols() {
        return cols;
    }

    public int getTileSize() {
        return TILE_SIZE;
    }

    /**
     * Converts a pixel position to a grid cell.
     *
     * @return int[]{col, row}
     */
    public int[] pixelToGrid(double px, double py) {
        return new int[]{(int) (px / TILE_SIZE), (int) (py / TILE_SIZE)};
    }
}
