import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * SoundManager: Synthesizes simple sound effects using javax.sound.sampled
 * with rate limiting to keep gameplay smooth on all systems (including macOS).
 */
public class SoundManager {
    private static boolean muted = false;
    private static long lastSplashMs = 0;

    public static boolean isMuted() {
        return muted;
    }

    public static void toggleMute() {
        muted = !muted;
    }

    public static void playWaterSpawn() {
        playToneAsync(520, 60, 0.10);
    }

    public static void playFireSpawn() {
        playToneAsync(330, 60, 0.10);
    }

    public static void playGateBonus() {
        playToneAsync(760, 80, 0.14);
    }

    public static void playGatePenalty() {
        playToneAsync(210, 100, 0.14);
    }

    public static void playSplash() {
        long now = System.currentTimeMillis();
        if (now - lastSplashMs < 75) return; // Prevents audio thread lag during big clashes
        lastSplashMs = now;
        playToneAsync(420, 45, 0.07);
    }

    public static void playTsunami() {
        new Thread(() -> {
            if (muted) return;
            playToneSync(380, 70, 0.16);
            playToneSync(540, 80, 0.18);
            playToneSync(720, 140, 0.20);
        }).start();
    }

    public static void playVictory() {
        new Thread(() -> {
            if (muted) return;
            playToneSync(523, 120, 0.16);
            playToneSync(659, 120, 0.16);
            playToneSync(784, 220, 0.20);
        }).start();
    }

    private static void playToneAsync(int hz, int durationMs, double volume) {
        if (muted) return;
        new Thread(() -> playToneSync(hz, durationMs, volume)).start();
    }

    private static void playToneSync(int hz, int durationMs, double volume) {
        if (muted) return;
        try {
            float sampleRate = 16000f;
            AudioFormat af = new AudioFormat(sampleRate, 8, 1, true, false);
            try (SourceDataLine sdl = AudioSystem.getSourceDataLine(af)) {
                sdl.open(af);
                sdl.start();
                int numSamples = (int) (durationMs * sampleRate / 1000);
                byte[] buf = new byte[numSamples];
                for (int i = 0; i < numSamples; i++) {
                    double angle = 2.0 * Math.PI * i * hz / sampleRate;
                    double fade = 1.0 - ((double) i / numSamples);
                    buf[i] = (byte) (Math.sin(angle) * 127.0 * volume * fade);
                }
                sdl.write(buf, 0, buf.length);
                sdl.drain();
            }
        } catch (Exception ignored) {
        }
    }
}