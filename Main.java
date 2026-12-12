/*
 * Main class
 * Creates the SwingUtilities invoke later
 * Initializes the GamePanel object; the panel's loadLevel() builds
 * each level's sprites from the Levels configuration.
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 12, 2026
 */

import javax.swing.*;
import java.awt.*;

public class Main {

    // Main method for the program
    public static void main(String[] args) {
        createGUI();
    }

    /*
     * Declares the invokeLater()
     * Sets up the JFrame and GamePanel
     * Loads level 1 via panel.loadLevel(0)
     */
    private static void createGUI() {
        SwingUtilities.invokeLater(() -> {
            // Initialize JFrame
            JFrame frame = new JFrame("Survivor RPG");

            // Initialize GamePanel with the themed dark background
            GamePanel panel = new GamePanel(Color.decode("#0a0a14"));

            // Load level 1: builds tile grid, walls, player, coins, exit portal
            panel.loadLevel(0);

            // Set up the frame parameters and make visible
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            // 800x660: the extra 60px reserves a header strip for the HUD
            // so it never overlaps the 800x600 play field.
            // Size the panel (not the frame) so the title bar doesn't eat into
            // the play field, then pack the frame around it.
            panel.setPreferredSize(new Dimension(800, 660));
            frame.add(panel);
            frame.setResizable(false);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);

            // Give the panel keyboard focus so it receives arrow key events
            panel.requestFocusInWindow();
        });
    }
}
