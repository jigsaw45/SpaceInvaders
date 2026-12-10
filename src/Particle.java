import java.awt.Color;
import java.awt.Graphics2D;

/** A short-lived explosion spark. */
public class Particle {

    private double x;
    private double y;
    private double vx;
    private double vy;

    private int life;
    private final int maxLife;
    private final int size;

    private final Color color;

    public Particle(double x, double y, double vx, double vy, int life, int size, Color color) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.life = life;
        this.maxLife = life;
        this.size = size;
        this.color = color;
    }

    public void update() {
        x += vx;
        y += vy;
        vy += 0.06;
        vx *= 0.985;
        life--;
    }

    public boolean isDead() {
        return life <= 0;
    }

    public void draw(Graphics2D g) {
        float alpha = Math.max(0f, Math.min(1f, life / (float) maxLife));
        int a = (int) (alpha * 255);
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), a));
        g.fillOval((int) x, (int) y, size, size);
    }
}
