import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** A collectable dropped by destroyed invaders. */
public class PowerUp {

    public static final int RAPID = 0;
    public static final int TRIPLE = 1;
    public static final int SHIELD = 2;
    public static final int LIFE = 3;

    private double x;
    private double y;

    private final int type;
    private final int size = 28;
    private double age = 0;

    public PowerUp(double x, double y, int type) {
        this.x = x;
        this.y = y;
        this.type = type;
    }

    public void update() {
        y += 2.0;
        age += 16;
    }

    public boolean isOffScreen() {
        return y > 620;
    }

    public int getType() {
        return type;
    }

    public Color getColor() {
        switch (type) {
            case RAPID:
                return new Color(80, 220, 255);
            case TRIPLE:
                return new Color(255, 210, 70);
            case SHIELD:
                return new Color(120, 255, 160);
            default:
                return new Color(255, 110, 170);
        }
    }

    public String getSymbol() {
        switch (type) {
            case RAPID:
                return "R";
            case TRIPLE:
                return "T";
            case SHIELD:
                return "S";
            default:
                return "+";
        }
    }

    public String getName() {
        switch (type) {
            case RAPID:
                return "RAPID FIRE";
            case TRIPLE:
                return "TRIPLE SHOT";
            case SHIELD:
                return "SHIELD";
            default:
                return "EXTRA LIFE";
        }
    }

    public void draw(Graphics2D g) {
        int ix = (int) x;
        int iy = (int) y;
        int pulse = (int) (5 + Math.sin(age / 180.0) * 4);
        Color color = getColor();

        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 55));
        g.fillOval(ix - pulse, iy - pulse, size + pulse * 2, size + pulse * 2);

        g.setColor(color);
        g.fillRoundRect(ix, iy, size, size, 8, 8);

        g.setColor(new Color(20, 24, 38, 180));
        g.fillRoundRect(ix + 3, iy + 3, size - 6, size - 6, 6, 6);

        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 17));
        int tx = ix + (size - g.getFontMetrics().stringWidth(getSymbol())) / 2;
        g.drawString(getSymbol(), tx, iy + 21);
    }

    public Rectangle getBounds() {
        return new Rectangle((int) x - 4, (int) y - 4, size + 8, size + 8);
    }
}
