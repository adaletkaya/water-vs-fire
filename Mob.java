import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.GeneralPath;
import java.util.HashSet;
import java.util.Set;

/**
 * Mob: Oyundaki minik su damlacıklarını ve minik ateş toplarını temsil eder.
 * Rakip alana geçince yarı hıza düşer; bölme (÷) levhasından geçince yarı boya iner ve 2 can alır.
 */
public class Mob {
    public enum Team {
        WATER, FIRE
    }

    private final Team team;
    private double x;
    private double y;
    private final double vx;
    private double vy;
    private double sizeScale = 1.0;
    private int damage = GameConfig.MOB_BASE_DAMAGE; // Normalde 4 can alır
    private boolean alive = true;
    private double animPhase;
    private final Set<Integer> passedGateIds = new HashSet<>();

    public Mob(Team team, double x, double y, double vx, double vy) {
        this.team = team;
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
        this.animPhase = Math.random() * Math.PI * 2;
    }

    public void applyDivide(int divisor) {
        this.sizeScale = Math.max(0.5, this.sizeScale / divisor);
        this.damage = Math.max(1, this.damage / divisor);
    }

    public double getRadius() {
        return GameConfig.MOB_RADIUS * sizeScale;
    }

    public int getDamage() {
        return damage;
    }

    public void update() {
        // Toplar rakip alana geçince yarı hıza düşer
        boolean inEnemyTerritory = (team == Mob.Team.WATER && x > GameConfig.MID_X)
                || (team == Mob.Team.FIRE && x < GameConfig.MID_X);
        double speedFactor = inEnemyTerritory ? 0.5 : 1.0;

        x += vx * speedFactor;
        y += vy * speedFactor;
        animPhase += 0.18 * speedFactor;

        // Üst ve alt sınırlardan sekme (oyun alanı içinde kalır)
        double r = getRadius();
        double minY = GameConfig.PLAYFIELD_TOP + r;
        double maxY = GameConfig.PLAYFIELD_BOTTOM - r;
        if (y < minY) {
            y = minY;
            vy = Math.abs(vy);
        } else if (y > maxY) {
            y = maxY;
            vy = -Math.abs(vy);
        }
    }

    public boolean hasPassedGate(int gateId) {
        return passedGateIds.contains(gateId);
    }

    public void markGatePassed(int gateId) {
        passedGateIds.add(gateId);
    }

    public void copyPassedGatesFrom(Mob other) {
        this.passedGateIds.addAll(other.passedGateIds);
    }

    public Team getTeam() {
        return team;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getVx() {
        return vx;
    }

    public boolean isAlive() {
        return alive;
    }

    public void kill() {
        this.alive = false;
    }

    public boolean collidesWith(Mob other) {
        double dx = this.x - other.x;
        double dy = this.y - other.y;
        double minDist = this.getRadius() + other.getRadius();
        return (dx * dx + dy * dy) <= (minDist * minDist);
    }

    public void draw(Graphics2D g2d) {
        int r = Math.max(5, (int) Math.round(getRadius()));
        double bob = Math.sin(animPhase) * 1.5;
        int cx = (int) x;
        int cy = (int) (y + bob);

        if (team == Team.WATER) {
            drawWaterDroplet(g2d, cx, cy, r);
        } else {
            drawFireBall(g2d, cx, cy, r);
        }
    }

    private void drawWaterDroplet(Graphics2D g2d, int cx, int cy, int r) {
        // Su damlası şekli
        GeneralPath drop = new GeneralPath();
        drop.moveTo(cx, cy - r - 3);
        drop.curveTo(cx + r + 2, cy - 2, cx + r + 1, cy + r, cx, cy + r);
        drop.curveTo(cx - r - 1, cy + r, cx - r - 2, cy - 2, cx, cy - r - 3);
        drop.closePath();

        g2d.setColor(GameConfig.WATER_PRIMARY);
        g2d.fill(drop);

        g2d.setColor(new Color(1, 87, 155));
        g2d.setStroke(new BasicStroke(1.5f));
        g2d.draw(drop);

        // Parlama efekti
        g2d.setColor(GameConfig.WATER_HIGHLIGHT);
        g2d.fillOval(cx - r / 2, cy - r / 3, Math.max(2, r / 3), Math.max(3, r / 2));

        // Sevimli gözler (sağa bakar)
        int eyeSize = Math.max(3, (int) Math.round(5 * sizeScale));
        int pupilSize = Math.max(1, (int) Math.round(2 * sizeScale));
        g2d.setColor(Color.WHITE);
        g2d.fillOval(cx - 1, cy - 2, eyeSize, eyeSize);
        g2d.fillOval(cx + Math.max(2, (int) (4 * sizeScale)), cy - 2, eyeSize, eyeSize);
        g2d.setColor(Color.BLACK);
        g2d.fillOval(cx + 1, cy - 1, pupilSize, pupilSize + 1);
        g2d.fillOval(cx + Math.max(3, (int) (6 * sizeScale)), cy - 1, pupilSize, pupilSize + 1);
    }

    private void drawFireBall(Graphics2D g2d, int cx, int cy, int r) {
        // Alev şekli
        GeneralPath flame = new GeneralPath();
        flame.moveTo(cx, cy - r - 4);
        flame.curveTo(cx + r + 3, cy - 4, cx + r + 1, cy + r, cx, cy + r);
        flame.curveTo(cx - r - 1, cy + r, cx - r - 3, cy - 4, cx, cy - r - 4);
        flame.closePath();

        g2d.setColor(GameConfig.FIRE_PRIMARY);
        g2d.fill(flame);

        // İç sarı çekirdek
        g2d.setColor(GameConfig.FIRE_HIGHLIGHT);
        g2d.fillOval(cx - r / 2, cy - r / 4, r, r);

        g2d.setColor(new Color(191, 54, 12));
        g2d.setStroke(new BasicStroke(1.5f));
        g2d.draw(flame);

        // Sevimli gözler (sola bakar)
        int eyeSize = Math.max(3, (int) Math.round(5 * sizeScale));
        int pupilSize = Math.max(1, (int) Math.round(2 * sizeScale));
        int eyeOffset = Math.max(4, (int) (8 * sizeScale));
        g2d.setColor(Color.WHITE);
        g2d.fillOval(cx - eyeOffset, cy - 2, eyeSize, eyeSize);
        g2d.fillOval(cx - Math.max(2, (int) (3 * sizeScale)), cy - 2, eyeSize, eyeSize);
        g2d.setColor(Color.BLACK);
        g2d.fillOval(cx - eyeOffset + 1, cy - 1, pupilSize, pupilSize + 1);
        g2d.fillOval(cx - Math.max(1, (int) (2 * sizeScale)), cy - 1, pupilSize, pupilSize + 1);
    }
}