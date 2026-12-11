import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

/**
 * Gate: Compact math signs (*2, +4, -10, ÷2) centered in the middle of the arena.
 */
public class Gate {
    private static int nextId = 1;

    public static final int GATE_WIDTH = 46;
    public static final int GATE_HEIGHT = 64;

    private final int id;
    private final double x;
    private double y;
    private final int width = GATE_WIDTH;
    private final int height = GATE_HEIGHT;
    private double vy;

    private final GateOperation operation;
    private final int value;

    private long lastWaterAddMs = 0;
    private long lastFireAddMs = 0;
    private static final long ADD_COOLDOWN_MS = 1100;

    private int remainingSubtract;
    private int waterDivideCounter = 0;
    private int fireDivideCounter = 0;

    public Gate(double x, double y, GateOperation operation, int value, double vy) {
        this.id = nextId++;
        this.x = x;
        this.y = y;
        this.operation = operation;
        this.value = value;
        this.vy = vy;
        this.remainingSubtract = (operation == GateOperation.SUBTRACT) ? value : 0;
    }

    public void update(boolean shouldMove) {
        if (!shouldMove || vy == 0) return;
        y += vy;
        int minY = GameConfig.PLAYFIELD_TOP + 10;
        int maxY = GameConfig.PLAYFIELD_BOTTOM - height - 10;
        if (y < minY) {
            y = minY;
            vy = Math.abs(vy);
        } else if (y > maxY) {
            y = maxY;
            vy = -Math.abs(vy);
        }
    }

    public boolean intersects(Mob mob) {
        double mx = mob.getX();
        double my = mob.getY();
        double r = mob.getRadius();
        return mx + r >= x && mx - r <= x + width && my + r >= y && my - r <= y + height;
    }

    public boolean canTriggerAdd(Mob.Team team, long now) {
        if (team == Mob.Team.WATER) {
            if (now - lastWaterAddMs >= ADD_COOLDOWN_MS) {
                lastWaterAddMs = now;
                return true;
            }
            return false;
        } else {
            if (now - lastFireAddMs >= ADD_COOLDOWN_MS) {
                lastFireAddMs = now;
                return true;
            }
            return false;
        }
    }

    public boolean consumeSubtract() {
        if (remainingSubtract > 0) {
            remainingSubtract--;
            return true;
        }
        return false;
    }

    public boolean isExhausted() {
        return operation == GateOperation.SUBTRACT && remainingSubtract <= 0;
    }

    public boolean shouldSurviveDivide(Mob.Team team) {
        if (team == Mob.Team.WATER) {
            waterDivideCounter++;
            return (waterDivideCounter % value) == 1;
        } else {
            fireDivideCounter++;
            return (fireDivideCounter % value) == 1;
        }
    }

    public int getId() {
        return id;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public GateOperation getOperation() {
        return operation;
    }

    public int getValue() {
        return value;
    }

    public boolean isPositive() {
        return operation == GateOperation.MULTIPLY || operation == GateOperation.ADD;
    }

    public void draw(Graphics2D g2d) {
        Color bgColor;
        Color borderColor;
        switch (operation) {
            case MULTIPLY:
            case ADD:
                bgColor = new Color(232, 245, 233);
                borderColor = GameConfig.GATE_POSITIVE;
                break;
            case SUBTRACT:
                bgColor = new Color(255, 235, 238);
                borderColor = GameConfig.GATE_NEGATIVE;
                break;
            case DIVIDE:
            default:
                bgColor = new Color(243, 229, 245);
                borderColor = GameConfig.GATE_DIVIDE;
                break;
        }

        // Compact sign posts
        g2d.setColor(new Color(90, 98, 110));
        g2d.fillRect((int) (x + width / 2.0 - 2), (int) y - 5, 4, 6);
        g2d.fillRect((int) (x + width / 2.0 - 2), (int) (y + height - 1), 4, 6);

        // Sign board
        RoundRectangle2D rect = new RoundRectangle2D.Double(x, y, width, height, 12, 12);
        g2d.setColor(bgColor);
        g2d.fill(rect);

        g2d.setColor(borderColor);
        g2d.setStroke(new BasicStroke(2.5f));
        g2d.draw(rect);

        String label = (operation == GateOperation.SUBTRACT)
                ? ("-" + remainingSubtract)
                : operation.format(value);

        g2d.setFont(GameConfig.FONT_GATE);
        FontMetrics fm = g2d.getFontMetrics();
        int textX = (int) (x + (width - fm.stringWidth(label)) / 2.0);
        int textY = (int) (y + (height + fm.getAscent()) / 2.0 - 3);
        g2d.drawString(label, textX, textY);
    }
}