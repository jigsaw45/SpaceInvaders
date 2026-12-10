import java.awt.Color;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;

/**
 * Persistent roguelite profile: meme coins, permanent upgrade levels, and the
 * best run stats. Progress is stored in profile.txt next to the game.
 */
public class MetaProgress {

    public static final int ITEM_COUNT = 10;

    public static final int SIGMA_SPEED = 0;
    public static final int RAPID_RIZZ = 1;
    public static final int GIGACHAD_HULL = 2;
    public static final int SKIBIDI_SHIELD = 3;
    public static final int TUNG_TRAINING = 4;
    public static final int OHIO_OVERCLOCK = 5;
    public static final int MEME_MAGNET = 6;
    public static final int TAX_EVASION = 7;
    public static final int PLOT_ARMOR = 8;
    public static final int LUCKY_LOADOUT = 9;

    public static final String[] IDS = {
            "sigma_speed",
            "rapid_rizz",
            "gigachad_hull",
            "skibidi_shield",
            "tung_training",
            "ohio_overclock",
            "meme_magnet",
            "tax_evasion",
            "plot_armor",
            "lucky_loadout"
    };

    public static final String[] NAMES = {
            "SIGMA SPEED",
            "RAPID RIZZ",
            "GIGACHAD HULL",
            "SKIBIDI SHIELD",
            "TUNG TUNG TRAINING",
            "OHIO OVERCLOCK",
            "MEME MAGNET",
            "FANUM TAX EVASION",
            "PLOT ARMOR",
            "LUCKY LOADOUT"
    };

    public static final String[] DESCRIPTIONS = {
            "+6% move speed per level",
            "-5% fire cooldown per level",
            "+1 starting life per level",
            "+2s starting shield per level",
            "+12% boss damage per level",
            "+10% meme coins per level",
            "+4% power-up drop chance per level",
            "-8% shop prices per level",
            "Revive once per run with 2 lives",
            "Start every run with a random power-up"
    };

    public static final int[] MAX_LEVELS = {5, 5, 3, 5, 5, 5, 4, 3, 1, 1};
    public static final int[] BASE_COSTS = {35, 40, 90, 45, 60, 45, 35, 65, 200, 120};

    public static final Color[] COLORS = {
            new Color(90, 220, 255),
            new Color(255, 210, 70),
            new Color(255, 120, 120),
            new Color(120, 255, 170),
            new Color(255, 150, 60),
            new Color(190, 130, 255),
            new Color(255, 100, 200),
            new Color(170, 190, 210),
            new Color(255, 235, 120),
            new Color(120, 255, 230)
    };

    private static final String SAVE_FILE = "profile.txt";

    private final int[] levels = new int[ITEM_COUNT];
    private int coins;
    private int bestScore;
    private int bestTimeSeconds;

    public MetaProgress() {
        load();
    }

    public static String iconPath(int item) {
        return "memes/" + IDS[item] + ".png";
    }

    public int getLevel(int item) {
        return levels[item];
    }

    public boolean isMaxed(int item) {
        return levels[item] >= MAX_LEVELS[item];
    }

    public int getCoins() {
        return coins;
    }

    public int getBestScore() {
        return bestScore;
    }

    public int getBestTimeSeconds() {
        return bestTimeSeconds;
    }

    public int getCost(int item) {
        if (isMaxed(item)) return 0;

        int base = BASE_COSTS[item];
        int cost = base + (int) (base * 0.6 * levels[item]);
        int discount = 8 * levels[TAX_EVASION];
        cost = (int) Math.round(cost * (100 - discount) / 100.0);

        return Math.max(1, cost);
    }

    public boolean buy(int item) {
        if (isMaxed(item)) return false;

        int cost = getCost(item);
        if (coins < cost) return false;

        coins -= cost;
        levels[item]++;
        save();
        return true;
    }

    public void addCoins(int amount) {
        if (amount <= 0) return;
        coins += amount;
        save();
    }

    public void recordRun(int score, int timeSeconds) {
        if (score > bestScore) bestScore = score;
        if (timeSeconds > bestTimeSeconds) bestTimeSeconds = timeSeconds;
        save();
    }

    public double getMoveSpeedMultiplier() {
        return 1 + levels[SIGMA_SPEED] * 0.06;
    }

    public double getFireCooldownMultiplier() {
        return Math.max(0.55, 1 - levels[RAPID_RIZZ] * 0.05);
    }

    public int getStartingLives() {
        return 4 + levels[GIGACHAD_HULL];
    }

    public int getStartingShieldMillis() {
        return 8000 + levels[SKIBIDI_SHIELD] * 2000;
    }

    public double getBossDamageMultiplier() {
        return 1 + levels[TUNG_TRAINING] * 0.12;
    }

    public double getCoinMultiplier() {
        return 1 + levels[OHIO_OVERCLOCK] * 0.10;
    }

    public double getDropChanceBonus() {
        return levels[MEME_MAGNET] * 0.04;
    }

    public boolean hasPlotArmor() {
        return levels[PLOT_ARMOR] > 0;
    }

    public boolean startsWithPowerUp() {
        return levels[LUCKY_LOADOUT] > 0;
    }

    public void load() {
        File file = new File(SAVE_FILE);
        if (!file.isFile()) return;

        Properties properties = new Properties();
        try (FileInputStream in = new FileInputStream(file)) {
            properties.load(in);
        } catch (IOException ignored) {
            return;
        }

        coins = parseInt(properties.getProperty("coins"), 0);
        bestScore = parseInt(properties.getProperty("bestScore"), 0);
        bestTimeSeconds = parseInt(properties.getProperty("bestTimeSeconds"), 0);

        for (int i = 0; i < ITEM_COUNT; i++) {
            int level = parseInt(properties.getProperty(IDS[i]), 0);
            levels[i] = Math.max(0, Math.min(MAX_LEVELS[i], level));
        }
    }

    public void save() {
        Properties properties = new Properties();
        properties.setProperty("coins", String.valueOf(coins));
        properties.setProperty("bestScore", String.valueOf(bestScore));
        properties.setProperty("bestTimeSeconds", String.valueOf(bestTimeSeconds));

        for (int i = 0; i < ITEM_COUNT; i++) {
            properties.setProperty(IDS[i], String.valueOf(levels[i]));
        }

        try (FileOutputStream out = new FileOutputStream(SAVE_FILE)) {
            properties.store(out, "Space Invaders - Tung Tung Tung Sahur roguelite profile");
        } catch (IOException ignored) {
            // Progress saving is best-effort.
        }
    }

    private int parseInt(String value, int fallback) {
        if (value == null) return fallback;
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
