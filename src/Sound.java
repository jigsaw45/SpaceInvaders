import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Tiny procedural sound engine. No audio files needed: every effect is
 * synthesised on a single background thread. Failures (headless machines,
 * missing audio device) are silently ignored.
 */
public final class Sound {

    private static final ExecutorService POOL = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "sfx");
        t.setDaemon(true);
        return t;
    });

    private static final AudioFormat FORMAT = new AudioFormat(44100f, 16, 1, true, false);

    private static volatile boolean enabled = true;
    private static volatile boolean broken = false;

    private Sound() {
    }

    public static void toggle() {
        enabled = !enabled;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static void shoot() {
        tone(920, 560, 55, 0.05, 0.0);
    }

    public static void enemyHit() {
        tone(240, 150, 60, 0.05, 0.30);
    }

    public static void explosion() {
        tone(190, 45, 210, 0.09, 0.85);
    }

    public static void playerHit() {
        tone(320, 80, 320, 0.11, 0.55);
    }

    public static void shieldBreak() {
        tone(1000, 220, 240, 0.09, 0.35);
    }

    public static void powerUp() {
        tone(620, 1320, 170, 0.09, 0.0);
    }

    public static void wave() {
        tone(480, 880, 140, 0.06, 0.0);
    }

    public static void bossWarn() {
        tone(120, 85, 850, 0.11, 0.25);
    }

    public static void bossShoot() {
        tone(180, 120, 90, 0.06, 0.30);
    }

    public static void bossHit() {
        tone(340, 240, 55, 0.04, 0.20);
    }

    public static void bossDefeat() {
        tone(760, 50, 1000, 0.13, 0.55);
    }

    public static void gameOver() {
        tone(420, 65, 1100, 0.12, 0.25);
    }

    private static void tone(final double startFreq, final double endFreq, final int millis,
                             final double volume, final double noiseMix) {
        if (!enabled || broken) return;

        POOL.submit(() -> play(startFreq, endFreq, millis, volume, noiseMix));
    }

    private static void play(double startFreq, double endFreq, int millis,
                             double volume, double noiseMix) {
        if (broken) return;

        int sampleCount = (int) (44100 * millis / 1000.0);
        if (sampleCount <= 0) return;

        byte[] buffer = new byte[sampleCount * 2];
        Random random = new Random();
        double phase = 0;

        for (int i = 0; i < sampleCount; i++) {
            double progress = i / (double) sampleCount;
            double frequency = startFreq + (endFreq - startFreq) * progress;
            phase += 2 * Math.PI * frequency / 44100.0;

            double envelope = Math.pow(1 - progress, 1.7);
            double sine = Math.sin(phase);
            double square = Math.signum(sine) * 0.35 + sine * 0.65;

            double sample = square;
            if (noiseMix > 0) {
                sample = sample * (1 - noiseMix) + (random.nextDouble() * 2 - 1) * noiseMix;
            }

            int value = (int) (sample * envelope * volume * Short.MAX_VALUE);
            buffer[i * 2] = (byte) (value & 0xff);
            buffer[i * 2 + 1] = (byte) ((value >> 8) & 0xff);
        }

        try (SourceDataLine line = AudioSystem.getSourceDataLine(FORMAT)) {
            line.open(FORMAT);
            line.start();
            line.write(buffer, 0, buffer.length);
            line.drain();
        } catch (Exception ignored) {
            broken = true;
        }
    }
}
