import java.awt.Rectangle;

/**
 * Tung Tung Tung Sahur, the drum-wielding final boss.
 *
 * He flies in from above, sweeps across the screen, fires aimed shots, spreads
 * and radial "drum beats", and enrages below 40% health. Every time he is
 * defeated the next one arrives with more health and a faster sweep.
 */
public class Boss {

    public static final String NAME = "TUNG TUNG TUNG SAHUR";

    private final int width = 190;
    private final int height = 190;

    private double x;
    private double y;

    private final int maxHealth;
    private int health;

    private final int level;
    private final double sweepSpeed;

    private boolean entering = true;
    private boolean enraged = false;

    private double age = 0;
    private double fireTimer = 0;
    private int direction;

    private int hitFlash = 0;

    public Boss(int level) {
        this.level = level;

        maxHealth = 45 + (level - 1) * 40;
        health = maxHealth;

        x = 400 - width / 2.0;
        y = -height;

        direction = Math.random() < 0.5 ? -1 : 1;
        sweepSpeed = 1.6 + level * 0.30;
    }

    public void update() {
        age += 16;
        fireTimer += 16;
        if (hitFlash > 0) hitFlash -= 16;

        if (entering) {
            y += 3.5;
            if (y >= 100) {
                y = 100;
                entering = false;
            }
            return;
        }

        x += direction * sweepSpeed * (enraged ? 1.65 : 1.0);

        if (x <= 8) {
            x = 8;
            direction = 1;
        }
        if (x + width >= 792) {
            x = 792 - width;
            direction = -1;
        }

        y = 100 + Math.sin(age / 620.0) * 12;
    }

    public boolean canFire() {
        int interval = enraged ? 720 : 1350;
        interval = Math.max(enraged ? 500 : 900, interval - level * 50);
        return !entering && fireTimer >= interval;
    }

    public void resetFireTimer() {
        fireTimer = 0;
    }

    public void damage(int amount) {
        if (entering) return;

        health -= amount;
        if (health < 0) health = 0;
        hitFlash = 110;

        if (!enraged && health <= maxHealth * 0.35) {
            enraged = true;
        }
    }

    public boolean isDead() {
        return health <= 0;
    }

    public boolean isEntering() {
        return entering;
    }

    public boolean isEnraged() {
        return enraged;
    }

    public boolean isFlashing() {
        return hitFlash > 0;
    }

    public int getLevel() {
        return level;
    }

    public int getHealth() {
        return health;
    }

    public int getMaxHealth() {
        return maxHealth;
    }

    public double getHealthRatio() {
        return maxHealth == 0 ? 0 : health / (double) maxHealth;
    }

    public double getCenterX() {
        return x + width / 2.0;
    }

    public double getCenterY() {
        return y + height / 2.0;
    }

    public double getMouthX() {
        return x + width / 2.0;
    }

    public double getMouthY() {
        return y + height * 0.72;
    }

    public int getX() {
        return (int) x;
    }

    public int getY() {
        return (int) y;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    /** Slightly forgiving hitbox: the PNG has transparent padding. */
    public Rectangle getBounds() {
        return new Rectangle((int) x + 28, (int) y + 26, width - 56, height - 46);
    }
}
