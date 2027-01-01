package campusnav.ui;

import campusnav.Icons;
import campusnav.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

/** Short message that pops up above the dock and fades away. */
public class Toast extends JComponent {

    public static final int INFO = 0, OK = 1, WARN = 2;
    private String text = "";
    private int kind;
    private long at;
    private static final double LIFE = 2.8;

    public Toast() { setOpaque(false); }

    public void show(String text, int kind) {
        this.text = text;
        this.kind = kind;
        at = System.nanoTime();
    }

    @Override public boolean contains(int x, int y) { return false; }

    @Override
    protected void paintComponent(Graphics g0) {
        double t = (System.nanoTime() - at) / 1e9;
        if (at == 0 || t > LIFE) return;
        float a = (float) Math.min(1, Math.min(t / 0.25, (LIFE - t) / 0.4));
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        g.setFont(Theme.font(Font.BOLD, 13f));
        int tw = g.getFontMetrics().stringWidth(text) + 66;
        int w = getWidth(), h = 44;
        double x = (w - tw) / 2.0, y = 4 + (1 - Theme.easeOutBack(Math.min(1f, (float) (t / 0.35)))) * 20;
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Theme.clamp(a, 0, 1)));
        g.setColor(new Color(0, 0, 0, 60));
        g.fill(new RoundRectangle2D.Double(x, y + 4, tw, h, h, h));
        g.setColor(Theme.NAVY_DEEP);
        g.fill(new RoundRectangle2D.Double(x, y, tw, h, h, h));
        Color acc = kind == OK ? Theme.GREEN : kind == WARN ? Theme.RED : Theme.GOLD;
        g.setColor(acc);
        g.fill(new Ellipse2D.Double(x + 8, y + 8, 28, 28));
        Icons.paint(g, kind == OK ? "check" : kind == WARN ? "barrier" : "compass", x + 22, y + 22, 15, Theme.NAVY_DEEP);
        g.setColor(Color.WHITE);
        g.drawString(text, (float) (x + 46), (float) (y + 27));
        // life bar
        g.setColor(Theme.alpha(acc, 0.8f));
        double lw = (tw - 60) * (1 - t / LIFE);
        g.fill(new RoundRectangle2D.Double(x + 46, y + h - 6, Math.max(0, lw), 2.5, 3, 3));
        g.dispose();
    }
}
