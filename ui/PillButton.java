package campusnav.ui;

import campusnav.Anim;
import campusnav.Icons;
import campusnav.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/** Rounded action button with a light sheen that sweeps across on hover and a soft press. */
public class PillButton extends JComponent {

    public static final int PRIMARY = 0, SECONDARY = 1, DANGER = 2, DARK = 3;

    private String text;
    private final String icon;
    private final int style;
    private final Runnable action;
    private boolean inside;
    private long hoverAt;
    private final Anim hover = new Anim(0, 10), press = new Anim(0, 20);

    public PillButton(String text, String icon, int style, Runnable action) {
        this.text = text;
        this.icon = icon;
        this.style = style;
        this.action = action;
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { inside = true; hover.to(1); hoverAt = System.nanoTime(); }
            @Override public void mouseExited(MouseEvent e) { inside = false; hover.to(0); press.to(0); }
            @Override public void mousePressed(MouseEvent e) { if (isEnabled()) press.to(1); }
            @Override public void mouseReleased(MouseEvent e) {
                press.to(0);
                if (inside && isEnabled() && action != null) action.run();
            }
        });
    }

    public void setText(String t) { text = t; }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        int w = getWidth(), h = getHeight();
        float hv = hover.get(), pr = press.get();
        if (!isEnabled()) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.45f));
        double sc = 1 - 0.05 * pr;
        g.translate(w / 2.0, h / 2.0);
        g.scale(sc, sc);
        g.translate(-w / 2.0, -h / 2.0);
        double lift = hv * 1.5;
        RoundRectangle2D rr = new RoundRectangle2D.Double(1, 1 - lift, w - 2, h - 4, h - 4, h - 4);

        Color a, b, fg;
        switch (style) {
            case PRIMARY: a = Theme.GOLD_SOFT; b = Theme.GOLD; fg = Theme.NAVY_DEEP; break;
            case DANGER: a = new Color(0xFF6B6B); b = Theme.RED; fg = Color.WHITE; break;
            case DARK: a = new Color(0x34408A); b = Theme.NAVY; fg = Color.WHITE; break;
            default:
                a = Theme.dn(new Color(0xF2F4FA), new Color(255, 255, 255, 24));
                b = Theme.dn(new Color(0xE6EAF4), new Color(255, 255, 255, 14));
                fg = Theme.text();
        }
        g.setColor(new Color(0, 0, 0, (int) (25 + 35 * hv)));
        g.fill(new RoundRectangle2D.Double(3, 4 - lift + hv * 2, w - 6, h - 4, h - 4, h - 4));
        g.setPaint(new GradientPaint(0, 0, a, 0, h, b));
        g.fill(rr);
        if (style == SECONDARY) {
            g.setColor(Theme.dn(new Color(20, 30, 80, 30), new Color(255, 255, 255, 40)));
            g.draw(rr);
        }
        // sheen sweep
        float sp = (System.nanoTime() - hoverAt) / 1e9f / 0.55f;
        if (inside && sp < 1) {
            Graphics2D c = (Graphics2D) g.create();
            c.clip(rr);
            double sx = -40 + sp * (w + 80);
            Path2D band = new Path2D.Double();
            band.moveTo(sx, -5); band.lineTo(sx + 22, -5); band.lineTo(sx + 2, h + 5); band.lineTo(sx - 20, h + 5); band.closePath();
            c.setColor(new Color(255, 255, 255, 110));
            c.fill(band);
            c.dispose();
        }
        g.setFont(Theme.font(Font.BOLD, 13f));
        FontMetrics fm = g.getFontMetrics();
        int tw = fm.stringWidth(text);
        double total = tw + (icon != null ? 24 : 0);
        double x = (w - total) / 2;
        double cy = (h - 4) / 2.0 + 1 - lift;
        if (icon != null) {
            Icons.paint(g, icon, x + 9 + hv * 2, cy, 17, fg);
            x += 24;
        }
        g.setColor(fg);
        g.drawString(text, (float) x, (float) (cy + fm.getAscent() / 2.0 - 2));
        g.dispose();
    }
}
