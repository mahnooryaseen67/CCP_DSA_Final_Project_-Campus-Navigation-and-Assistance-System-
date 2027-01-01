package campusnav.ui;

import campusnav.Anim;
import campusnav.Icons;
import campusnav.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;
import java.util.function.DoubleSupplier;

/** Vertical capsule on the right: zoom in, zoom level, zoom out, fit campus, follow student. */
public class ZoomRail extends JComponent {

    private static final String[] IDS = {"zoomin", "zoomout", "fit", "follow"};
    private static final String[] ICONS = {"plus", "minus", "expand", "target"};
    private static final String[] TIPS = {"Zoom in", "Zoom out", "Whole campus", "Follow student"};
    private final Consumer<String> onAction;
    private final DoubleSupplier zoom;
    private final Anim[] hov = {new Anim(0, 12), new Anim(0, 12), new Anim(0, 12), new Anim(0, 12)};
    private boolean followOn, followAvailable;
    public static final int W = 52, H = 254, TOTAL_W = 200;

    public ZoomRail(Consumer<String> onAction, DoubleSupplier zoom) {
        this.onAction = onAction;
        this.zoom = zoom;
        setOpaque(false);
        MouseAdapter m = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                int h = hit(e.getY());
                for (int i = 0; i < 4; i++) hov[i].to(i == h ? 1 : 0);
                setCursor(Cursor.getPredefinedCursor(h >= 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
            @Override public void mouseExited(MouseEvent e) { for (Anim a : hov) a.to(0); }
            @Override public void mouseReleased(MouseEvent e) {
                int h = hit(e.getY());
                if (h >= 0) onAction.accept(IDS[h]);
            }
        };
        addMouseListener(m);
        addMouseMotionListener(m);
    }

    public void setFollow(boolean on, boolean available) { followOn = on; followAvailable = available; }

    private double cy(int i) {
        switch (i) {
            case 0: return 28;
            case 1: return 122;
            case 2: return 174;
            default: return 224;
        }
    }

    private int hit(int y) {
        for (int i = 0; i < 4; i++) if (Math.abs(y - cy(i)) < 22) return i;
        return -1;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        g.translate(getWidth() - W, 0);
        Theme.glass(g, 2, 0, W - 4, 148, 24);
        Theme.glass(g, 2, 154, W - 4, H - 156, 24);
        // zoom level liquid bar between + and -
        double z = Theme.clamp((zoom.getAsDouble() - 0.25) / (2.6 - 0.25), 0, 1);
        double barTop = 50, barH = 48;
        g.setColor(Theme.hairline());
        g.fill(new RoundRectangle2D.Double(W / 2.0 - 3, barTop, 6, barH, 6, 6));
        g.setColor(Theme.GOLD);
        g.fill(new RoundRectangle2D.Double(W / 2.0 - 3, barTop + barH * (1 - z), 6, barH * z, 6, 6));
        g.fill(new Ellipse2D.Double(W / 2.0 - 6, barTop + barH * (1 - z) - 6, 12, 12));
        for (int i = 0; i < 4; i++) {
            float hv = hov[i].get();
            double c = cy(i);
            boolean on = i == 3 && followOn;
            boolean dim = i == 3 && !followAvailable;
            if (hv > 0.01 || on) {
                g.setColor(on ? Theme.GOLD : Theme.alpha(Theme.GOLD, 0.25f * hv));
                g.fill(new Ellipse2D.Double(W / 2.0 - 18, c - 18, 36, 36));
            }
            Color ic = on ? Theme.NAVY_DEEP : Theme.text();
            if (dim) ic = Theme.alpha(Theme.subtext(), 0.5f);
            Icons.paint(g, ICONS[i], W / 2.0, c, 18 + 2 * hv, ic);
            if (hv > 0.02) {
                g.setFont(Theme.font(Font.BOLD, 11.5f));
                int tw = g.getFontMetrics().stringWidth(TIPS[i]) + 18;
                Graphics2D t = (Graphics2D) g.create();
                t.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, hv));
                t.setColor(Theme.NAVY_DEEP);
                t.fill(new RoundRectangle2D.Double(-tw - 8 + (1 - hv) * 10, c - 12, tw, 24, 24, 24));
                t.setColor(Color.WHITE);
                Theme.centerText(t, TIPS[i], -8 - tw / 2.0 + (1 - hv) * 10, c);
                t.dispose();
            }
        }
        g.dispose();
    }

    @Override
    public boolean contains(int x, int y) {
        return x >= getWidth() - W && x <= getWidth() && y >= 0 && y <= H;
    }
}
