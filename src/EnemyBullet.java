import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;

/**
 * A hostile projectile. Supports a velocity vector so the boss can fire aimed
 * shots and radial "drum beat" bursts as well as simple downward shots.
 */
public class EnemyBullet {

    private double x;
    private double y;
    private double vx;
    private double vy;

    private final int width = 10;
    private final int height = 10;

    private final Color color;

    public EnemyBullet(int x, int y) {
        this(x, y, 0, 4.5, new Color(255, 90, 60));
    }

    public EnemyBullet(double x, double y, double vx, double vy, Color color) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.color = color;
    }

    public void update() {
        x += vx;
        y += vy;
    }

    public void moveDown() {
        y += 4.5;
    }

    public boolean isOffScreen() {
        return y > 640 || y < -60 || x < -60 || x > 860;
    }

    public void draw(Graphics2D g) {
        int ix = (int) x;
        int iy = (int) y;

        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 55));
        g.fillOval(ix - 7, iy - 7, width + 14, height + 14);

        g.setColor(color);
        g.fillOval(ix - 2, iy - 2, width + 4, height + 4);

        g.setColor(new Color(255, 240, 210));
        g.fillOval(ix + 2, iy + 2, width - 4, height - 4);
    }

    public int getX() {
        return (int) x;
    }

    public int getY() {
        return (int) y;
    }

    public Rectangle getBounds() {
        return new Rectangle((int) x - 3, (int) y - 3, width + 6, height + 6);
    }
}
