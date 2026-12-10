# Space Invaders — Tung Tung Tung Sahur Edition

A Swing remake of the original Java Space Invaders project, now with a
drum-wielding final boss: **Tung Tung Tung Sahur**.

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
environment. Images and `leaderboard.txt` are loaded from the repository root,
so run the game from this folder.

## Controls

| Key | Action |
| --- | --- |
| `A` / `D` or `←` / `→` | Move |
| `Space` | Fire (hold for auto-fire) |
| `P` / `Esc` | Pause |
| `M` | Mute / unmute (during play) |
| `Enter` | Start / confirm |
| `R` | Retry from the game-over screen |
| `Q` | Quit to menu while paused |

On the title screen you can type a pilot name (up to 10 characters) before
pressing `Enter`.

## What's new

- **Tung Tung Tung Sahur actually spawns and is visible.** The old code loaded
  `something.jpeg`, which does not exist; the boss now uses
  `Tung-Tung-Tung-Sahur-Transparent-HQ.png`.
- **Boss fight**: entrance animation, health bar, aimed shots, three-way
  spreads, 8–11 pellet drum-beat bursts, and an enraged phase below 40% health.
  The first Tung Tung arrives at 1,000 points or after 35 seconds, whichever
  comes first.
- **Endless boss ladder**: each Tung Tung is tougher, faster and worth more.
- **Enemy types**: grunts, weaving divers and armoured tanks.
- **Power-ups**: rapid fire, triple shot, shields and extra lives.
- **Combo multiplier** for fast consecutive kills.
- **Shields and invulnerability frames** so one bad frame doesn't cost a life.
- **Particles, screen shake, score pop-ups, parallax starfield and flashes.**
- **Procedural sound effects** (no audio files) synthesised at runtime.
- **Title, pause and game-over screens**, plus a persistent top-8 leaderboard.
- **Robust asset loading** with fallbacks, and malformed leaderboard rows are
  skipped instead of crashing the game.

## Project layout

```
src/
  SpaceInvaders.java   entry point
  GamePanel.java       game loop, states, collisions, HUD and drawing
  Player.java          ship movement and power-up timers
  Enemy.java           grunt / diver / tank invaders
  Boss.java            Tung Tung Tung Sahur
  Bullet.java          player projectiles
  EnemyBullet.java     hostile projectiles
  PowerUp.java         collectable drops
  Particle.java        explosion sparks
  FloatingText.java    score pop-ups
  Sound.java           procedural sound effects
  Sprite.java          image loading with fallbacks
```
