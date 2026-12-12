
/**
 * Levels class
 * Static factory holding the three level configurations.
 * Each level is harder than the last: enemies spawn more quickly,
 * hazards appear more often, and there are more coins to collect.
 *
 * All layouts are 20 columns x 15 rows (800px / 40 = 20, 600px / 40 = 15).
 * 1 = wall, 0 = open.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 12, 2026
 */

public class Levels {

    /** Total number of levels. */
    public static final int COUNT = 3;

    private static final LevelConfig[] LEVELS = { level1(), level2(), level3() };

    /**
     * Returns the LevelConfig for the given 0-based level index.
     *
     * @param index 0, 1, or 2
     * @return the level configuration
     */
    public static LevelConfig get(int index) {
        return LEVELS[index];
    }

    // ==================================================================
    // LEVEL 1 — "The Outer Halls"
    // 6 coins, slow enemies, few hazards, light wall layout.
    // Exit: top edge.
    // ==================================================================
    private static LevelConfig level1() {
        int[][] layout = {
            {1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1},
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1},
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1},
            {1,0,0,1,1,1,1,0,0,0,0,1,1,1,0,0,0,0,0,1},
            {1,0,0,1,0,0,1,0,0,0,0,0,0,1,0,0,0,0,0,1},
            {1,0,0,1,0,0,1,0,0,0,0,0,0,1,0,0,0,0,0,1},
            {1,0,0,1,1,1,1,0,0,0,0,1,1,1,0,0,0,0,0,1},
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1},
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1},
            {1,0,0,0,0,1,1,1,1,1,1,0,0,0,0,0,0,0,0,1},
            {1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,0,0,0,0,1},
            {1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,0,0,0,0,1},
            {1,0,0,0,0,1,1,1,1,1,1,0,0,0,0,0,0,0,0,1},
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1},
            {1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1},
        };

        int[][] coins = {
            {2, 1}, {6, 2}, {15, 3}, {3, 7}, {13, 8}, {16, 12}
        };

        return new LevelConfig(
            layout,
            300,   // enemy spawn interval (~5s at 60fps)
            60,    // first enemy delay (~1s)
            4,     // enemy speed px/frame
            300,   // hazard spawn interval (~5s)
            2,     // max enemies on screen
            coins,
            new int[]{9, 7},   // player start
            new int[]{17, 1},  // exit: top edge
            "The Outer Halls"
        );
    }
    // ==================================================================
    // LEVEL 2 — "The Pillared Vaults"
    // A great hall lined with pillars, open side wings, and four treasure
    // vaults in the corners, each entered through a 2-tile-wide doorway.
    // 8 coins, faster enemy spawns, more hazards.
    // Exit: right edge (east wing).
    // ==================================================================
    private static LevelConfig level2() {
        int[][] layout = {
            //0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9   (col)
            {1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1}, // 0
            {1,0,0,0,0,1,0,0,0,0,0,0,0,0,1,0,0,0,0,1}, // 1  NW vault | great hall | NE vault
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1}, // 2  vault doorways
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1}, // 3  vault doorways
            {1,1,1,1,1,1,0,0,0,0,0,0,0,0,1,1,1,1,1,1}, // 4
            {1,0,0,0,0,0,0,0,1,0,0,1,0,0,0,0,0,0,0,1}, // 5  pillars
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1}, // 6  west wing | hall | east wing
            {1,0,0,1,1,0,0,0,1,0,0,1,0,0,0,1,1,0,0,1}, // 7  pillars + wing statues
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1}, // 8
            {1,0,0,0,0,0,0,0,1,0,0,1,0,0,0,0,0,0,0,1}, // 9  pillars
            {1,1,1,1,1,1,0,0,0,0,0,0,0,0,1,1,1,1,1,1}, // 10
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1}, // 11 vault doorways
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1}, // 12 vault doorways
            {1,0,0,0,0,1,0,0,0,0,0,0,0,0,1,0,0,0,0,1}, // 13 SW vault | great hall | SE vault
            {1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1}, // 14
        };

        int[][] coins = {
            {2, 2}, {17, 2}, {2, 12}, {17, 12},  // one in each vault
            {9, 2}, {10, 12},                    // great hall, top and bottom
            {2, 6}, {17, 9}                      // west and east wings
        };

        return new LevelConfig(
            layout,
            240,   // enemy spawn interval (~4s)
            90,    // first enemy delay (~1.5s)
            4,     // enemy speed px/frame (below player speed 5 so enemies can be outrun)
            240,   // hazard spawn interval (~4s)
            3,     // max enemies on screen
            coins,
            new int[]{9, 7},   // player start: center of the great hall
            new int[]{18, 7},  // exit: right edge, east wing
            "The Pillared Vaults"
        );
    }

    // ==================================================================
    // LEVEL 3 — "The Castle Keep"
    // Three upper chambers, a long main hall across the middle, and three
    // lower rooms: barracks, the throne room, and the armory. Rooms connect
    // through 2-tile-wide doorways (the throne room's front entrance is 4 wide).
    // 10 coins, fast enemy spawns, frequent hazards.
    // Exit: bottom edge, behind the throne room.
    // ==================================================================
    private static LevelConfig level3() {
        int[][] layout = {
            //0 1 2 3 4 5 6 7 8 9 0 1 2 3 4 5 6 7 8 9   (col)
            {1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1}, // 0
            {1,0,0,0,0,0,1,0,0,0,0,0,0,0,1,0,0,0,0,1}, // 1  west chamber | great chamber | east chamber
            {1,0,0,0,0,0,1,0,0,0,0,0,0,0,1,0,0,0,0,1}, // 2
            {1,0,0,0,0,0,0,0,0,1,1,0,0,0,0,0,0,0,0,1}, // 3  doorways + central statue
            {1,0,0,0,0,0,0,0,0,1,1,0,0,0,0,0,0,0,0,1}, // 4
            {1,1,1,0,0,1,1,1,1,1,1,1,1,1,1,0,0,1,1,1}, // 5  doors down to the main hall
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1}, // 6  main hall
            {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1}, // 7  main hall
            {1,1,1,0,0,1,1,1,0,0,0,0,1,1,1,0,0,1,1,1}, // 8  doors to barracks, throne room, armory
            {1,0,0,0,0,0,0,1,0,0,0,0,1,0,0,0,0,0,0,1}, // 9
            {1,0,0,0,0,0,0,1,0,0,0,0,1,0,0,0,0,0,0,1}, // 10
            {1,0,0,1,1,0,0,0,0,0,0,0,0,0,0,1,1,0,0,1}, // 11 side doors into the throne room; tables
            {1,0,0,0,0,0,0,1,0,0,0,0,1,0,0,0,0,0,0,1}, // 12
            {1,0,0,0,0,0,0,1,0,0,0,0,1,0,0,0,0,0,0,1}, // 13 barracks | throne room | armory
            {1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1}, // 14
        };

        int[][] coins = {
            {4, 3}, {8, 1}, {12, 4}, {17, 2},    // upper chambers
            {1, 7}, {18, 6},                     // ends of the main hall
            {2, 12}, {10, 10},                   // barracks, throne room
            {17, 12}, {14, 10}                   // armory
        };

        return new LevelConfig(
            layout,
            180,   // enemy spawn interval (~3s)
            90,    // first enemy delay (~1.5s)
            4,     // enemy speed px/frame (below player speed 5 so enemies can be outrun)
            180,   // hazard spawn interval (~3s)
            4,     // max enemies on screen
            coins,
            new int[]{2, 2},   // player start: west chamber
            new int[]{9, 13},  // exit: bottom edge of the throne room
            "The Castle Keep"
        );
    }
}
