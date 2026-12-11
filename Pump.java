import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.RoundRectangle2D;

/**
 * Pump: Oyuncuların yukarı-aşağı hareket ettirip içinden su veya ateş doğurduğu pompadır.
 * Su pompası tamamen mavi yansımalı, ateş pompası tamamen kırmızı yansımalıdır.
 * 50 savunma ile yavaşça turuncu renkte dolar; tamamen dolunca turuncu parlayarak ulti hazır olur.
 */
public class Pump {
    private final Mob.Team team;
    private final double x;
    private double y;
    private long lastSpawnTimeMs = 0;
    private int ultiCharge = 0;

    public Pump(Mob.Team team, double x, double y) {
        this.team = team;
        this.x = x;
        this.y = y;
    }

    public void moveUp() {
        y -= GameConfig.PUMP_SPEED;
        double minY = GameConfig.PLAYFIELD_TOP + GameConfig.PUMP_HEIGHT / 2.0 + 6;
        if (y < minY) y = minY;
    }

    public void moveDown() {
        y += GameConfig.PUMP_SPEED;
        double maxY = GameConfig.PLAYFIELD_BOTTOM - GameConfig.PUMP_HEIGHT / 2.0 - 6;
        if (y > maxY) y = maxY;
    }

    public boolean canSpawn(long now) {
        return (now - lastSpawnTimeMs) >= GameConfig.SPAWN_COOLDOWN_MS;
    }

    public void markSpawned(long now) {
        this.lastSpawnTimeMs = now;
    }

    public void addDefenseCharge() {
        if (ultiCharge < GameConfig.ULTI_MAX_CHARGE) {
            ultiCharge++;
        }
    }

    public boolean isUltiReady() {
        return ultiCharge >= GameConfig.ULTI_MAX_CHARGE;
    }

    public void consumeUlti() {
        ultiCharge = 0;
    }

    public void resetUlti() {
        ultiCharge = 0;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public void setY(double y) {
        this.y = y;
    }

    public double getSpawnX() {
        return (team == Mob.Team.WATER)
                ? (x + GameConfig.PUMP_WIDTH / 2.0 + 10)
                : (x - GameConfig.PUMP_WIDTH / 2.0 - 10);
    }

    public void draw(Graphics2D g2d, long now) {
        int w = GameConfig.PUMP_WIDTH;
        int h = GameConfig.PUMP_HEIGHT;
        int left = (int) (x - w / 2.0);
        int top = (int) (y - h / 2.0);

        boolean ready = isUltiReady();

        // Takıma göre tamamen mavi veya tamamen kırmızı yansımalı renkler (ulti dolunca turuncu)
        Color baseDark;
        Color baseBright;
        Color glowColor;
        Color reflectionColor;

        if (ready) {
            baseDark = new Color(230, 81, 0);
            baseBright = GameConfig.ULTI_ORANGE;
            glowColor = new Color(255, 167, 38, 120);
            reflectionColor = new Color(255, 224, 130, 175);
        } else if (team == Mob.Team.WATER) {
            baseDark = new Color(1, 87, 155);
            baseBright = new Color(3, 169, 244);
            glowColor = new Color(41, 182, 246, 95);
            reflectionColor = new Color(179, 229, 252, 165);
        } else {
            baseDark = new Color(183, 28, 28);
            baseBright = new Color(244, 67, 54);
            glowColor = new Color(239, 83, 80, 95);
            reflectionColor = new Color(255, 171, 145, 165);
        }

        // Dış yansıma / parlama halesi
        g2d.setColor(glowColor);
        g2d.fillRoundRect(left - 5, top - 5, w + 10, h + 10, 16, 16);

        // Pompa namlusu (gövdeyle aynı tonda)
        g2d.setColor(baseDark);
        if (team == Mob.Team.WATER) {
            g2d.fillRoundRect(left + w - 4, (int) (y - 7), 14, 14, 5, 5);
            g2d.setColor(reflectionColor);
            g2d.fillRoundRect(left + w - 2, (int) (y - 5), 10, 4, 3, 3);
        } else {
            g2d.fillRoundRect(left - 10, (int) (y - 7), 14, 14, 5, 5);
            g2d.setColor(reflectionColor);
            g2d.fillRoundRect(left - 8, (int) (y - 5), 10, 4, 3, 3);
        }

        // Pompa ana gövdesi (gradyanlı mavi veya kırmızı)
        RoundRectangle2D body = new RoundRectangle2D.Double(left, top, w, h, 12, 12);
        GradientPaint bodyGrad = new GradientPaint(left, top, baseBright, left + w, top + h, baseDark);
        g2d.setPaint(bodyGrad);
        g2d.fill(body);

        // 50 savunma ile alttan yukarı yavaşça turuncu renkte dolan ulti göstergesi (yazı yok)
        if (ultiCharge > 0 && !ready) {
            double fillRatio = Math.min(1.0, (double) ultiCharge / GameConfig.ULTI_MAX_CHARGE);
            int fillH = (int) Math.round(h * fillRatio);
            int fillY = top + h - fillH;

            Shape oldClip = g2d.getClip();
            g2d.setClip(body);
            g2d.setColor(GameConfig.ULTI_ORANGE);
            g2d.fillRect(left, fillY, w, fillH);
            g2d.setClip(oldClip);
        }

        // Parlak cam/metal yansıma şeridi
        g2d.setColor(reflectionColor);
        g2d.fillRoundRect(left + 4, top + 4, 7, h - 10, 6, 6);

        // Dış çerçeve
        if (ready) {
            double pulse = 0.5 + 0.5 * Math.sin(now * 0.01);
            g2d.setColor(new Color(255, 224, 130, (int) (180 + 75 * pulse)));
            g2d.setStroke(new BasicStroke(2.8f));
        } else {
            g2d.setColor(baseDark.darker());
            g2d.setStroke(new BasicStroke(2.0f));
        }
        g2d.draw(body);

        // İnce atış bekleme (cooldown) çizgisi
        double ratio = Math.min(1.0, (double) (now - lastSpawnTimeMs) / GameConfig.SPAWN_COOLDOWN_MS);
        g2d.setColor(new Color(255, 255, 255, 190));
        g2d.fillRect(left + 5, top + h - 5, (int) ((w - 10) * ratio), 2);
    }
}