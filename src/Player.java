import java.awt.Rectangle;

/** The player ship, including power-up and invulnerability timers. */
public class Player {

    private int x;
    private int y;

    private final int width = 48;
    private final int height = 44;
    private final int speed = 8;

    private int rapidTimer = 0;
    private int tripleTimer = 0;
    private int shieldTimer = 0;
    private int invulnerableTimer = 0;

    private double speedMultiplier = 1.0;
    private double cooldownMultiplier = 1.0;

    public Player(int startX, int startY) {
        x = startX;
        y = startY;
    }

    public void reset() {
        x = 800 / 2 - width / 2;
        y = 520;
        rapidTimer = 0;
        tripleTimer = 0;
        shieldTimer = 0;
        invulnerableTimer = 0;
    }

    public void update() {
        rapidTimer = Math.max(0, rapidTimer - 16);
        tripleTimer = Math.max(0, tripleTimer - 16);
        shieldTimer = Math.max(0, shieldTimer - 16);
        invulnerableTimer = Math.max(0, invulnerableTimer - 16);
    }

    public void moveLeft() {
        if (x > 8) x -= getStep();
    }

    public void moveRight() {
        if (x + width < 792) x += getStep();
    }

    private int getStep() {
        return Math.max(1, (int) Math.round(speed * speedMultiplier));
    }

    public int getShootCooldown() {
        int base = isRapid() ? 85 : 190;
        return Math.max(45, (int) Math.round(base * cooldownMultiplier));
    }

    public void setSpeedMultiplier(double multiplier) {
        speedMultiplier = Math.max(0.5, Math.min(2.0, multiplier));
    }

    public void setCooldownMultiplier(double multiplier) {
        cooldownMultiplier = Math.max(0.4, Math.min(1.5, multiplier));
    }

    public boolean isRapid() {
        return rapidTimer > 0;
    }

    public boolean isTriple() {
        return tripleTimer > 0;
    }

    public boolean hasShield() {
        return shieldTimer > 0;
    }

    public boolean isInvulnerable() {
        return invulnerableTimer > 0;
    }

    public void grantRapid(int millis) {
        rapidTimer = Math.max(rapidTimer, millis);
    }

    public void grantTriple(int millis) {
        tripleTimer = Math.max(tripleTimer, millis);
    }

    public void grantShield(int millis) {
        shieldTimer = Math.max(shieldTimer, millis);
    }

    public void breakShield() {
        shieldTimer = 0;
    }

    public void setInvulnerable(int millis) {
        invulnerableTimer = Math.max(invulnerableTimer, millis);
    }

    public int getRapidTimer() {
        return rapidTimer;
    }

    public int getTripleTimer() {
        return tripleTimer;
    }

    public int getShieldTimer() {
        return shieldTimer;
    }

    public Rectangle getBounds() {
        return new Rectangle(x + 5, y + 4, width - 10, height - 8);
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public int getSpeed() {
        return speed;
    }
}
