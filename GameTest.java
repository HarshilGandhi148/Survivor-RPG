import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * GameTest class
 * JUnit tests for the game's logic. Each test builds what it needs and
 * calls the methods directly.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 12, 2026
 */

public class GameTest {

    // 1. Taking damage lowers the player's health by that amount
    @Test
    public void testPlayerDamageLowersHealth() {
        int[][] layout = {{0, 0}, {0, 0}};
        TileGrid grid = new TileGrid(layout);
        PlayerSprite player = new PlayerSprite(0, 0, 40, 5, Color.WHITE, grid);

        player.damage(30);

        assertEquals(70, player.getHealth());
        assertFalse(player.isDead());
    }

    // 2. Health never goes below 0, and the player is dead at 0
    @Test
    public void testPlayerHealthStopsAtZero() {
        int[][] layout = {{0, 0}, {0, 0}};
        TileGrid grid = new TileGrid(layout);
        PlayerSprite player = new PlayerSprite(0, 0, 40, 5, Color.WHITE, grid);

        player.damage(250);

        assertEquals(0, player.getHealth());
        assertTrue(player.isDead());
    }

    // 3. isWall reports walls, open cells, and treats outside the grid as a wall
    @Test
    public void testTileGridIsWall() {
        int[][] layout = {
            {1, 0},
            {0, 0}
        };
        TileGrid grid = new TileGrid(layout);

        assertTrue(grid.isWall(0, 0));   // wall
        assertFalse(grid.isWall(1, 0));  // open
        assertTrue(grid.isWall(-1, 0));  // off the left edge
        assertTrue(grid.isWall(0, 5));   // off the bottom edge
    }

    // 4. collides is true only when a rectangle overlaps a wall tile
    @Test
    public void testTileGridCollides() {
        int[][] layout = {
            {1, 0},
            {0, 0}
        };
        TileGrid grid = new TileGrid(layout);

        assertFalse(grid.collides(40, 40, 20, 20)); // fully inside the open cell (1, 1)
        assertTrue(grid.collides(30, 0, 20, 20));   // left edge pokes into the wall at (0, 0)
    }

    // 5. A coin starts uncollected and stays collected after collect()
    @Test
    public void testCoinCollect() {
        CoinSprite coin = new CoinSprite(100, 100, 20);

        assertFalse(coin.isCollected());
        coin.collect();
        assertTrue(coin.isCollected());
    }

    // 6. A stunned enemy stops being stunned after that many updates
    @Test
    public void testEnemyStunWearsOff() {
        int[][] layout = {{0, 0}, {0, 0}};
        TileGrid grid = new TileGrid(layout);
        PlayerSprite player = new PlayerSprite(0, 0, 40, 5, Color.WHITE, grid);
        EnemySprite enemy = new EnemySprite(40, 40, 40, 3, grid, player);

        enemy.stun(3);
        assertTrue(enemy.isStunned());

        enemy.update(80, 80, new HashSet<>());
        enemy.update(80, 80, new HashSet<>());
        assertTrue(enemy.isStunned()); // 1 frame of stun left

        enemy.update(80, 80, new HashSet<>());
        assertFalse(enemy.isStunned());
    }

    // 7. A hazard explodes after 40 updates (its countdown), not before
    @Test
    public void testHazardExplodesAfterCountdown() {
        HazardSprite hazard = new HazardSprite(100, 100, 24);

        for (int i = 0; i < 39; i++) {
            hazard.update(800, 600, new HashSet<>());
        }
        assertFalse(hazard.isExploded());

        hazard.update(800, 600, new HashSet<>());
        assertTrue(hazard.isExploded());
    }

    // These tests are based on my twist of having the enemies use A* pathfinding and then capping how many enemies can be spwaned.
    // 8. A* finds the shortest path around a wall
    @Test
    public void testAStarFindsShortestPathAroundWall() {
        // true = wall. The wall in the middle column forces the path through the bottom row.
        boolean[][] grid = {
            {false, true,  false},
            {false, true,  false},
            {false, false, false}
        };

        List<int[]> path = AStar.findPath(grid, 0, 0, 2, 0);

        // (0,0) -> (0,1) -> (0,2) -> (1,2) -> (2,2) -> (2,1) -> (2,0) = 7 cells
        assertEquals(7, path.size());
        assertEquals(0, path.get(0)[0]);               // starts at the start column
        assertEquals(0, path.get(0)[1]);               // and start row
        assertEquals(2, path.get(path.size() - 1)[0]); // ends at the goal column
        assertEquals(0, path.get(path.size() - 1)[1]); // and goal row
        for (int[] cell : path) {
            assertFalse(grid[cell[1]][cell[0]]);       // never steps on a wall
        }
    }

    // 9. A* returns no path when the goal is walled off
    @Test
    public void testAStarNoPathWhenBlocked() {
        // The goal at (2, 0) is boxed in by walls
        boolean[][] grid = {
            {false, true, false},
            {false, true, true},
            {false, false, false}
        };

        List<int[]> path = AStar.findPath(grid, 0, 0, 2, 0);
        int[] next = AStar.nextStep(grid, 0, 0, 2, 0);

        assertTrue(path.isEmpty());
        assertNull(next);
    }

    // 10. Each level caps how many enemies can be on screen, and the cap rises each level
    @Test
    public void testEnemyCapPerLevel() {
        assertEquals(2, Levels.get(0).getMaxEnemies());
        assertEquals(3, Levels.get(1).getMaxEnemies());
        assertEquals(4, Levels.get(2).getMaxEnemies());
    }
}
