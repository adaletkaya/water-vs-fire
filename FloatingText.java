import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;

/**
 * FloatingText: Ekranda çarpma/toplama/söndürme anında yukarı süzülüp kaybolan
 * geri bildirim yazılarıdır (örneğin "*2!", "+4!", "-1!").
 */
public class FloatingText {
    private double x;
    private double y;
    private final String text;
    private final Color color;
    private int life = 45; // Kare (frame) cinsinden ömür
    private final int maxLife = 45;

    private static final Font POPUP_FONT = new Font("SansSerif", Font.BOLD, 18);

    public FloatingText(double x, double y, String text, Color color) {
        this.x = x;
        this.y = y;
        this.text = text;
        this.color = color;
    }

    public void update() {
        y -= 1.1;
        life--;
    }

    public boolean isAlive() {
        return life > 0;
    }

    public void draw(Graphics2D g2d) {
        float alpha = Math.max(0f, (float) life / maxLife);
        AlphaComposite oldComp = (AlphaComposite) g2d.getComposite();
        g2d.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g2d.setFont(POPUP_FONT);

        // Okunabilirlik için hafif koyu gölge
        g2d.setColor(new Color(0, 0, 0, 120));
        g2d.drawString(text, (int) x + 1, (int) y + 1);

        g2d.setColor(color);
        g2d.drawString(text, (int) x, (int) y);
        g2d.setComposite(oldComp);
    }
}