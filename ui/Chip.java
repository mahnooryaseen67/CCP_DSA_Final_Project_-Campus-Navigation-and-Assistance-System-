package campusnav.ui;

import campusnav.Anim;
import campusnav.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

/** Small selectable pill. */
public class Chip extends JComponent {

    private final String text;
    private boolean selected;
    private final Runnable onClick;
    private final Anim sel = new Anim(0, 12), hov = new Anim(0, 12);

    public Chip(String text, boolean selected, Runnable onClick) {
        this.text = text;
        this.selected = selected;
        this.onClick = onClick;
        sel.set(selected ? 1 : 0);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hov.to(1); }
            @Override public void mouseExited(MouseEvent e) { hov.to(0); }
            @Override public void mouseReleased(MouseEvent e) { if (onClick != null) onClick.run(); }
        });
    }

    public void setSelected(boolean s) { selected = s; sel.to(s ? 1 : 0); }
    public boolean isSelected() { return selected; }
    public String getText() { return text; }

    public int prefWidth() {
        return getFontMetrics(Theme.font(Font.BOLD, 12f)).stringWidth(text) + 26;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        int w = getWidth(), h = getHeight();
        float s = sel.get(), hv = hov.get();
        RoundRectangle2D rr = new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, h, h);
        g.setColor(Theme.lerp(Theme.dn(new Color(20, 30, 80, (int) (10 + 12 * hv)), new Color(255, 255, 255, (int) (12 + 14 * hv))), Theme.GOLD, s));
        g.fill(rr);
        g.setColor(Theme.lerp(Theme.hairline(), Theme.GOLD, s));
        g.draw(rr);
        g.setFont(Theme.font(Font.BOLD, 12f));
        g.setColor(Theme.lerp(Theme.text(), Theme.NAVY_DEEP, s));
        Theme.centerText(g, text, w / 2.0, h / 2.0);
        g.dispose();
    }
}
