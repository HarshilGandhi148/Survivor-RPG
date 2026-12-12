/*
 * Main class
 * Creates the SwingUtilities invoke later
 * Initializes the GamePanel object and adds sprites
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 11, 2026
 */

import javax.swing.*;
import java.awt.*;

public class Main {

    // Level layout: 1 = wall, 0 = open
    // 20 columns x 15 rows (800px / 40 = 20, 600px / 40 = 15)
    private static final int[][] LEVEL = {
        {1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1}, // row 0  - top border
        {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1}, // row 1
        {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1}, // row 2
        {1,0,0,1,1,1,1,0,0,0,0,1,1,1,0,0,0,0,0,1}, // row 3  - some inner walls
        {1,0,0,1,0,0,1,0,0,0,0,0,0,1,0,0,0,0,0,1}, // row 4
        {1,0,0,1,0,0,1,0,0,0,0,0,0,1,0,0,0,0,0,1}, // row 5
        {1,0,0,1,1,1,1,0,0,0,0,1,1,1,0,0,0,0,0,1}, // row 6  - box structures
        {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1}, // row 7  - player starts here
        {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1}, // row 8
        {1,0,0,0,0,1,1,1,1,1,1,0,0,0,0,0,0,0,0,1}, // row 9  - horizontal wall
        {1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,0,0,0,0,1}, // row 10
        {1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,0,0,0,0,1}, // row 11
        {1,0,0,0,0,1,1,1,1,1,1,0,0,0,0,0,0,0,0,1}, // row 12
        {1,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1}, // row 13
        {1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1,1}, // row 14 - bottom border
    };

    // Main method for the program
    public static void main(String[] args) {
        createGUI();
    }

    /*
     * Declares the invokeLater()
     * Sets up the JFrame and GamePanel
     * Adds sprites to the GamePanel
     */
    private static void createGUI() {
        SwingUtilities.invokeLater(() -> {
            // Initialize JFrame
            JFrame frame = new JFrame("Survivor RPG");

            // Initialize GamePanel to be a dark green
            GamePanel panel = new GamePanel(Color.decode("#2f7a30"));

            // Create the tile grid from the level layout
            TileGrid tileGrid = new TileGrid(LEVEL);

            // Add walls (drawn first, behind the player)
            panel.addSprite(new WallSprite(tileGrid, Color.decode("#8B4513")));

            // Create a 40x40 white player square, starting near the center
            // Player at pixel (380, 280) = grid cell (9, 7) which is open
            PlayerSprite player = new PlayerSprite(380, 280, 40, 5, Color.WHITE, tileGrid);
            panel.addSprite(player);

            // Add coins — all exist from the start, placed at open grid cells.
            // 16px coin centered in a 40px tile: offset = (40-16)/2 = 12
            int coinSize = 16;
            int coinOffset = (40 - coinSize) / 2;
            // (col, row) pairs chosen from open cells, spread across the map
            int[][] coinCells = {
                {2, 1},    // top-left area
                {6, 2},    // upper middle-left
                {15, 3},   // upper right
                {3, 7},    // middle-left
                {13, 8},   // middle-right (open area)
                {16, 12},  // lower right
            };
            for (int[] cell : coinCells) {
                int px = cell[0] * 40 + coinOffset;
                int py = cell[1] * 40 + coinOffset;
                panel.addSprite(new CoinSprite(px, py, coinSize));
            }

            // Wire up game context so GamePanel can spawn enemies that chase the player
            panel.setGameContext(tileGrid, player);

            // Set up the frame parameters and make visible
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setSize(800, 600);
            frame.setLocationRelativeTo(null);
            frame.add(panel);
            frame.setVisible(true);

            // Give the panel keyboard focus so it receives arrow key events
            panel.requestFocusInWindow();
        });
    }
}
