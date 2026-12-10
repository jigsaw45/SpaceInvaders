import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import java.awt.Image;

public class SpaceInvaders {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Space Invaders \u2014 Tung Tung Tung Sahur Edition");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

            GamePanel panel = new GamePanel();
            frame.add(panel);
            frame.pack();
            frame.setResizable(false);
            frame.setLocationRelativeTo(null);

            Image icon = new Sprite("Tung-Tung-Tung-Sahur-Transparent-HQ.png").getImage();
            if (icon != null) {
                frame.setIconImage(icon);
            }

            frame.setVisible(true);
            panel.requestFocusInWindow();
        });
    }
}
