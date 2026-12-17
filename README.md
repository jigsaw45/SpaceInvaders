# Space Invaders — Tung Tung Tung Sahur Roguelite

A Swing remake of the original Java Space Invaders project: endless waves,
a drum-wielding boss, and a persistent roguelite **Meme Shop**.

## Run it

```bash
./run.sh
```

or manually:

```bash
mkdir -p out
javac -d out src/*.java
java -cp out SpaceInvaders
```

Requires a JDK (8+; tested with IntelliJ's bundled JDK 25) and a desktop
environment. Images, `leaderboard.txt` and `profile.txt` are loaded from the
repository root, so run the game from this folder.

## Controls

| Key | Action |
| --- | --- |
| `A` / `D` or `←` / `→` | Move |
| `Space` | Fire (hold for auto-fire) |
| `P` / `Esc` | Pause |
| `M` | Mute / unmute (during play) |
| `Enter` | Start / confirm / buy |
| `Tab` | Open the Meme Shop (menu or game-over) |
| `↑` / `↓` or `W` / `S` | Navigate the shop |
| `R` | Retry from the game-over screen |
| `Q` | Quit to menu while paused |

On the title screen you can type a pilot name (up to 10 characters) before
pressing `Enter`.

## Roguelite loop

- Every run starts fresh, but **Meme Coins** and permanent upgrades persist in
  `profile.txt`.
- Coins are awarded at the end of a run from score, bosses defeated, survival
  time, and 1 / 3 / 5-minute milestone bonuses.
- Spend coins in the **Meme Shop** (`Tab`) on 10 permanent upgrades. Each has
  multiple levels except the two one-off unlocks.
- Difficulty ramps continuously: waves every 20 seconds, faster and tougher
  enemies, more spawns, more tanks/divers, and escalating bosses. A good run
  should last roughly **5–10 minutes**; upgrades let you push deeper.
- The first Tung Tung arrives at 4,000 points or 60 seconds. Later bosses come
  faster, hit harder and have more health.

## Permanent upgrades

| Meme | Effect per level | Max |
| --- | --- | --- |
| Sigma Speed | +6% move speed | 5 |
| Rapid Rizz | −5% fire cooldown | 5 |
| Gigachad Hull | +1 starting life | 3 |
| Skibidi Shield | +2s starting shield | 5 |
| Tung Tung Training | +12% boss damage | 5 |
| Ohio Overclock | +10% meme coins | 5 |
| Meme Magnet | +4% power-up drop chance | 4 |
| Fanum Tax Evasion | −8% shop prices | 3 |
| Plot Armor | Revive once per run with 2 lives | 1 |
| Lucky Loadout | Start with a random power-up | 1 |

## What's new since the original

- **Tung Tung Tung Sahur actually spawns and is visible.** The old code loaded
  `something.jpeg`, which does not exist; the boss now uses
  `Tung-Tung-Tung-Sahur-Transparent-HQ.png`.
- **Boss fight**: entrance animation, health bar, aimed shots, three-way
  spreads, drum-beat bursts, and an enraged phase below 35% health.
- **Easier opening**: 4 starting lives, a free 8-second starting shield, no
  enemy fire for the first 10 seconds, gentler early spawns, and divers/tanks
  arrive later.
- **Endless scaling**: enemy speed, HP, bullet speed and spawn pressure keep
  climbing with the wave; bosses get faster and tougher.
- **In-run momentum**: fire rate improves slightly each wave and after every
  boss, while the 1/3/5-minute milestones heal +1 life and pay bonus coins.
- **Enemy types**: grunts, weaving divers and armoured tanks.
- **Power-ups**: rapid fire, triple shot, shields and extra lives.
- **Combo multiplier** for fast consecutive kills.
- **Particles, screen shake, score pop-ups, parallax starfield and flashes.**
- **Procedural sound effects** (no audio files) synthesised at runtime.
- **Title, shop, pause and game-over screens**, plus a persistent top-8
  leaderboard.

## Meme Shop icons (included)

All **10 upgrade icons** are included in `memes/` as 128 × 128 transparent
PNGs, sourced from recent trends and classic memes (67, Ohio, Jimothy the
Raccoon, Tralalero Tralala, Skibidi Toilet, GigaChad, Fanum, John Pork and
more). The shop header also shows a `memes/shopkeeper.png` avatar (Jimothy the
Raccoon). You can replace any PNG with your own art using the same filename;
missing icons fall back to coloured initials. See `memes/README.md` and
`memes/CREDITS.md`.

## Project layout

```
src/
  SpaceInvaders.java   entry point
  GamePanel.java       game loop, states, shop, collisions, HUD and drawing
  MetaProgress.java    persistent coins / upgrades / best-run profile
  Player.java          ship movement and upgrade-aware timers
  Enemy.java           grunt / diver / tank invaders with wave scaling
  Boss.java            Tung Tung Tung Sahur
  Bullet.java          player projectiles
  EnemyBullet.java     hostile projectiles
  PowerUp.java         collectable drops
  Particle.java        explosion sparks
  FloatingText.java    score pop-ups
  Sound.java           procedural sound effects
  Sprite.java          image loading with fallbacks
memes/
  README.md            icon filenames and specs
```
