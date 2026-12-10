import java.awt.Rectangle;

/**
 * A descending invader. Three flavours keep the waves interesting:
 * grunts drift, divers weave, and tanks soak up several hits.
 */
public class Enemy {

    public static final int TYPE_GRUNT = 0;
    public static final int TYPE_DIVER = 1;
    public static final int TYPE_TANK = 2;

    private double x;
    private double y;

    private int width;
    private int height;

    private final int type;
    private int hp;
    private final int maxHp;
    private final int points;
    private final double speed;

    private double age = 0;
    private double driftDirection;
    private int flash = 0;

    private boolean alive = true;

    public Enemy(int startX, int startY) {
        this(startX, startY, TYPE_GRUNT);
    }

    public Enemy(int startX, int startY, int type) {
        this(startX, startY, type, 1.0);
    }

    public Enemy(int startX, int startY, int type, double speedScale) {
        this(startX, startY, type, speedScale, 1);
    }

    public Enemy(int startX, int startY, int type, double speedScale, int wave) {
        this.x = startX;
        this.y = startY;
        this.type = type;

        int tier = Math.max(1, wave);

        switch (type) {
            case TYPE_DIVER:
                width = 32;
                height = 42;
                hp = 1 + tier / 25;
                points = 150 + (hp - 1) * 40;
                speed = 2.0 * speedScale;
                break;
            case TYPE_TANK:
                width = 52;
                height = 60;
                hp = 4 + tier / 8;
                points = 350 + (hp - 4) * 60;
                speed = 0.95 * speedScale;
                break;
            default:
                width = 38;
                height = 50;
                hp = 1 + tier / 20;
                points = 100 + (hp - 1) * 40;
                speed = 1.35 * speedScale;
                break;
        }

        maxHp = hp;
        driftDirection = Math.random() < 0.5 ? -1 : 1;
    }

    public void update() {
        age += 16;
        if (flash > 0) flash -= 16;

        y += speed;

        if (type == TYPE_DIVER) {
            x += Math.sin(age / 220.0) * 2.6;
        } else {
            x += driftDirection * 0.35;
        }

        if (x < 8) {
            x = 8;
            driftDirection = 1;
        }
        if (x + width > 792) {
            x = 792 - width;
            driftDirection = -1;
        }
    }

    public void hit(int damage) {
        hp -= damage;
        flash = 110;
        if (hp <= 0) {
            hp = 0;
            alive = false;
        }
    }

    public boolean isFlashing() {
        return flash > 0;
    }

    public void setAlive(boolean state) {
        alive = state;
        if (!state) hp = 0;
    }

    public boolean isAlive() {
        return alive && hp > 0;
    }

    public int getType() {
        return type;
    }

    public int getPoints() {
        return points;
    }

    public int getMaxHp() {
        return maxHp;
    }

    public int getHp() {
        return hp;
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
