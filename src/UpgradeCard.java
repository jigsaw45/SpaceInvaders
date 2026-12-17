import java.awt.Color;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Definition of an in-run level-up card. Cards are offered three at a time
 * whenever the player levels up and can be picked repeatedly up to maxLevel.
 */
public class UpgradeCard {

    public enum Effect {
        COOLDOWN, SPEED, DAMAGE, DROP, XP, COIN,
        MULTISHOT, PIERCE, MAX_LIFE, SHIELD, BOSS_DAMAGE,
        OVERDRIVE, FURY
    }

    public static final int COMMON = 0;
    public static final int RARE = 1;
    public static final int EPIC = 2;

    public static final String[] RARITY_NAMES = {"COMMON", "RARE", "EPIC"};
    public static final Color[] RARITY_COLORS = {
            new Color(130, 200, 235),
            new Color(190, 130, 255),
            new Color(255, 195, 80)
    };

    public final String id;
    public final String name;
    public final int rarity;
    public final int maxLevel;
    public final Effect effect;
    public final double base;
    public final double per;

    public UpgradeCard(String id, String name, int rarity, int maxLevel,
                       Effect effect, double base, double per) {
        this.id = id;
        this.name = name;
        this.rarity = rarity;
        this.maxLevel = maxLevel;
        this.effect = effect;
        this.base = base;
        this.per = per;
    }

    /** Relative chance of appearing in a card roll. */
    public int weight() {
        switch (rarity) {
            case RARE:
                return 30;
            case EPIC:
                return 10;
            default:
                return 60;
        }
    }

    public String initials() {
        String[] words = name.split(" ");
        if (words.length == 1) {
            return words[0].substring(0, Math.min(2, words[0].length()));
        }
        return words[0].substring(0, 1) + words[1].substring(0, 1);
    }

    /**
     * Human-readable effect of this card when taken to the given level.
     * Numbers describe the total bonus from this card after taking that level.
     */
    public String describe(int level) {
        int lvl = Math.max(1, level);
        int pct;
        int flat;

        switch (effect) {
            case COOLDOWN:
                pct = (int) Math.round((1 - Math.pow(base, lvl)) * 100);
                return "Fire cooldown -" + pct + "%";

            case SPEED:
                pct = (int) Math.round((Math.pow(base, lvl) - 1) * 100);
                return "Move speed +" + pct + "%";

            case DAMAGE:
                flat = (int) Math.round(base * lvl);
                return "+" + flat + " bullet damage";

            case DROP:
                pct = (int) Math.round(base * lvl * 100);
                return "+" + pct + "% power-up drop chance";

            case XP:
                pct = (int) Math.round(base * lvl * 100);
                return "+" + pct + "% XP gain";

            case COIN:
                pct = (int) Math.round(base * lvl * 100);
                return "+" + pct + "% meme coins";

            case MULTISHOT:
                flat = (int) Math.round(base * lvl);
                return "Fires +" + flat + " extra shot" + (flat == 1 ? "" : "s") + " on each side";

            case PIERCE:
                flat = (int) Math.round(base * lvl);
                return "Bullets pierce +" + flat + (flat == 1 ? " enemy" : " enemies");

            case MAX_LIFE:
                flat = (int) Math.round(base * lvl);
                return "Max life +" + flat + ", heal 1";

            case SHIELD: {
                double secs = base + per * (lvl - 1);
                return String.format("Restore 1 life, gain a %.0fs shield", secs);
            }

            case BOSS_DAMAGE:
                pct = (int) Math.round(base * lvl * 100);
                return "Boss damage +" + pct + "%";

            case OVERDRIVE:
                pct = (int) Math.round((1 - Math.pow(base, lvl)) * 100);
                flat = (int) Math.round(lvl);
                return "Fire cooldown -" + pct + "%, +" + flat + " bullet damage";

            case FURY: {
                int bossPct = (int) Math.round(base * lvl * 100);
                int dropPct = (int) Math.round(per * lvl * 100);
                return "Boss damage +" + bossPct + "%, power-up drops +" + dropPct + "%";
            }

            default:
                return "";
        }
    }

    public static final List<UpgradeCard> POOL = Collections.unmodifiableList(Arrays.asList(
            // Common
            new UpgradeCard("rapid_fire", "RAPID FIRE", COMMON, 5, Effect.COOLDOWN, 0.93, 0),
            new UpgradeCard("sigma_stride", "SIGMA STRIDE", COMMON, 5, Effect.SPEED, 1.06, 0),
            new UpgradeCard("heavy_rounds", "HEAVY ROUNDS", COMMON, 5, Effect.DAMAGE, 1, 0),
            new UpgradeCard("lucky_charm", "LUCKY CHARM", COMMON, 4, Effect.DROP, 0.05, 0),
            new UpgradeCard("xp_surge", "XP SURGE", COMMON, 4, Effect.XP, 0.20, 0),
            new UpgradeCard("coin_rush", "COIN RUSH", COMMON, 4, Effect.COIN, 0.15, 0),
            // Rare
            new UpgradeCard("side_hustle", "SIDE HUSTLE", RARE, 3, Effect.MULTISHOT, 1, 0),
            new UpgradeCard("piercing_rounds", "PIERCING ROUNDS", RARE, 3, Effect.PIERCE, 1, 0),
            new UpgradeCard("gigachad_heart", "GIGACHAD HEART", RARE, 3, Effect.MAX_LIFE, 1, 0),
            new UpgradeCard("shield_core", "SHIELD CORE", RARE, 3, Effect.SHIELD, 8, 4),
            new UpgradeCard("boss_slayer", "BOSS SLAYER", RARE, 5, Effect.BOSS_DAMAGE, 0.20, 0),
            // Epic
            new UpgradeCard("meme_overdrive", "MEME OVERDRIVE", EPIC, 3, Effect.OVERDRIVE, 0.88, 0),
            new UpgradeCard("tung_fury", "TUNG TUNG FURY", EPIC, 3, Effect.FURY, 0.30, 0.08)
    ));
}
