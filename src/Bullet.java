import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/** A player projectile. vx lets the triple-shot power-up spread its bullets. */
public class Bullet {

    private double x;
    private double y;
    private final double vx;

    private final int width = 6;
    private final int height = 14;
    private final double speed = 15;

    public Bullet(int startX, int startY) {
        this(startX, startY, 0);
    }

    public Bullet(int startX, int startY, double vx) {
        this.x = startX;
        this.y = startY;
        this.vx = vx;
    }

    public void moveUp() {
        y -= speed;
        x += vx;
    }

    public boolean isOffScreen() {
        return y < -30 || x < -30 || x > 830;
    }

    public void draw(Graphics2D g) {
        int ix = (int) x;
        int iy = (int) y;

        g.setColor(new Color(0, 255, 255, 45));
        g.fillRoundRect(ix - 4, iy - 4, width + 8, height + 8, 10, 10);

        g.setColor(new Color(120, 245, 255));
        g.fillRoundRect(ix, iy, width, height, 6, 6);

        g.setColor(Color.WHITE);
        g.fillRoundRect(ix + 2, iy + 2, width - 4, height - 6, 4, 4);
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getX() {
        return (int) x;
    }

    public int getY() {
        return (int) y;
    }

    public Rectangle getBounds() {
        return new Rectangle((int) x, (int) y, width, height);
    }
}
