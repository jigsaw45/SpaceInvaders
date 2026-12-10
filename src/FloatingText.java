import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;

/** Floating "+150 x3" style score text. */
public class FloatingText {

    private double x;
    private double y;

    private final String text;
    private final Color color;

    private int life = 900;
    private final int maxLife = 900;

    public FloatingText(double x, double y, String text, Color color) {
        this.x = x;
        this.y = y;
        this.text = text;
        this.color = color;
    }

    public void update() {
        y -= 0.65;
        life -= 16;
    }

    public boolean isDead() {
        return life <= 0;
    }

    public void draw(Graphics2D g) {
        float alpha = Math.max(0f, Math.min(1f, life / (float) maxLife));
        int a = (int) (alpha * 255);

        g.setFont(new Font("Arial", Font.BOLD, 15));
        FontMetrics fm = g.getFontMetrics();
        int tx = (int) x - fm.stringWidth(text) / 2;
        int ty = (int) y;

        g.setColor(new Color(0, 0, 0, a / 2));
        g.drawString(text, tx + 1, ty + 1);

        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), a));
        g.drawString(text, tx, ty);
    }
}
