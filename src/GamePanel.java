import javax.swing.JPanel;
import javax.swing.Timer;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

public class GamePanel extends JPanel implements ActionListener {

    private static final long serialVersionUID = 1L;

    public static final int WIDTH = 800;
    public static final int HEIGHT = 600;

    private enum State {
        MENU, PLAYING, PAUSED, GAME_OVER, SHOP, CARD_SELECT
    }

    private static class ScoreEntry {
        String name;
        int score;

        ScoreEntry(String name, int score) {
            this.name = name;
            this.score = score;
        }
    }

    private static class Star {
        double x;
        double y;
        double speed;
        int size;
        int alpha;

        Star(Random random) {
            x = random.nextInt(WIDTH);
            y = random.nextInt(HEIGHT);
            speed = 0.15 + random.nextDouble() * 1.2;
            size = random.nextInt(2) + 1;
            alpha = 55 + random.nextInt(160);
        }

        void update() {
            y += speed;
            if (y > HEIGHT) {
                y = 0;
                x = Math.random() * WIDTH;
            }
        }
    }

    private final Player player;
    private final Timer timer;
    private final Random random = new Random();

    private final List<Bullet> bullets = new ArrayList<>();
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<EnemyBullet> enemyBullets = new ArrayList<>();
    private final List<PowerUp> powerUps = new ArrayList<>();
    private final List<Particle> particles = new ArrayList<>();
    private final List<FloatingText> texts = new ArrayList<>();
    private final List<Star> stars = new ArrayList<>();
    private final List<ScoreEntry> leaderboard = new ArrayList<>();

    private State state = State.MENU;

    private boolean movingLeft;
    private boolean movingRight;
    private boolean shooting;

    private int score;
    private int highScore;
    private int lives;
    private int wave;
    private int combo;
    private int comboTimer;
    private int screenShake;
    private int flashTimer;
    private int menuBlink;

    private long elapsed;
    private long lastShot;

    private double spawnTimer;
    private double spawnInterval;

    private int toastTimer;
    private String toastText = "";
    private boolean newHighScore;

    private String playerName = "PLAYER";

    private final MetaProgress meta = new MetaProgress();
    private final Sprite[] shopIcons = new Sprite[MetaProgress.ITEM_COUNT];

    private int shopSelection;
    private int shopMessageTimer;
    private String shopMessage = "";

    private int bossesDefeated;
    private int coinsEarnedThisRun;
    private boolean plotArmorUsed;
    private boolean minuteOneShown;
    private boolean minuteThreeShown;
    private boolean minuteFiveShown;

    private double bossDamageCarry;
    private double bossDamageMultiplier = 1;
    private double coinMultiplier = 1;
    private double dropChanceBonus;

    private double baseSpeedMultiplier = 1;
    private double baseCooldownMultiplier = 1;
    private double runSpeedScale = 1;
    private double runCooldownScale = 1;

    // In-run leveling and upgrade cards.
    private final List<UpgradeCard> cardPool = UpgradeCard.POOL;
    private final int[] cardLevels = new int[UpgradeCard.POOL.size()];
    private final List<Integer> cardChoices = new ArrayList<>();
    private int cardSelection = 0;
    private int playerLevel = 1;
    private int xp = 0;
    private int xpToNext = 100;
    private int pendingLevelUps = 0;
    private boolean cardSpaceLocked = false;

    private double cardCooldownMultiplier = 1;
    private double cardSpeedMultiplier = 1;
    private double cardXpBonus = 0;
    private double cardCoinBonus = 0;
    private double cardDropBonus = 0;
    private double cardBossDamageBonus = 0;
    private int cardBulletDamage = 1;
    private int cardExtraShots = 0;
    private int cardPierce = 0;
    private int cardBonusMaxLives = 0;

    private Sprite backgroundSprite;
    private Sprite playerSprite;
    private Sprite enemySprite;
    private Sprite bossSprite;
    private Sprite shopkeeperSprite;
    private BufferedImage backgroundScaled;

    private Boss boss;
    private boolean bossActive;
    private int bossLevel;
    private int nextBossScore;
    private long nextBossTime;
    private int bossWarning;

    public GamePanel() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(Color.BLACK);
        setDoubleBuffered(true);

        loadSprites();
        loadLeaderboard();
        highScore = leaderboard.isEmpty() ? 0 : leaderboard.get(0).score;
        highScore = Math.max(highScore, meta.getBestScore());

        for (int i = 0; i < 90; i++) {
            stars.add(new Star(random));
        }

        player = new Player(WIDTH / 2 - 24, 520);

        timer = new Timer(16, this);
        timer.start();

