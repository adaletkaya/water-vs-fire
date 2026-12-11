import java.awt.Color;
import java.awt.Font;

/**
 * GameConfig: Holds all constant game settings (dimensions, colors, speeds, HP).
 */
public class GameConfig {

    // Window Dimensions
    public static final int PANEL_WIDTH = 1200;
    public static final int PANEL_HEIGHT = 700;
    public static final int HUD_HEIGHT = 64;
    public static final int PLAYFIELD_TOP = HUD_HEIGHT + 16;
    public static final int PLAYFIELD_BOTTOM = PANEL_HEIGHT - 20;

    // Split Screen Center & Positions
    public static final int MID_X = PANEL_WIDTH / 2;
    public static final int BASE_WIDTH = 72;
    public static final int WATER_PUMP_X = 98;
    public static final int FIRE_PUMP_X = PANEL_WIDTH - 98;

    // Game Loop (60 FPS ~ 16ms)
    public static final int TIMER_DELAY_MS = 16;

    // Pump Settings
    public static final int PUMP_WIDTH = 32;
    public static final int PUMP_HEIGHT = 42;
    public static final double PUMP_SPEED = 6.0;
    public static final long SPAWN_COOLDOWN_MS = 220;

    // Ulti (Tsunami) Settings
    public static final int ULTI_MAX_CHARGE = 50;
    public static final int ULTI_TSUNAMI_COUNT = 20;
    public static final Color ULTI_ORANGE = new Color(255, 145, 0);
    public static final Color ULTI_ORANGE_GLOW = new Color(255, 200, 60);

    // Mob Settings
    public static final int MOB_RADIUS = 14;
    public static final int MOB_BASE_DAMAGE = 4;
    public static final double MOB_SPEED = 3.2;
    public static final int MAX_MOBS_PER_TEAM = 120;

    // Base HP
    public static final int MAX_BASE_HP = 100;

    // Color Palette
    public static final Color WATER_BG_LIGHT = new Color(227, 245, 255);
    public static final Color WATER_BG_DARK = new Color(187, 228, 252);
    public static final Color WATER_PRIMARY = new Color(2, 136, 209);
    public static final Color WATER_HIGHLIGHT = new Color(129, 212, 250);

    public static final Color FIRE_BG_LIGHT = new Color(255, 243, 224);
    public static final Color FIRE_BG_DARK = new Color(255, 213, 184);
    public static final Color FIRE_PRIMARY = new Color(230, 74, 25);
    public static final Color FIRE_HIGHLIGHT = new Color(255, 183, 77);

    public static final Color HUD_BG = new Color(30, 41, 59);
    public static final Color GATE_POSITIVE = new Color(46, 125, 50);
    public static final Color GATE_NEGATIVE = new Color(198, 40, 40);
    public static final Color GATE_DIVIDE = new Color(106, 27, 154);

    // Fonts
    public static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 34);
    public static final Font FONT_SUBTITLE = new Font("SansSerif", Font.BOLD, 20);
    public static final Font FONT_HUD = new Font("SansSerif", Font.BOLD, 16);
    public static final Font FONT_GATE = new Font("SansSerif", Font.BOLD, 19);
    public static final Font FONT_SMALL = new Font("SansSerif", Font.PLAIN, 14);

    // Difficulty Levels (Easy, Medium, Hard)
    public enum Difficulty {
        EASY("Easy", 1900, false),
        MEDIUM("Medium", 1400, true),
        HARD("Hard", 1000, true);

        public final String label;
        public final long aiSpawnIntervalMs;
        public final boolean gatesMove;

        Difficulty(String label, long aiSpawnIntervalMs, boolean gatesMove) {
            this.label = label;
            this.aiSpawnIntervalMs = aiSpawnIntervalMs;
            this.gatesMove = gatesMove;
        }
    }

    // Game Modes
    public enum GameMode {
        VS_AI("1 Player (vs AI)"),
        TWO_PLAYER("2 Players (Same Keyboard)");

        public final String label;

        GameMode(String label) {
            this.label = label;
        }
    }
}