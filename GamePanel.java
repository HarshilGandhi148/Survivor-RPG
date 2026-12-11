import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/**
 * GamePanel class
 * A class that extends JPanel
 * Constructor sets background color, initializes the sprite array, and starts an animation timer
 * Tracks keyboard input and calls each sprite's update method every frame
 *
 * @author Harshil Gandhi + Zoo Code
 * @version December 11, 2026
 */

class GamePanel extends JPanel {
    // A list that contains the sprites to be animated
    private final ArrayList<Sprite> sprites;
    // A set that tracks which keys are currently held down
    private final Set<Integer> keysDown;

    public GamePanel(Color color) {
        sprites = new ArrayList<>();
        keysDown = new HashSet<>();
        setFocusable(true);
        setBackground(color);

        // Track key presses and releases so sprites can respond to held keys
        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                keysDown.add(e.getKeyCode());
            }

            @Override
            public void keyReleased(KeyEvent e) {
                keysDown.remove(e.getKeyCode());
            }
        });

        // Sets a basic timer that updates sprites and calls repaint on a set interval (~60 FPS)
        new Timer(16, e -> {
            for (Sprite s : sprites) {
                s.update(getWidth(), getHeight(), keysDown);
            }
            repaint();
        }).start();
    }

    // Method to add sprites to the game panel
    public void addSprite(Sprite s) {
        this.sprites.add(s);
    }

    // Method that loops through all sprites and draws them every time repaint is called by the timer
    protected void paintComponent(Graphics g) {
        // This super call is required!
        super.paintComponent(g);
        // Loop through sprites and call draw on each
        for (Sprite s : sprites) {
            s.draw((Graphics2D) g, s.getX(), s.getY(), getWidth(), getHeight());
        }
    }

}

