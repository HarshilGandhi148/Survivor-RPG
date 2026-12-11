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

    // Main method for the program
    public static void main(String[] args) {
        // Run the GUI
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
            JFrame frame = new JFrame("Sprite Example");

            // Initialize GamePanel to be a dark green
            GamePanel panel = new GamePanel(Color.decode("#2f7a30"));

            // Create a 40x40 white player square, starting near the center of the 800x600 frame
            panel.addSprite(new PlayerSprite(380, 280, 40, 5, Color.WHITE));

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