        setFocusable(true);
        // Let Tab reach our KeyListener instead of being consumed by Swing focus traversal.
        setFocusTraversalKeysEnabled(false);
        requestFocusInWindow();

        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
            }
        });

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                handleKeyPressed(e.getKeyCode());
            }

            @Override
            public void keyReleased(KeyEvent e) {
                int key = e.getKeyCode();
                if (key == KeyEvent.VK_LEFT || key == KeyEvent.VK_A) movingLeft = false;
                if (key == KeyEvent.VK_RIGHT || key == KeyEvent.VK_D) movingRight = false;
                if (key == KeyEvent.VK_SPACE) {
                    shooting = false;
                    cardSpaceLocked = false;
                }
            }

            @Override
            public void keyTyped(KeyEvent e) {
                if (state != State.MENU) return;

                char c = e.getKeyChar();
                if (Character.isISOControl(c)) return;
                if (!(Character.isLetterOrDigit(c) || c == ' ')) return;
                if (playerName.length() >= 10) return;

                playerName = (playerName + c).toUpperCase();
            }
        });
    }

    private void loadSprites() {
        backgroundSprite = new Sprite("beautiful-shining-stars-night-sky.jpg");
        playerSprite = new Sprite("image-removebg-preview.png");
        enemySprite = new Sprite("download-removebg-preview.png");
        bossSprite = new Sprite("Tung-Tung-Tung-Sahur-Transparent-HQ.png");

        for (int i = 0; i < MetaProgress.ITEM_COUNT; i++) {
            File iconFile = new File(MetaProgress.iconPath(i));
            if (iconFile.isFile()) {
                shopIcons[i] = new Sprite(MetaProgress.iconPath(i));
            }
        }

        File shopkeeperFile = new File("memes/shopkeeper.png");
        if (shopkeeperFile.isFile()) {
            shopkeeperSprite = new Sprite("memes/shopkeeper.png");
        }

        if (backgroundSprite.isLoaded()) {
            backgroundScaled = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = backgroundScaled.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(backgroundSprite.getImage(), 0, 0, WIDTH, HEIGHT, null);
            g.dispose();
        }
    }

    private void handleKeyPressed(int key) {
        if (key == KeyEvent.VK_M && state != State.MENU) {
            Sound.toggle();
            showToast(Sound.isEnabled() ? "SOUND ON" : "SOUND OFF", 900);
            return;
        }

        if (state == State.SHOP) {
            handleShopKey(key);
            return;
        }

        if (state == State.CARD_SELECT) {
            handleCardSelectKey(key);
            return;
        }

        switch (state) {
            case MENU:
                if (key == KeyEvent.VK_ENTER) {
                    startGame();
                } else if (key == KeyEvent.VK_TAB) {
                    openShop();
                } else if (key == KeyEvent.VK_BACK_SPACE && playerName.length() > 0) {
                    playerName = playerName.substring(0, playerName.length() - 1);
                }
                break;

            case PLAYING:
                if (key == KeyEvent.VK_LEFT || key == KeyEvent.VK_A) movingLeft = true;
                if (key == KeyEvent.VK_RIGHT || key == KeyEvent.VK_D) movingRight = true;
                if (key == KeyEvent.VK_SPACE) shooting = true;
                if (key == KeyEvent.VK_P || key == KeyEvent.VK_ESCAPE) {
                    state = State.PAUSED;
                    movingLeft = false;
                    movingRight = false;
                    shooting = false;
                }
                break;

            case PAUSED:
                if (key == KeyEvent.VK_P || key == KeyEvent.VK_ESCAPE || key == KeyEvent.VK_ENTER) {
                    state = State.PLAYING;
                } else if (key == KeyEvent.VK_Q) {
                    state = State.MENU;
                    resetWorld();
                }
                break;

            case GAME_OVER:
                if (key == KeyEvent.VK_ENTER) {
                    state = State.MENU;
                } else if (key == KeyEvent.VK_R) {
                    startGame();
                } else if (key == KeyEvent.VK_TAB) {
                    openShop();
                }
                break;
        }
    }

    private void openShop() {
        state = State.SHOP;
        shopMessage = "";
        shopMessageTimer = 0;
        requestFocusInWindow();
    }

    private void handleShopKey(int key) {
        int last = MetaProgress.ITEM_COUNT - 1;

        if (key == KeyEvent.VK_UP || key == KeyEvent.VK_W) {
            shopSelection = shopSelection == 0 ? last : shopSelection - 1;
            shopMessageTimer = 0;
        } else if (key == KeyEvent.VK_DOWN || key == KeyEvent.VK_S) {
            shopSelection = shopSelection == last ? 0 : shopSelection + 1;
            shopMessageTimer = 0;
        } else if (key == KeyEvent.VK_ENTER) {
            int item = shopSelection;
            if (meta.isMaxed(item)) {
                shopMessage = "ALREADY MAXED";
                shopMessageTimer = 1600;
                Sound.enemyHit();
            } else if (meta.getCoins() < meta.getCost(item)) {
                shopMessage = "NOT ENOUGH MEME COINS";
                shopMessageTimer = 1600;
                Sound.enemyHit();
            } else {
                int cost = meta.getCost(item);
                if (meta.buy(item)) {
                    shopMessage = "BOUGHT " + MetaProgress.NAMES[item] + "  -" + cost;
                    shopMessageTimer = 2000;
                    Sound.powerUp();
                }
            }
        } else if (key == KeyEvent.VK_ESCAPE || key == KeyEvent.VK_TAB) {
            state = State.MENU;
        }
    }

    // ------------------------------------------------------------------
    // IN-RUN LEVELING / UPGRADE CARDS
    // ------------------------------------------------------------------

    private void handleCardSelectKey(int key) {
        if (cardChoices.isEmpty()) return;
        int last = cardChoices.size() - 1;

        if (key == KeyEvent.VK_LEFT || key == KeyEvent.VK_A) {
            cardSelection = cardSelection == 0 ? last : cardSelection - 1;
        } else if (key == KeyEvent.VK_RIGHT || key == KeyEvent.VK_D) {
            cardSelection = cardSelection == last ? 0 : cardSelection + 1;
        } else if (key == KeyEvent.VK_ENTER || key == KeyEvent.VK_SPACE) {
            if (key == KeyEvent.VK_SPACE && cardSpaceLocked) return;
            confirmCard(cardSelection);
        } else if (key == KeyEvent.VK_1 || key == KeyEvent.VK_NUMPAD1) {
            confirmCard(0);
        } else if (key == KeyEvent.VK_2 || key == KeyEvent.VK_NUMPAD2) {
            confirmCard(1);
        } else if (key == KeyEvent.VK_3 || key == KeyEvent.VK_NUMPAD3) {
            confirmCard(2);
        }
    }

    private void openCardSelection() {
        if (pendingLevelUps <= 0) return;

        if (!rollCardChoices()) {
            // Every card is maxed out: convert the level-up into a small bonus.
            lives = Math.min(getMaxLives(), lives + 1);
            score += 500;
            pendingLevelUps = 0;
            showToast("CARDS MAXED!  +1 LIFE  +500", 1800);
            state = State.PLAYING;
            requestFocusInWindow();
            return;
        }

        // If Space was held for auto-fire when the level-up opened, ignore its key-repeat
        // until the player releases it so a card isn't auto-confirmed.
        cardSpaceLocked = shooting;

        cardSelection = 0;
        movingLeft = false;
        movingRight = false;
        shooting = false;
        state = State.CARD_SELECT;
        Sound.powerUp();
        requestFocusInWindow();
    }

    /** Rolls up to three distinct, non-maxed cards weighted by rarity. */
    private boolean rollCardChoices() {
        cardChoices.clear();

        List<Integer> available = new ArrayList<>();
        for (int i = 0; i < cardPool.size(); i++) {
            if (cardLevels[i] < cardPool.get(i).maxLevel) {
                available.add(i);
            }
        }

        if (available.isEmpty()) return false;

        int picks = Math.min(3, available.size());
        while (cardChoices.size() < picks) {
            int totalWeight = 0;
            for (int index : available) {
                totalWeight += cardPool.get(index).weight();
            }

            int roll = random.nextInt(totalWeight);
            int chosenPos = 0;
            for (int k = 0; k < available.size(); k++) {
                roll -= cardPool.get(available.get(k)).weight();
                if (roll < 0) {
                    chosenPos = k;
                    break;
                }
            }

            cardChoices.add(available.remove(chosenPos));
        }

        return true;
    }

    private void confirmCard(int index) {
        if (state != State.CARD_SELECT || index < 0 || index >= cardChoices.size()) return;

        applyCard(cardChoices.get(index));
        Sound.powerUp();

        pendingLevelUps = Math.max(0, pendingLevelUps - 1);

        if (pendingLevelUps > 0) {
            openCardSelection();
        } else {
            cardChoices.clear();
            cardSelection = 0;
            movingLeft = false;
            movingRight = false;
            shooting = false;
            state = State.PLAYING;
            requestFocusInWindow();
        }
    }

    private void applyCard(int cardIndex) {
        UpgradeCard card = cardPool.get(cardIndex);
        int level = ++cardLevels[cardIndex];

        switch (card.effect) {
            case COOLDOWN:
                cardCooldownMultiplier *= card.base;
                applyRunScaling();
                break;

            case SPEED:
                cardSpeedMultiplier *= card.base;
                applyRunScaling();
                break;

            case DAMAGE:
                cardBulletDamage += (int) Math.round(card.base);
                break;

            case DROP:
                cardDropBonus += card.base;
                break;

            case XP:
                cardXpBonus += card.base;
                break;

            case COIN:
                cardCoinBonus += card.base;
                break;

            case MULTISHOT:
                cardExtraShots += (int) Math.round(card.base);
                break;

            case PIERCE:
                cardPierce += (int) Math.round(card.base);
                break;

            case MAX_LIFE:
                cardBonusMaxLives += (int) Math.round(card.base);
                lives = Math.min(getMaxLives(), lives + 1);
                break;

            case SHIELD: {
                lives = Math.min(getMaxLives(), lives + 1);
                double seconds = card.base + card.per * (level - 1);
                player.grantShield((int) Math.round(seconds * 1000));
                break;
            }

            case BOSS_DAMAGE:
                cardBossDamageBonus += card.base;
                break;

            case OVERDRIVE:
                cardCooldownMultiplier *= card.base;
                cardBulletDamage += 1;
                applyRunScaling();
                break;

            case FURY:
                cardBossDamageBonus += card.base;
                cardDropBonus += card.per;
                break;
        }
    }

    private void gainXp(int amount) {
        if (amount <= 0) return;

        xp += (int) Math.round(amount * (1 + cardXpBonus));

        while (xp >= xpToNext) {
            xp -= xpToNext;
            playerLevel++;
            pendingLevelUps++;
            xpToNext = 100 + (playerLevel - 1) * 70;
        }
    }

    // ------------------------------------------------------------------
    // GAME FLOW
    // ------------------------------------------------------------------

    private void startGame() {
        resetWorld();
        playerName = playerName.trim().isEmpty() ? "PLAYER" : playerName.trim();

        player.setSpeedMultiplier(meta.getMoveSpeedMultiplier());
        player.setCooldownMultiplier(meta.getFireCooldownMultiplier());

        baseSpeedMultiplier = meta.getMoveSpeedMultiplier();
        baseCooldownMultiplier = meta.getFireCooldownMultiplier();
        runSpeedScale = 1;
        runCooldownScale = 1;
        applyRunScaling();

        lives = meta.getStartingLives();
        player.grantShield(meta.getStartingShieldMillis());

        bossDamageMultiplier = meta.getBossDamageMultiplier();
        coinMultiplier = meta.getCoinMultiplier();
        dropChanceBonus = meta.getDropChanceBonus();

        movingLeft = false;
        movingRight = false;
        shooting = false;
        state = State.PLAYING;

        if (meta.startsWithPowerUp()) {
            int type = random.nextInt(3);
            applyPowerUp(new PowerUp(player.getX(), player.getY(), type));
            showToast("LUCKY LOADOUT: " + new PowerUp(0, 0, type).getName(), 1800);
        } else {
            showToast("WAVE 1", 1400);
        }

        Sound.wave();
        requestFocusInWindow();
    }

    private void resetWorld() {
        bullets.clear();
        enemies.clear();
        enemyBullets.clear();
        powerUps.clear();
        particles.clear();
        texts.clear();

        player.reset();

        boss = null;
        bossActive = false;
        bossLevel = 0;
        bossWarning = 0;
        nextBossScore = 4000;
        nextBossTime = 60000;

        score = 0;
        lives = 4;
        wave = 1;
        combo = 0;
        comboTimer = 0;
        elapsed = 0;
        screenShake = 0;
        flashTimer = 0;
        lastShot = 0;
        spawnTimer = 1800;
        spawnInterval = 2200;
        toastTimer = 0;
        newHighScore = false;

        bossesDefeated = 0;
        coinsEarnedThisRun = 0;
        plotArmorUsed = false;
        bossDamageCarry = 0;
        bossDamageMultiplier = 1;
        coinMultiplier = 1;
        dropChanceBonus = 0;
        baseSpeedMultiplier = 1;
        baseCooldownMultiplier = 1;
        runSpeedScale = 1;
        runCooldownScale = 1;
        minuteOneShown = false;
        minuteThreeShown = false;
        minuteFiveShown = false;

        playerLevel = 1;
        xp = 0;
        xpToNext = 100;
        pendingLevelUps = 0;
        cardSpaceLocked = false;
        cardSelection = 0;
        cardChoices.clear();
        for (int i = 0; i < cardLevels.length; i++) {
            cardLevels[i] = 0;
        }
        cardCooldownMultiplier = 1;
        cardSpeedMultiplier = 1;
        cardXpBonus = 0;
        cardCoinBonus = 0;
        cardDropBonus = 0;
        cardBossDamageBonus = 0;
        cardBulletDamage = 1;
        cardExtraShots = 0;
        cardPierce = 0;
        cardBonusMaxLives = 0;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        update();
        repaint();
    }

    private void update() {
        menuBlink += 16;
        if (shopMessageTimer > 0) shopMessageTimer -= 16;

        if (toastTimer > 0) toastTimer -= 16;
        if (flashTimer > 0) flashTimer -= 16;
        if (screenShake > 0) screenShake = Math.max(0, screenShake - 1);

        for (Star star : stars) {
            star.update();
        }

        updateEffects();

        if (state == State.MENU || state == State.GAME_OVER
                || state == State.PAUSED || state == State.SHOP
                || state == State.CARD_SELECT) {
            return;
        }

        elapsed += 16;
        checkRunMilestones();

        player.update();

        if (movingLeft) player.moveLeft();
        if (movingRight) player.moveRight();

        handleShooting();
        updateBullets();
        updateEnemies();
        updateEnemyBullets();
        updatePowerUps();
        updateBoss();
        updateSpawner();
        updateBossTrigger();
        updateCombo();
        updateWave();

        if (pendingLevelUps > 0 && state == State.PLAYING) {
            openCardSelection();
        }
    }

    private void checkRunMilestones() {
        if (!minuteOneShown && elapsed >= 60000) {
            minuteOneShown = true;
            lives = Math.min(getMaxLives(), lives + 1);
            showToast("1 MINUTE  +20 COINS  +1 LIFE", 2400);
            Sound.wave();
        }
        if (!minuteThreeShown && elapsed >= 180000) {
            minuteThreeShown = true;
            lives = Math.min(getMaxLives(), lives + 1);
            showToast("3 MINUTES  +50 COINS  +1 LIFE", 2400);
            Sound.wave();
        }
        if (!minuteFiveShown && elapsed >= 300000) {
            minuteFiveShown = true;
            lives = Math.min(getMaxLives(), lives + 1);
            showToast("5 MINUTE SURVIVOR  +100 COINS  +1 LIFE", 2800);
            Sound.bossDefeat();
        }
    }

    private void handleShooting() {
        if (shooting && elapsed - lastShot >= player.getShootCooldown()) {
            firePlayerShot();
            lastShot = elapsed;
        }
    }

    private void firePlayerShot() {
        int startX = player.getX() + player.getWidth() / 2 - 3;
        int startY = player.getY() - 12;

        bullets.add(new Bullet(startX, startY, 0, cardPierce));

        int sideShots = cardExtraShots + (player.isTriple() ? 1 : 0);
        for (int i = 1; i <= sideShots; i++) {
            double vx = 3.4 * i;
            bullets.add(new Bullet(startX, startY + 4, -vx, cardPierce));
            bullets.add(new Bullet(startX, startY + 4, vx, cardPierce));
        }

        Sound.shoot();
    }

    private void updateCombo() {
        if (comboTimer > 0) {
            comboTimer -= 16;
            if (comboTimer <= 0) {
                combo = 0;
            }
        }
    }

    private int getMultiplier() {
        return 1 + Math.min(combo, 20) / 5;
    }

    private int getMaxLives() {
        return 4 + meta.getLevel(MetaProgress.GIGACHAD_HULL) + cardBonusMaxLives;
    }

    private void updateWave() {
        int newWave = 1 + (int) (elapsed / 20000);
        if (newWave != wave) {
            wave = newWave;
            runCooldownScale = Math.max(0.55, runCooldownScale * 0.985);
            applyRunScaling();
            showToast("WAVE " + wave, 1300);
            Sound.wave();
        }
    }

    private void applyRunScaling() {
        player.setSpeedMultiplier(baseSpeedMultiplier * runSpeedScale * cardSpeedMultiplier);
        player.setCooldownMultiplier(baseCooldownMultiplier * runCooldownScale * cardCooldownMultiplier);
    }

    // ------------------------------------------------------------------
    // PLAYER BULLETS
    // ------------------------------------------------------------------

    private void updateBullets() {
        for (int i = bullets.size() - 1; i >= 0; i--) {
            Bullet bullet = bullets.get(i);
            bullet.moveUp();

            if (bullet.isOffScreen()) {
                bullets.remove(i);
                continue;
            }

            if (hitEnemy(bullet)) {
                if (bullet.getPierceLeft() > 0) {
                    bullet.consumePierce();
                } else {
                    bullets.remove(i);
                }
                continue;
            }

            if (boss != null && !boss.isEntering()
                    && bullet.canHit(boss)
                    && bullet.getBounds().intersects(boss.getBounds())) {

                bullet.markHit(boss);

                bossDamageCarry += bossDamageMultiplier
                        * (1 + cardBossDamageBonus) * cardBulletDamage;
                int damage = (int) bossDamageCarry;
                bossDamageCarry -= damage;
                if (damage > 0) {
                    boss.damage(damage);
                }

                spawnSparks(bullet.getX(), bullet.getY(), 5,
                        new Color(255, 180, 80), 3);
                Sound.bossHit();

                if (boss.isDead()) {
                    defeatBoss();
                }

                if (bullet.getPierceLeft() > 0) {
                    bullet.consumePierce();
                } else {
                    bullets.remove(i);
                }
            }
        }
    }

    private boolean hitEnemy(Bullet bullet) {
        for (Enemy enemy : enemies) {
            if (!enemy.isAlive()) continue;
            if (!bullet.canHit(enemy)) continue;
            if (!bullet.getBounds().intersects(enemy.getBounds())) continue;

            bullet.markHit(enemy);
            enemy.hit(cardBulletDamage);
            spawnSparks(bullet.getX(), bullet.getY(), 4,
                    new Color(120, 240, 255), 2.5);

            if (enemy.isAlive()) {
                Sound.enemyHit();
            } else {
                onEnemyKilled(enemy);
            }

            return true;
        }

        return false;
    }

    private void onEnemyKilled(Enemy enemy) {
        combo++;
        comboTimer = 2600;
        int multiplier = getMultiplier();
        int gained = enemy.getPoints() * multiplier;
        score += gained;

        int xpGain = enemy.getType() == Enemy.TYPE_TANK ? 40
                : enemy.getType() == Enemy.TYPE_DIVER ? 22 : 14;
        gainXp(xpGain);

        double cx = enemy.getX() + enemy.getWidth() / 2.0;
        double cy = enemy.getY() + enemy.getHeight() / 2.0;

        texts.add(new FloatingText(cx, enemy.getY(),
                "+" + gained + (multiplier > 1 ? "  x" + multiplier : ""),
                multiplier > 1 ? new Color(255, 220, 90) : Color.WHITE));

        spawnExplosion(cx, cy, enemy.getType() == Enemy.TYPE_TANK ? 28 : 16);

        Sound.explosion();
        screenShake = Math.max(screenShake, enemy.getType() == Enemy.TYPE_TANK ? 7 : 3);

        double dropChance = (elapsed < 30000 ? 0.18 : 0.14) + dropChanceBonus + cardDropBonus;
        if (random.nextDouble() < dropChance) {
            powerUps.add(new PowerUp(cx, cy, randomPowerUpType()));
        }
    }

    // ------------------------------------------------------------------
    // ENEMIES
    // ------------------------------------------------------------------

    private void updateEnemies() {
        for (int i = enemies.size() - 1; i >= 0; i--) {
            Enemy enemy = enemies.get(i);

            if (!enemy.isAlive()) {
                enemies.remove(i);
                continue;
            }

            if (enemy.getY() > HEIGHT) {
                enemies.remove(i);
                damagePlayer();
                continue;
            }

            enemy.update();

            if (enemy.getY() > HEIGHT) {
                enemies.remove(i);
                damagePlayer();
                continue;
            }

            if (enemy.getBounds().intersects(player.getBounds())) {
                enemies.remove(i);
                damagePlayer();
                continue;
            }

            double shootChance = 0;

            // No enemy fire during the opening seconds, then ramp in gradually.
            if (elapsed > 10000) {
                switch (enemy.getType()) {
                    case Enemy.TYPE_TANK:
                        shootChance = Math.min(0.0040, 0.0018 + wave * 0.00008);
                        break;
                    case Enemy.TYPE_DIVER:
                        if (wave >= 4) {
                            shootChance = Math.min(0.0018, 0.0006 + wave * 0.00005);
                        }
                        break;
                    default:
                        if (wave >= 3) {
                            shootChance = Math.min(0.0012, 0.0003 + wave * 0.00004);
                        }
                        break;
                }
            }

            if (random.nextDouble() < shootChance) {
                enemyBullets.add(new EnemyBullet(
                        enemy.getX() + enemy.getWidth() / 2.0,
                        enemy.getY() + enemy.getHeight(),
                        0, 4.0 + Math.min(1.8, wave * 0.06),
                        new Color(255, 110, 70)));
            }
        }
    }

    private void spawnEnemy() {
        int type = Enemy.TYPE_GRUNT;
        double roll = random.nextDouble();

        double diverChance = 0.22 + Math.min(0.10, wave * 0.005);
        double tankChance = 0.15 + Math.min(0.15, wave * 0.01);

        if (wave >= 3 && roll < diverChance) {
            type = Enemy.TYPE_DIVER;
        } else if (wave >= 5 && roll > 1.0 - tankChance) {
            type = Enemy.TYPE_TANK;
        }

        int x = 20 + random.nextInt(WIDTH - 90);
        double speedScale = 1.0 + Math.min(0.6, (wave - 1) * 0.02);
        enemies.add(new Enemy(x, -60, type, speedScale, wave));
    }

    private void updateSpawner() {
        spawnTimer -= 16;
        if (spawnTimer > 0) return;

        int count = 1 + Math.min(2, wave / 5);
        if (wave >= 8 && random.nextDouble() < 0.30) {
            count++;
        }
        if (wave >= 14 && random.nextDouble() < 0.25) {
            count++;
        }

        for (int i = 0; i < count; i++) {
            spawnEnemy();
        }

        spawnInterval = Math.max(420, 2200 - wave * 70);
        if (bossActive) {
            spawnInterval *= 2.0;
        }

        spawnTimer = spawnInterval + random.nextInt(350);
    }

    private void updateEnemyBullets() {
        for (int i = enemyBullets.size() - 1; i >= 0; i--) {
            if (i >= enemyBullets.size()) continue;

            EnemyBullet bullet = enemyBullets.get(i);
            bullet.update();

            if (bullet.isOffScreen()) {
                enemyBullets.remove(i);
                continue;
            }

            if (bullet.getBounds().intersects(player.getBounds())) {
                enemyBullets.remove(i);
                damagePlayer();
            }
        }
    }

    // ------------------------------------------------------------------
    // POWER-UPS
    // ------------------------------------------------------------------

    private int randomPowerUpType() {
        double roll = random.nextDouble();
        if (roll < 0.35) return PowerUp.RAPID;
        if (roll < 0.65) return PowerUp.TRIPLE;
        if (roll < 0.90) return PowerUp.SHIELD;
        return PowerUp.LIFE;
    }

    private void updatePowerUps() {
        for (int i = powerUps.size() - 1; i >= 0; i--) {
            PowerUp powerUp = powerUps.get(i);
            powerUp.update();

            if (powerUp.isOffScreen()) {
                powerUps.remove(i);
                continue;
            }

            if (!powerUp.getBounds().intersects(player.getBounds())) continue;

            powerUps.remove(i);
            applyPowerUp(powerUp);
        }
    }

    private void applyPowerUp(PowerUp powerUp) {
        String message;

        switch (powerUp.getType()) {
            case PowerUp.RAPID:
                player.grantRapid(8000);
                message = "RAPID FIRE!";
                break;
            case PowerUp.TRIPLE:
                player.grantTriple(8000);
                message = "TRIPLE SHOT!";
                break;
            case PowerUp.SHIELD:
                player.grantShield(12000);
                message = "SHIELD ONLINE!";
                break;
            default:
                if (lives < getMaxLives()) {
                    lives++;
                    message = "EXTRA LIFE!";
                } else {
                    score += 500;
                    message = "+500";
                }
                break;
        }

        showToast(message, 1200);
        Sound.powerUp();
        spawnSparks(player.getX() + player.getWidth() / 2.0,
                player.getY(), 12, powerUp.getColor(), 3.5);
    }

    // ------------------------------------------------------------------
    // BOSS
    // ------------------------------------------------------------------

    private void updateBossTrigger() {
        if (bossActive) return;

        if (bossWarning > 0) {
            bossWarning -= 16;
            if (bossWarning <= 0) {
                spawnBoss();
            }
            return;
        }

        if (score >= nextBossScore || elapsed >= nextBossTime) {
            bossWarning = 2600;
            enemyBullets.clear();
            screenShake = 12;
            Sound.bossWarn();
        }
    }

    private void spawnBoss() {
        bossLevel++;
        boss = new Boss(bossLevel);
        bossActive = true;
        bossWarning = 0;

        for (Enemy enemy : enemies) {
            spawnExplosion(enemy.getX() + enemy.getWidth() / 2.0,
                    enemy.getY() + enemy.getHeight() / 2.0, 10);
        }
        enemies.clear();
        enemyBullets.clear();

        showToast("TUNG TUNG TUNG SAHUR", 2600);
        Sound.bossWarn();
        screenShake = 18;
    }

    private void updateBoss() {
        if (boss == null) return;

        boss.update();

        if (boss.isEntering()) return;

        if (boss.canFire()) {
            boss.resetFireTimer();
            fireBossPattern();
        }

        if (boss.getBounds().intersects(player.getBounds())) {
            damagePlayer();
        }
    }

    private void fireBossPattern() {
        double mx = boss.getMouthX();
        double my = boss.getMouthY();

        int pattern = random.nextInt(3);

        if (pattern == 0) {
            // Aimed shot at the player.
            double dx = player.getX() + player.getWidth() / 2.0 - mx;
            double dy = player.getY() + player.getHeight() / 2.0 - my;
            double distance = Math.max(1, Math.hypot(dx, dy));
            double speed = (boss.isEnraged() ? 5.8 : 4.8) + boss.getLevel() * 0.15;

            enemyBullets.add(new EnemyBullet(mx, my,
                    dx / distance * speed, dy / distance * speed,
                    new Color(255, 90, 50)));

        } else if (pattern == 1) {
            // Three-way spread.
            double speed = (boss.isEnraged() ? 5.2 : 4.3) + boss.getLevel() * 0.12;
            for (int i = -1; i <= 1; i++) {
                double angle = Math.toRadians(90 + i * 24);
                enemyBullets.add(new EnemyBullet(mx, my,
                        Math.cos(angle) * speed, Math.sin(angle) * speed,
                        new Color(255, 150, 60)));
            }
        } else {
            // Drum-beat radial burst across the lower half.
            int count = (boss.isEnraged() ? 10 : 7) + Math.min(4, boss.getLevel() / 2);
            double speed = (boss.isEnraged() ? 4.5 : 3.7) + boss.getLevel() * 0.12;

            for (int i = 0; i < count; i++) {
                double angle = Math.toRadians(25 + (130.0 / (count - 1)) * i);
                enemyBullets.add(new EnemyBullet(mx, my,
                        Math.cos(angle) * speed, Math.sin(angle) * speed,
                        new Color(255, 200, 70)));
            }
        }

        Sound.bossShoot();
    }

    private void defeatBoss() {
        if (boss == null) return;

        double cx = boss.getCenterX();
        double cy = boss.getCenterY();

        int bonus = 5000 + bossLevel * 2500;
        score += bonus;

        int xpGain = 200 + bossLevel * 60;
        gainXp(xpGain);

        texts.add(new FloatingText(cx, cy, "+" + bonus, new Color(255, 215, 0)));
        texts.add(new FloatingText(cx, cy - 20, "+" + xpGain + " XP",
                new Color(120, 220, 255)));
        spawnBossExplosion(cx, cy);

        Sound.bossDefeat();
        screenShake = 40;
        flashTimer = 280;

        showToast("TUNG TUNG DEFEATED!  +" + bonus, 3000);

        boss = null;
        bossActive = false;
        bossesDefeated++;
        bossDamageCarry = 0;

        runCooldownScale = Math.max(0.55, runCooldownScale * 0.96);
        runSpeedScale = Math.min(1.2, runSpeedScale * 1.02);
        applyRunScaling();

        nextBossScore = score + 2500 + bossLevel * 1000;
        nextBossTime = elapsed + Math.max(35000, 55000 - bossLevel * 3000);

        if (lives < getMaxLives()) lives++;

        for (int i = 0; i < 3; i++) {
            powerUps.add(new PowerUp(180 + i * 220,
                    150 + random.nextInt(80), randomPowerUpType()));
        }
    }

    // ------------------------------------------------------------------
    // DAMAGE / GAME OVER
    // ------------------------------------------------------------------

    private void damagePlayer() {
        if (state != State.PLAYING || player.isInvulnerable()) return;

        if (player.hasShield()) {
            player.breakShield();
            player.setInvulnerable(900);
            spawnSparks(player.getX() + player.getWidth() / 2.0,
                    player.getY() + player.getHeight() / 2.0,
                    18, new Color(120, 255, 180), 4);
            showToast("SHIELD BROKEN", 900);
            Sound.shieldBreak();
            screenShake = 8;
            return;
        }

        lives--;
        combo = 0;
        comboTimer = 0;
        player.setInvulnerable(1800);
        screenShake = 18;
        flashTimer = 120;

        spawnExplosion(player.getX() + player.getWidth() / 2.0,
                player.getY() + player.getHeight() / 2.0, 22);
        Sound.playerHit();

        if (lives <= 0) {
            if (meta.hasPlotArmor() && !plotArmorUsed) {
                plotArmorUsed = true;
                lives = 2;
                player.setInvulnerable(3000);
                enemyBullets.clear();
                screenShake = 30;
                flashTimer = 200;
                showToast("PLOT ARMOR!  SECOND CHANCE", 2600);
                Sound.bossDefeat();
            } else {
                endGame();
            }
        }
    }

    private void endGame() {
        state = State.GAME_OVER;
        toastTimer = 0;
        bossWarning = 0;
        Sound.gameOver();
        awardRunCoins();
        submitScore();
    }

    private void awardRunCoins() {
        int minutes = (int) (elapsed / 60000);
        int base = score / 100 + bossesDefeated * 20 + minutes * 15;

        if (elapsed >= 60000) base += 20;
        if (elapsed >= 180000) base += 50;
        if (elapsed >= 300000) base += 100;

        base = Math.max(10, base);
        coinsEarnedThisRun = (int) Math.round(base * coinMultiplier * (1 + cardCoinBonus));
        meta.addCoins(coinsEarnedThisRun);
        meta.recordRun(score, (int) (elapsed / 1000));
    }

    private void submitScore() {
        leaderboard.add(new ScoreEntry(playerName, score));
        leaderboard.sort(Comparator.comparingInt((ScoreEntry entry) -> entry.score).reversed());

        while (leaderboard.size() > 8) {
            leaderboard.remove(leaderboard.size() - 1);
        }

        highScore = leaderboard.isEmpty() ? score : leaderboard.get(0).score;
        highScore = Math.max(highScore, meta.getBestScore());
        newHighScore = !leaderboard.isEmpty()
                && leaderboard.get(0).score == score
                && leaderboard.get(0).name.equals(playerName);

        saveLeaderboard();
    }

    // ------------------------------------------------------------------
    // EFFECTS
    // ------------------------------------------------------------------

    private void spawnSparks(double x, double y, int count, Color color, double speed) {
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double force = 0.8 + random.nextDouble() * speed;
            particles.add(new Particle(x, y,
                    Math.cos(angle) * force, Math.sin(angle) * force,
                    280 + random.nextInt(260), 2 + random.nextInt(3), color));
        }
    }

    private void spawnExplosion(double x, double y, int count) {
        Color[] palette = {
                new Color(255, 210, 80),
                new Color(255, 140, 50),
                new Color(255, 90, 40),
                new Color(255, 245, 210)
        };

        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double force = 1 + random.nextDouble() * 4.5;
            particles.add(new Particle(x, y,
                    Math.cos(angle) * force, Math.sin(angle) * force,
                    350 + random.nextInt(450), 2 + random.nextInt(4),
                    palette[random.nextInt(palette.length)]));
        }
    }

    private void spawnBossExplosion(double x, double y) {
        for (int i = 0; i < 90; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            double force = 1.5 + random.nextDouble() * 8;
            particles.add(new Particle(x, y,
                    Math.cos(angle) * force, Math.sin(angle) * force,
                    500 + random.nextInt(700), 3 + random.nextInt(5),
                    random.nextBoolean() ? new Color(255, 160, 50)
                            : new Color(255, 230, 120)));
        }
    }

    private void updateEffects() {
        for (int i = particles.size() - 1; i >= 0; i--) {
            Particle particle = particles.get(i);
            particle.update();
            if (particle.isDead()) particles.remove(i);
        }

        for (int i = texts.size() - 1; i >= 0; i--) {
            FloatingText text = texts.get(i);
            text.update();
            if (text.isDead()) texts.remove(i);
        }
    }

    private void showToast(String message, int millis) {
        toastText = message;
        toastTimer = millis;
    }

    // ------------------------------------------------------------------
    // DRAWING
    // ------------------------------------------------------------------

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);

        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                RenderingHints.VALUE_ANTIALIAS_ON);

        drawBackground(g);

        boolean drawGameWorld = state == State.PLAYING
                || state == State.PAUSED
                || state == State.GAME_OVER
                || state == State.CARD_SELECT;

        if (drawGameWorld) {
            Graphics2D world = (Graphics2D) g.create();
            if (screenShake > 0) {
                int shakeX = (int) ((random.nextDouble() - 0.5) * screenShake);
                int shakeY = (int) ((random.nextDouble() - 0.5) * screenShake);
                world.translate(shakeX, shakeY);
            }

            drawWorld(world);
            world.dispose();
        }

        if (state == State.MENU) {
            drawMenu(g);
        } else if (state == State.SHOP) {
            drawShop(g);
        } else {
            if (state == State.PLAYING || state == State.PAUSED || state == State.CARD_SELECT) {
                drawHud(g);
                drawBossBar(g);
            }

            if (state == State.PAUSED) {
                drawPause(g);
            } else if (state == State.GAME_OVER) {
                drawGameOver(g);
            } else if (state == State.CARD_SELECT) {
                drawCardSelection(g);
            }
        }

        if (bossWarning > 0 && state == State.PLAYING) {
            drawWarning(g);
        }

        if (state != State.SHOP && state != State.CARD_SELECT) {
            drawToast(g);
        }

        if (flashTimer > 0) {
            g.setColor(new Color(255, 60, 60,
                    Math.min(120, flashTimer)));
            g.fillRect(0, 0, WIDTH, HEIGHT);
        }

        g.dispose();
    }

    private void drawBackground(Graphics2D g) {
        if (backgroundScaled != null) {
            g.drawImage(backgroundScaled, 0, 0, null);
        } else {
            g.setPaint(new GradientPaint(0, 0, new Color(5, 8, 25),
                    0, HEIGHT, new Color(28, 6, 48)));
            g.fillRect(0, 0, WIDTH, HEIGHT);
        }

        g.setColor(new Color(2, 4, 14, 80));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        for (Star star : stars) {
            g.setColor(new Color(255, 255, 255, star.alpha));
            g.fillRect((int) star.x, (int) star.y, star.size, star.size);
        }
    }

    private void drawWorld(Graphics2D g) {
        for (PowerUp powerUp : powerUps) {
            powerUp.draw(g);
        }

        for (Enemy enemy : enemies) {
            drawEnemy(g, enemy);
        }

        drawBoss(g);

        for (Bullet bullet : bullets) {
            bullet.draw(g);
        }

        for (EnemyBullet bullet : enemyBullets) {
            bullet.draw(g);
        }

        drawPlayer(g);

        for (Particle particle : particles) {
            particle.draw(g);
        }

        for (FloatingText text : texts) {
            text.draw(g);
        }
    }

    private void drawEnemy(Graphics2D g, Enemy enemy) {
        int x = enemy.getX();
        int y = enemy.getY();
        int w = enemy.getWidth();
        int h = enemy.getHeight();

        Color accent;
        switch (enemy.getType()) {
            case Enemy.TYPE_DIVER:
                accent = new Color(90, 220, 255);
                break;
            case Enemy.TYPE_TANK:
                accent = new Color(255, 170, 60);
                break;
            default:
                accent = new Color(255, 90, 90);
                break;
        }

        g.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 35));
        g.fillOval(x - 5, y - 5, w + 10, h + 10);

        if (enemySprite.isLoaded()) {
            g.drawImage(enemySprite.getImage(), x, y, w, h, null);
        } else {
            g.setColor(accent);
            g.fillRoundRect(x, y, w, h, 10, 10);
        }

        if (enemy.isFlashing()) {
            g.setColor(new Color(255, 255, 255, 170));
            g.fillRoundRect(x, y, w, h, 10, 10);
        }

        if (enemy.getType() == Enemy.TYPE_TANK && enemy.getHp() < enemy.getMaxHp()) {
            int barWidth = w - 8;
            g.setColor(new Color(40, 0, 0, 180));
            g.fillRect(x + 4, y - 8, barWidth, 4);
            g.setColor(new Color(255, 190, 70));
            g.fillRect(x + 4, y - 8,
                    (int) (barWidth * enemy.getHp() / (double) enemy.getMaxHp()), 4);
        }
    }

    private void drawBoss(Graphics2D g) {
        if (boss == null) return;

        int x = boss.getX();
        int y = boss.getY();
        int w = boss.getWidth();
        int h = boss.getHeight();

        int glowAlpha = boss.isEnraged() ? 45 : 25;
        Color glow = boss.isEnraged()
                ? new Color(255, 60, 30, glowAlpha)
                : new Color(255, 140, 50, glowAlpha);
        g.setColor(glow);
        g.fillOval(x - 24, y - 24, w + 48, h + 48);

        if (bossSprite.isLoaded()) {
            g.drawImage(bossSprite.getImage(), x, y, w, h, null);
        } else {
            g.setColor(new Color(255, 150, 60));
            g.fillRoundRect(x + 30, y + 30, w - 60, h - 60, 24, 24);
        }

        if (boss.isFlashing()) {
            g.setColor(new Color(255, 255, 255, 130));
            g.setStroke(new BasicStroke(3f));
            g.drawOval(x + 22, y + 22, w - 44, h - 44);
            g.setStroke(new BasicStroke(1f));
        }
    }

    private void drawPlayer(Graphics2D g) {
        if (player.isInvulnerable() && (elapsed / 80) % 2 == 0) {
            return;
        }

        int x = player.getX();
        int y = player.getY();
        int w = player.getWidth();
        int h = player.getHeight();

        g.setColor(new Color(90, 220, 255, 40));
        g.fillOval(x - 6, y - 6, w + 12, h + 12);

        if (playerSprite.isLoaded()) {
            g.drawImage(playerSprite.getImage(), x, y, w, h, null);
        } else {
            int[] xs = {x + w / 2, x, x + w};
            int[] ys = {y, y + h, y + h};
            g.setColor(new Color(120, 240, 255));
            g.fillPolygon(xs, ys, 3);
        }

        if (player.hasShield()) {
            int pulse = (int) (4 + Math.sin(menuBlink / 160.0) * 3);
            g.setColor(new Color(110, 255, 170, 150));
            g.setStroke(new BasicStroke(2f));
            g.drawOval(x - pulse, y - pulse, w + pulse * 2, h + pulse * 2);
            g.setColor(new Color(110, 255, 170, 35));
            g.fillOval(x - pulse, y - pulse, w + pulse * 2, h + pulse * 2);
        }
    }

    private void drawHud(Graphics2D g) {
        g.setColor(new Color(3, 7, 18, 195));
        g.fillRect(0, 0, WIDTH, 58);
        g.setColor(new Color(120, 200, 255, 40));
        g.drawLine(0, 58, WIDTH, 58);

        // XP bar along the very top of the HUD.
        g.setColor(new Color(18, 24, 40, 235));
        g.fillRect(0, 0, WIDTH, 5);
        int xpFill = (int) (WIDTH * Math.min(1.0, xp / (double) Math.max(1, xpToNext)));
        if (xpFill > 0) {
            g.setColor(new Color(255, 200, 80));
            g.fillRect(0, 0, xpFill, 5);
        }

        g.setFont(new Font("Arial", Font.BOLD, 18));
        g.setColor(Color.WHITE);
        g.drawString("SCORE " + String.format("%06d", score), 16, 24);

        g.setFont(new Font("Arial", Font.PLAIN, 12));
        g.setColor(new Color(150, 195, 255));
        g.drawString("BEST " + highScore + "    TIME " + formatTime(elapsed), 16, 44);

        g.setFont(new Font("Arial", Font.BOLD, 16));
        g.setColor(new Color(170, 220, 255));
        drawCentered(g, "LV " + playerLevel + "   WAVE " + wave, 24);

        int multiplier = getMultiplier();
        if (multiplier > 1) {
            g.setFont(new Font("Arial", Font.BOLD, 14));
            g.setColor(new Color(255, 215, 90));
            drawCentered(g, "COMBO x" + multiplier, 44);
        }

        g.setFont(new Font("Arial", Font.PLAIN, 11));
        g.setColor(new Color(160, 170, 190));
        g.drawString(Sound.isEnabled() ? "M: SOUND ON" : "M: SOUND OFF", WIDTH - 104, 18);

        // Lives as little ships.
        g.setFont(new Font("Arial", Font.PLAIN, 11));
        g.setColor(new Color(175, 190, 210));
        g.drawString("LIVES", WIDTH - 104, 40);

        if (lives <= 7) {
            for (int i = 0; i < lives; i++) {
                int lx = WIDTH - 74 + i * 10;
                int ly = 31;
                int[] xs = {lx + 5, lx, lx + 10};
                int[] ys = {ly, ly + 10, ly + 10};
                g.setColor(new Color(120, 240, 255));
                g.fillPolygon(xs, ys, 3);
            }
        } else {
            int lx = WIDTH - 72;
            int ly = 31;
            int[] xs = {lx + 5, lx, lx + 10};
            int[] ys = {ly, ly + 10, ly + 10};
            g.setColor(new Color(120, 240, 255));
            g.fillPolygon(xs, ys, 3);
            g.setFont(new Font("Arial", Font.BOLD, 13));
            g.drawString("x" + lives, WIDTH - 56, 42);
        }

        drawPowerUpBars(g);
    }

    private void drawPowerUpBars(Graphics2D g) {
        int y = HEIGHT - 22;
        int x = 14;

        if (player.isRapid()) {
            drawTimerBar(g, "RAPID", player.getRapidTimer() / 8000f,
                    new Color(80, 220, 255), x, y);
            x += 118;
        }
        if (player.isTriple()) {
            drawTimerBar(g, "TRIPLE", player.getTripleTimer() / 8000f,
                    new Color(255, 210, 70), x, y);
            x += 118;
        }
        if (player.hasShield()) {
            drawTimerBar(g, "SHIELD", player.getShieldTimer() / 12000f,
                    new Color(120, 255, 170), x, y);
        }
    }

    private void drawTimerBar(Graphics2D g, String label, float fraction,
                              Color color, int x, int y) {
        g.setFont(new Font("Arial", Font.BOLD, 10));
        g.setColor(color);
        g.drawString(label, x, y - 5);

        g.setColor(new Color(20, 26, 42, 190));
        g.fillRoundRect(x, y - 1, 100, 7, 6, 6);

        g.setColor(color);
        g.fillRoundRect(x, y - 1,
                Math.max(0, (int) (100 * Math.min(1f, fraction))), 7, 6, 6);
    }

    private void drawBossBar(Graphics2D g) {
        if (boss == null) return;

        int barWidth = 430;
        int x = (WIDTH - barWidth) / 2;
        int y = 72;

        g.setColor(new Color(5, 5, 12, 180));
        g.fillRoundRect(x - 8, y - 20, barWidth + 16, 44, 14, 14);

        g.setFont(new Font("Arial", Font.BOLD, 13));
        g.setColor(new Color(255, 190, 90));
        g.drawString(Boss.NAME + "   LV " + boss.getLevel(), x, y - 5);

        if (boss.isEnraged()) {
            boolean on = (elapsed / 180) % 2 == 0;
            g.setColor(on ? new Color(255, 80, 60) : new Color(160, 40, 30));
            g.drawString("ENRAGED", x + barWidth - 70, y - 5);
        }

        g.setColor(new Color(50, 8, 8));
        g.fillRoundRect(x, y + 3, barWidth, 12, 8, 8);

        int fill = (int) (barWidth * boss.getHealthRatio());
        if (fill > 0) {
            GradientPaint gradient = new GradientPaint(
                    x, 0, new Color(255, 70, 40),
                    x + barWidth, 0, new Color(255, 220, 80));
            g.setPaint(gradient);
            g.fillRoundRect(x, y + 3, fill, 12, 8, 8);
            g.setPaint(Color.WHITE);
        }
    }

    private void drawWarning(Graphics2D g) {
        boolean on = (bossWarning / 200) % 2 == 0;
        int alpha = on ? 110 : 50;

        g.setColor(new Color(140, 0, 0, alpha));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        g.setColor(new Color(255, 70, 50));
        g.setFont(new Font("Arial", Font.BOLD, 54));
        drawCentered(g, "WARNING", 270);

        g.setColor(new Color(255, 210, 120));
        g.setFont(new Font("Arial", Font.BOLD, 22));
        drawCentered(g, "TUNG TUNG TUNG SAHUR APPROACHES", 315);
    }

    private void drawToast(Graphics2D g) {
        if (toastTimer <= 0 || toastText.isEmpty()) return;

        float alpha = Math.min(1f, toastTimer / 350f);
        int value = (int) (alpha * 255);

        g.setFont(new Font("Arial", Font.BOLD, 22));
        FontMetrics metrics = g.getFontMetrics();
        int x = (WIDTH - metrics.stringWidth(toastText)) / 2;

        g.setColor(new Color(0, 0, 0, Math.min(180, value)));
        g.drawString(toastText, x + 2, 132 + 2);

        g.setColor(new Color(255, 230, 140, value));
        g.drawString(toastText, x, 132);
    }

    private void drawMenu(Graphics2D g) {
        g.setColor(new Color(0, 0, 10, 185));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        g.setFont(new Font("Arial", Font.BOLD, 62));
        g.setColor(Color.WHITE);
        drawCentered(g, "SPACE INVADERS", 105);

        g.setFont(new Font("Arial", Font.BOLD, 20));
        g.setColor(new Color(255, 170, 70));
        drawCentered(g, "T U N G   T U N G   T U N G   S A H U R   E D I T I O N", 142);

        // Boss portrait.
        if (bossSprite.isLoaded()) {
            int size = 180;
            int bx = 560;
            int by = 185;
            g.setColor(new Color(255, 140, 50, 45));
            g.fillOval(bx - 18, by - 18, size + 36, size + 36);
            g.drawImage(bossSprite.getImage(), bx, by, size, size, null);
        }

        g.setFont(new Font("Arial", Font.BOLD, 15));
        g.setColor(new Color(120, 220, 255));
        g.drawString("HOW TO PLAY", 60, 210);

        g.setFont(new Font("Arial", Font.PLAIN, 14));
        g.setColor(new Color(225, 232, 245));
        g.drawString("A / D  or  \u2190 / \u2192   move", 60, 240);
        g.drawString("SPACE   fire", 60, 262);
        g.drawString("P / ESC   pause", 60, 284);
        g.drawString("M   mute (during play)", 60, 306);

        g.setColor(new Color(255, 210, 120));
        g.drawString("Collect R, T, S and + drops.", 60, 338);
        g.drawString("Survive the waves, then beat", 60, 358);
        g.drawString("Tung Tung Tung Sahur to continue.", 60, 378);

        g.setColor(new Color(180, 220, 255));
        g.setFont(new Font("Arial", Font.BOLD, 15));
        g.drawString("PILOT: " + playerName
                        + (((menuBlink / 500) % 2 == 0) ? "_" : ""),
                60, 420);

        g.setFont(new Font("Arial", Font.PLAIN, 11));
        g.setColor(new Color(130, 140, 160));
        g.drawString("Type a name (max 10) before launching.", 60, 440);

        boolean blink = (menuBlink / 450) % 2 == 0;
        g.setFont(new Font("Arial", Font.BOLD, 23));
        g.setColor(blink ? new Color(90, 250, 200) : new Color(40, 150, 130));
        g.drawString("PRESS ENTER TO LAUNCH", 60, 490);

        g.setFont(new Font("Arial", Font.BOLD, 17));
        g.setColor(new Color(255, 200, 90));
        g.drawString("TAB  \u2014  MEME SHOP", 60, 522);

        g.setFont(new Font("Arial", Font.PLAIN, 14));
        g.setColor(new Color(200, 215, 235));
        g.drawString("MEME COINS: " + meta.getCoins(), 60, 548);

        g.setFont(new Font("Arial", Font.BOLD, 14));
        g.setColor(new Color(255, 190, 90));
        g.drawString("TOP PILOTS", 560, 410);

        g.setFont(new Font("Arial", Font.PLAIN, 13));
        g.setColor(new Color(220, 228, 240));
        if (leaderboard.isEmpty()) {
            g.drawString("No flights logged yet.", 560, 435);
        } else {
            int count = Math.min(5, leaderboard.size());
            for (int i = 0; i < count; i++) {
                ScoreEntry entry = leaderboard.get(i);
                g.drawString((i + 1) + ". " + entry.name + "   " + entry.score,
                        560, 435 + i * 20);
            }
        }

        g.setFont(new Font("Arial", Font.PLAIN, 11));
        g.setColor(new Color(120, 130, 150));
        g.drawString(Sound.isEnabled() ? "Sound: on" : "Sound: off", 560, 555);
        g.drawString("Best run: " + (meta.getBestTimeSeconds() > 0
                        ? formatTime(meta.getBestTimeSeconds() * 1000L) : "--:--"),
                560, 575);
        g.drawString("v3.0", 745, 580);
    }

    private void drawCardSelection(Graphics2D g) {
        g.setColor(new Color(2, 4, 12, 212));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        boolean pulse = (menuBlink / 240) % 2 == 0;
        g.setFont(new Font("Arial", Font.BOLD, 42));
        g.setColor(pulse ? new Color(255, 225, 110) : new Color(255, 190, 70));
        drawCentered(g, "LEVEL UP!", 76);

        g.setFont(new Font("Arial", Font.BOLD, 15));
        g.setColor(new Color(175, 215, 250));
        String subtitle = "LEVEL " + playerLevel
                + "  \u2014  CHOOSE AN UPGRADE  \u2022  LASTS FOR THIS RUN";
        if (pendingLevelUps > 1) {
            subtitle += "  (+" + (pendingLevelUps - 1) + " MORE)";
        }
        drawCentered(g, subtitle, 104);

        int n = cardChoices.size();
        if (n == 0) return;

        int cardW = 224;
        int cardH = 336;
        int gap = 22;
        int totalW = n * cardW + (n - 1) * gap;
        int startX = (WIDTH - totalW) / 2;
        int baseY = 142;

        for (int i = 0; i < n; i++) {
            boolean selected = i == cardSelection;
            int cardIndex = cardChoices.get(i);
            UpgradeCard card = cardPool.get(cardIndex);
            int current = cardLevels[cardIndex];
            int next = current + 1;
            Color rarity = UpgradeCard.RARITY_COLORS[card.rarity];

            int x = startX + i * (cardW + gap);
            int y = baseY - (selected ? 10 : 0);

            if (selected) {
                g.setColor(new Color(rarity.getRed(), rarity.getGreen(), rarity.getBlue(), 55));
                g.fillRoundRect(x - 9, y - 9, cardW + 18, cardH + 18, 30, 30);
            }

            g.setColor(selected ? new Color(24, 38, 62, 250) : new Color(12, 20, 34, 238));
            g.fillRoundRect(x, y, cardW, cardH, 18, 18);

            g.setColor(selected ? rarity
                    : new Color(rarity.getRed(), rarity.getGreen(), rarity.getBlue(), 130));
            g.setStroke(new BasicStroke(selected ? 4f : 2f));
            g.drawRoundRect(x, y, cardW, cardH, 18, 18);
            g.setStroke(new BasicStroke(1f));

            // Rarity label and hotkey badge.
            g.setFont(new Font("Arial", Font.BOLD, 12));
            g.setColor(rarity);
            g.drawString(UpgradeCard.RARITY_NAMES[card.rarity], x + 16, y + 26);
            g.setColor(new Color(150, 170, 195));
            String hotkey = "[" + (i + 1) + "]";
            g.drawString(hotkey,
                    x + cardW - 16 - g.getFontMetrics().stringWidth(hotkey), y + 26);

            // Emblem with card initials.
            int cx = x + cardW / 2;
            int cy = y + 76;
            int radius = 34;
            g.setColor(new Color(rarity.getRed(), rarity.getGreen(), rarity.getBlue(),
                    selected ? 80 : 45));
            g.fillOval(cx - radius - 4, cy - radius - 4,
                    (radius + 4) * 2, (radius + 4) * 2);
            g.setColor(rarity);
            g.setStroke(new BasicStroke(3f));
            g.drawOval(cx - radius, cy - radius, radius * 2, radius * 2);
            g.setStroke(new BasicStroke(1f));

            g.setFont(new Font("Arial", Font.BOLD, 24));
            g.setColor(Color.WHITE);
            String initials = card.initials();
            FontMetrics fm = g.getFontMetrics();
            g.drawString(initials, cx - fm.stringWidth(initials) / 2,
                    cy + fm.getAscent() / 2 - 3);

            // Card name.
            g.setFont(new Font("Arial", Font.BOLD, 17));
            g.setColor(Color.WHITE);
            drawCenteredAt(g, card.name, cx, y + 136);

            // Level transition.
            g.setFont(new Font("Arial", Font.BOLD, 13));
            g.setColor(new Color(255, 215, 100));
            String levelText = current == 0
                    ? "NEW!   LV 1"
                    : "LV " + current + "  \u2192  LV " + next;
            drawCenteredAt(g, levelText, cx, y + 160);

            // Divider.
            g.setColor(new Color(120, 150, 190, 70));
            g.drawLine(x + 24, y + 174, x + cardW - 24, y + 174);

            // Scaling description for the next level.
            g.setFont(new Font("Arial", Font.PLAIN, 13));
            g.setColor(new Color(222, 232, 246));
            drawWrappedCentered(g, card.describe(next), cx, y + 200, cardW - 40, 20);

            // Level pips.
            int pipY = y + cardH - 22;
            int pipGap = 12;
            int totalPipW = (card.maxLevel - 1) * pipGap;
            for (int p = 0; p < card.maxLevel; p++) {
                int px = cx - totalPipW / 2 + p * pipGap;
                g.setColor(p < next ? rarity : new Color(50, 62, 84));
                g.fillOval(px - 4, pipY - 4, 8, 8);
            }
        }

        g.setFont(new Font("Arial", Font.PLAIN, 14));
        g.setColor(new Color(170, 190, 215));
        drawCentered(g, "A / D  or  \u2190 / \u2192   select       ENTER / SPACE   confirm       1  2  3   quick pick", 552);
    }

    private void drawCenteredAt(Graphics2D g, String text, int centerX, int y) {
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, centerX - metrics.stringWidth(text) / 2, y);
    }

    private void drawWrappedCentered(Graphics2D g, String text, int centerX,
                                     int startY, int maxWidth, int lineHeight) {
        FontMetrics metrics = g.getFontMetrics();
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        int y = startY;

        for (String word : words) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (metrics.stringWidth(candidate) > maxWidth && line.length() > 0) {
                g.drawString(line.toString(),
                        centerX - metrics.stringWidth(line.toString()) / 2, y);
                y += lineHeight;
                line = new StringBuilder(word);
            } else {
                line = new StringBuilder(candidate);
            }
        }

        if (line.length() > 0) {
            g.drawString(line.toString(),
                    centerX - metrics.stringWidth(line.toString()) / 2, y);
        }
    }

    private void drawPause(Graphics2D g) {
        g.setColor(new Color(0, 0, 0, 165));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        g.setFont(new Font("Arial", Font.BOLD, 52));
        g.setColor(Color.WHITE);
        drawCentered(g, "PAUSED", 280);

        g.setFont(new Font("Arial", Font.PLAIN, 17));
        g.setColor(new Color(190, 210, 235));
        drawCentered(g, "P / ESC / ENTER  \u2014  RESUME", 325);
        g.setColor(new Color(150, 165, 190));
        drawCentered(g, "Q  \u2014  QUIT TO MENU", 355);
    }

    private void drawGameOver(Graphics2D g) {
        g.setColor(new Color(0, 0, 8, 205));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        g.setFont(new Font("Arial", Font.BOLD, 56));
        g.setColor(new Color(255, 70, 60));
        drawCentered(g, "GAME OVER", 135);

        g.setFont(new Font("Arial", Font.BOLD, 24));
        g.setColor(Color.WHITE);
        drawCentered(g, "SCORE  " + score, 190);

        g.setFont(new Font("Arial", Font.PLAIN, 15));
        g.setColor(new Color(170, 205, 245));
        drawCentered(g, "TIME " + formatTime(elapsed)
                + "     BOSSES " + bossesDefeated, 218);

        g.setFont(new Font("Arial", Font.PLAIN, 15));
        g.setColor(new Color(160, 200, 255));
        drawCentered(g, "BEST  " + highScore, 242);

        g.setFont(new Font("Arial", Font.BOLD, 16));
        g.setColor(new Color(255, 210, 100));
        drawCentered(g, "MEME COINS +" + coinsEarnedThisRun
                + "     TOTAL " + meta.getCoins(), 270);

        if (newHighScore) {
            boolean on = (menuBlink / 300) % 2 == 0;
            g.setFont(new Font("Arial", Font.BOLD, 19));
            g.setColor(on ? new Color(255, 220, 80) : new Color(160, 120, 20));
            drawCentered(g, "NEW HIGH SCORE!", 296);
        }

        g.setFont(new Font("Arial", Font.BOLD, 15));
        g.setColor(new Color(255, 190, 90));
        drawCentered(g, "TOP PILOTS", 328);

        g.setFont(new Font("Arial", Font.PLAIN, 14));
        g.setColor(new Color(225, 232, 245));
        int count = Math.min(5, leaderboard.size());
        for (int i = 0; i < count; i++) {
            ScoreEntry entry = leaderboard.get(i);
            drawCentered(g, (i + 1) + ". " + entry.name + "   " + entry.score,
                    354 + i * 22);
        }

        boolean blink = (menuBlink / 450) % 2 == 0;
        g.setFont(new Font("Arial", Font.BOLD, 18));
        g.setColor(blink ? new Color(90, 250, 200) : new Color(40, 150, 130));
        drawCentered(g, "ENTER \u2014 MENU     R \u2014 RETRY     TAB \u2014 SHOP", 510);
    }

    private void drawShop(Graphics2D g) {
        g.setColor(new Color(0, 0, 10, 205));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        g.setFont(new Font("Arial", Font.BOLD, 34));
        g.setColor(Color.WHITE);
        drawCentered(g, "MEME SHOP", 46);

        if (shopkeeperSprite != null && shopkeeperSprite.isLoaded()) {
            g.setColor(new Color(255, 200, 90, 35));
            g.fillOval(33, 5, 66, 66);
            g.drawImage(shopkeeperSprite.getImage(), 38, 10, 56, 56, null);
        }

        g.setFont(new Font("Arial", Font.PLAIN, 12));
        g.setColor(new Color(175, 200, 230));
        drawCentered(g, "Permanent upgrades. Meme coins carry over between runs.", 66);

        drawCoin(g, 682, 36, 11);
        g.setFont(new Font("Arial", Font.BOLD, 18));
        g.setColor(new Color(255, 215, 90));
        g.drawString(String.valueOf(meta.getCoins()), 702, 43);

        int x = 40;
        int w = 720;
        int rowHeight = 42;
        int gap = 4;
        int startY = 88;

        for (int i = 0; i < MetaProgress.ITEM_COUNT; i++) {
            int y = startY + i * (rowHeight + gap);
            boolean selected = i == shopSelection;

            g.setColor(selected ? new Color(35, 75, 105, 215)
                    : new Color(10, 18, 32, 190));
            g.fillRoundRect(x, y, w, rowHeight, 10, 10);

            if (selected) {
                g.setColor(new Color(120, 220, 255, 190));
                g.setStroke(new BasicStroke(2f));
                g.drawRoundRect(x, y, w, rowHeight, 10, 10);
                g.setStroke(new BasicStroke(1f));
            }

            int iconSize = 28;
            int iconX = x + 10;
            int iconY = y + 7;

            if (shopIcons[i] != null && shopIcons[i].isLoaded()) {
                g.drawImage(shopIcons[i].getImage(), iconX, iconY,
                        iconSize, iconSize, null);
            } else {
                drawFallbackIcon(g, iconX, iconY, iconSize, i);
            }

            g.setFont(new Font("Arial", Font.BOLD, 13));
            g.setColor(selected ? Color.WHITE : new Color(225, 235, 250));
            g.drawString(MetaProgress.NAMES[i], x + 50, y + 18);

            g.setFont(new Font("Arial", Font.PLAIN, 10));
            g.setColor(selected ? new Color(205, 225, 245)
                    : new Color(150, 170, 195));
            g.drawString(MetaProgress.DESCRIPTIONS[i], x + 50, y + 33);

            int level = meta.getLevel(i);
            int max = MetaProgress.MAX_LEVELS[i];

            g.setFont(new Font("Arial", Font.BOLD, 11));
            g.setColor(new Color(180, 205, 235));
            g.drawString("LV " + level + "/" + max, x + w - 212, y + 25);

            for (int pip = 0; pip < max; pip++) {
                g.setColor(pip < level ? MetaProgress.COLORS[i] : new Color(48, 58, 78));
                g.fillOval(x + w - 160 + pip * 9, y + 19, 6, 6);
            }

            String costText;
            Color costColor;

            if (meta.isMaxed(i)) {
                costText = "MAXED";
                costColor = new Color(255, 220, 90);
            } else {
                costText = String.valueOf(meta.getCost(i));
                costColor = meta.getCoins() >= meta.getCost(i)
                        ? new Color(255, 215, 90)
                        : new Color(255, 110, 100);
            }

            g.setFont(new Font("Arial", Font.BOLD, 14));
            g.setColor(costColor);
            int costWidth = g.getFontMetrics().stringWidth(costText);
            g.drawString(costText, x + w - 20 - costWidth, y + 26);

            if (!meta.isMaxed(i)) {
                drawCoin(g, x + w - 30 - costWidth, y + 18, 8);
            }
        }

        g.setFont(new Font("Arial", Font.PLAIN, 12));
        g.setColor(new Color(170, 190, 215));
        drawCentered(g, "UP / DOWN  select      ENTER  buy      ESC / TAB  back", 578);

        if (shopMessageTimer > 0 && !shopMessage.isEmpty()) {
            float alpha = Math.min(1f, shopMessageTimer / 300f);
            g.setFont(new Font("Arial", Font.BOLD, 13));
            g.setColor(new Color(255, 230, 140, (int) (alpha * 255)));
            drawCentered(g, shopMessage, 596);
        }
    }

    private void drawFallbackIcon(Graphics2D g, int x, int y, int size, int item) {
        Color color = MetaProgress.COLORS[item];

        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 55));
        g.fillRoundRect(x - 2, y - 2, size + 4, size + 4, 8, 8);

        g.setColor(color);
        g.fillRoundRect(x, y, size, size, 7, 7);

        g.setColor(new Color(15, 20, 35, 205));
        g.fillRoundRect(x + 3, y + 3, size - 6, size - 6, 5, 5);

        String[] parts = MetaProgress.NAMES[item].split(" ");
        String initials = parts[0].substring(0, 1)
                + (parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "");

        g.setColor(Color.WHITE);
        g.setFont(new Font("Arial", Font.BOLD, 11));
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(initials,
                x + (size - metrics.stringWidth(initials)) / 2,
                y + size / 2 + metrics.getAscent() / 2 - 2);
    }

    private void drawCoin(Graphics2D g, int x, int y, int radius) {
        g.setColor(new Color(255, 200, 50, 50));
        g.fillOval(x - radius - 3, y - radius - 3,
                (radius + 3) * 2, (radius + 3) * 2);

        g.setColor(new Color(255, 205, 60));
        g.fillOval(x - radius, y - radius, radius * 2, radius * 2);

        g.setColor(new Color(140, 90, 10));
        g.setFont(new Font("Arial", Font.BOLD, Math.max(9, radius + 2)));
        FontMetrics metrics = g.getFontMetrics();
        g.drawString("M", x - metrics.stringWidth("M") / 2,
                y + metrics.getAscent() / 2 - 1);
    }

    private void drawCentered(Graphics2D g, String text, int y) {
        FontMetrics metrics = g.getFontMetrics();
        g.drawString(text, (WIDTH - metrics.stringWidth(text)) / 2, y);
    }

    private String formatTime(long millis) {
        long seconds = millis / 1000;
        return String.format("%02d:%02d", seconds / 60, seconds % 60);
    }

    // ------------------------------------------------------------------
    // LEADERBOARD
    // ------------------------------------------------------------------

    private void loadLeaderboard() {
        File file = new File("leaderboard.txt");
        if (!file.isFile()) return;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                int split = line.lastIndexOf(' ');
                if (split <= 0 || split >= line.length() - 1) continue;

                String name = line.substring(0, split).trim();
                try {
                    int value = Integer.parseInt(line.substring(split + 1).trim());
                    leaderboard.add(new ScoreEntry(name, value));
                } catch (NumberFormatException ignored) {
                    // Skip malformed rows instead of crashing the game.
                }
            }
        } catch (IOException ignored) {
            // A missing or unreadable leaderboard is not fatal.
        }

        leaderboard.sort(Comparator.comparingInt((ScoreEntry entry) -> entry.score).reversed());
        while (leaderboard.size() > 8) {
            leaderboard.remove(leaderboard.size() - 1);
        }
    }

    private void saveLeaderboard() {
        try (FileWriter writer = new FileWriter("leaderboard.txt")) {
            for (ScoreEntry entry : leaderboard) {
                writer.write(entry.name + " " + entry.score + "\n");
            }
        } catch (IOException ignored) {
            // Scores are best-effort; never interrupt gameplay for this.
        }
    }
}