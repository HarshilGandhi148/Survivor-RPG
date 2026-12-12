import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * AStar class
 * Implements the A* pathfinding algorithm on a 2D tile grid.
 * Uses Manhattan distance as the heuristic and 4-directional movement.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 12, 2026
 */
public class AStar {

    /**
     * A node in the A* search.
     */
    private static class Node {
        final int col;
        final int row;
        final double gCost;
        final double hCost;
        final Node parent;

        Node(int col, int row, double gCost, double hCost, Node parent) {
            this.col = col;
            this.row = row;
            this.gCost = gCost;
            this.hCost = hCost;
            this.parent = parent;
        }

        double fCost() {
            return gCost + hCost;
        }
    }

    /**
     * Computes the shortest path from start to goal on the given grid using A*.
     *
     * @param grid  2D boolean array where true = wall (blocked), false = open
     * @param startCol start column
     * @param startRow start row
     * @param goalCol  goal column
     * @param goalRow  goal row
     * @return list of int[]{col, row} representing the path from start to goal
     *         (inclusive of both endpoints), or an empty list if no path exists.
     */
    public static List<int[]> findPath(boolean[][] grid,
                                       int startCol, int startRow,
                                       int goalCol, int goalRow) {
        int rows = grid.length;
        int cols = grid[0].length;

        // Validate start and goal
        if (startRow < 0 || startRow >= rows || startCol < 0 || startCol >= cols) {
            return new ArrayList<>();
        }
        if (goalRow < 0 || goalRow >= rows || goalCol < 0 || goalCol >= cols) {
            return new ArrayList<>();
        }
        if (grid[goalRow][goalCol]) {
            return new ArrayList<>(); // goal is a wall
        }
        if (grid[startRow][startCol]) {
            return new ArrayList<>(); // start is a wall
        }

        // If start == goal, return a single-cell path
        if (startCol == goalCol && startRow == goalRow) {
            List<int[]> path = new ArrayList<>();
            path.add(new int[]{startCol, startRow});
            return path;
        }

        // Open list (priority queue simulated with array for small grids)
        // For performance on small grids, use a simple list-based approach
        List<Node> openList = new ArrayList<>();
        Set<Long> closedSet = new HashSet<>();

        Node start = new Node(startCol, startRow, 0,
                manhattan(startCol, startRow, goalCol, goalRow), null);
        openList.add(start);

        // 4-directional movement
        final int[] DCOLS = {0, 0, 1, -1};
        final int[] DROWS = {-1, 1, 0, 0};

        while (!openList.isEmpty()) {
            // Find the node with the lowest fCost
            int bestIdx = 0;
            double bestF = openList.get(0).fCost();
            for (int i = 1; i < openList.size(); i++) {
                double f = openList.get(i).fCost();
                if (f < bestF) {
                    bestF = f;
                    bestIdx = i;
                }
            }
            Node current = openList.remove(bestIdx);

            long key = packKey(current.col, current.row, cols);
            if (closedSet.contains(key)) {
                continue;
            }
            closedSet.add(key);

            // Reached the goal?
            if (current.col == goalCol && current.row == goalRow) {
                return reconstructPath(current);
            }

            // Explore neighbors
            for (int d = 0; d < 4; d++) {
                int nc = current.col + DCOLS[d];
                int nr = current.row + DROWS[d];

                // Bounds check
                if (nr < 0 || nr >= rows || nc < 0 || nc >= cols) {
                    continue;
                }
                // Wall check
                if (grid[nr][nc]) {
                    continue;
                }
                // Already explored?
                long nKey = packKey(nc, nr, cols);
                if (closedSet.contains(nKey)) {
                    continue;
                }

                double newG = current.gCost + 1.0; // uniform cost per step
                double h = manhattan(nc, nr, goalCol, goalRow);
                Node neighbor = new Node(nc, nr, newG, h, current);
                openList.add(neighbor);
            }
        }

        // No path found
        return new ArrayList<>();
    }

    /**
     * Returns just the next cell to move to (the second cell in the path),
     * or null if the path is empty or the enemy is already at the goal.
     *
     * @param grid   the tile grid
     * @param col    current column
     * @param row    current row
     * @param goalCol target column
     * @param goalRow target row
     * @return int[]{nextCol, nextRow} or null if no valid next step
     */
    public static int[] nextStep(boolean[][] grid,
                                 int col, int row,
                                 int goalCol, int goalRow) {
        List<int[]> path = findPath(grid, col, row, goalCol, goalRow);
        if (path.size() >= 2) {
            return path.get(1); // second cell is the next step
        }
        return null;
    }

    /**
     * Manhattan distance heuristic.
     */
    private static int manhattan(int c1, int r1, int c2, int r2) {
        return Math.abs(c1 - c2) + Math.abs(r1 - r2);
    }

    /**
     * Packs a (col, row) coordinate into a single long for use in a HashSet.
     */
    private static long packKey(int col, int row, int cols) {
        return (long) row * cols + col;
    }

    /**
     * Reconstructs the path from the goal node back to the start.
     */
    private static List<int[]> reconstructPath(Node goal) {
        List<int[]> path = new ArrayList<>();
        Node node = goal;
        while (node != null) {
            path.add(new int[]{node.col, node.row});
            node = node.parent;
        }
        // Path is in reverse order (goal to start), so reverse it
        for (int i = 0; i < path.size() / 2; i++) {
            int[] temp = path.get(i);
            path.set(i, path.get(path.size() - 1 - i));
            path.set(path.size() - 1 - i, temp);
        }
        return path;
    }
}
