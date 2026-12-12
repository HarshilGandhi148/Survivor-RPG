/**
 * LevelConfig class
 * Immutable data holder for a single level's configuration.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 12, 2026
 */

public class LevelConfig {

    private final int[][] layout;          // 2D int array: 1 = wall, 0 = open
    private final int enemySpawnInterval;  // frames between enemy spawns
    private final int firstEnemyDelay;     // frames until first enemy
    private final int enemySpeed;          // px/frame
    private final int hazardSpawnInterval; // frames between hazard spawns
    private final int maxEnemies;          // max enemies on screen at once
    private final int[][] coinCells;       // (col, row) positions for coins
    private final int[] playerStart;       // (col, row) player start position
    private final int[] exitCell;          // (col, row) exit position (on edge)
    private final String levelName;        // display name for the level

    /**
     * Constructs a LevelConfig with all parameters for one level.
     *
     * @param layout            2D int array (1=wall, 0=open)
     * @param enemySpawnInterval frames between enemy spawns
     * @param firstEnemyDelay    frames until first enemy spawns
     * @param enemySpeed         enemy movement speed in px/frame
     * @param hazardSpawnInterval frames between hazard spawns
     * @param coinCells          (col, row) pairs for coin positions
     * @param playerStart        (col, row) for player start
     * @param exitCell           (col, row) for exit portal
     * @param levelName          display name
     */
    public LevelConfig(int[][] layout,
                       int enemySpawnInterval,
                       int firstEnemyDelay,
                       int enemySpeed,
                       int hazardSpawnInterval,
                       int maxEnemies,
                       int[][] coinCells,
                       int[] playerStart,
                       int[] exitCell,
                       String levelName) {
        this.layout = layout;
        this.enemySpawnInterval = enemySpawnInterval;
        this.firstEnemyDelay = firstEnemyDelay;
        this.enemySpeed = enemySpeed;
        this.hazardSpawnInterval = hazardSpawnInterval;
        this.maxEnemies = maxEnemies;
        this.coinCells = coinCells;
        this.playerStart = playerStart;
        this.exitCell = exitCell;
        this.levelName = levelName;
    }

    public int getMaxEnemies() {
        return maxEnemies;
    }

    public int[][] getLayout() {
        return layout;
    }

    public int getEnemySpawnInterval() {
        return enemySpawnInterval;
    }

    public int getFirstEnemyDelay() {
        return firstEnemyDelay;
    }

    public int getEnemySpeed() {
        return enemySpeed;
    }

    public int getHazardSpawnInterval() {
        return hazardSpawnInterval;
    }

    public int[][] getCoinCells() {
        return coinCells;
    }

    public int[] getPlayerStart() {
        return playerStart;
    }

    public int[] getExitCell() {
        return exitCell;
    }

    public String getLevelName() {
        return levelName;
    }

    public int getRows() {
        return layout.length;
    }

    public int getCols() {
        return layout[0].length;
    }
}
