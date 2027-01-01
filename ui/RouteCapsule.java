package campusnav.ui;

import campusnav.Anim;
import campusnav.Icons;
import campusnav.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

/** Top capsule: FROM pill, swap orb, TO pill, and a route summary strip under it. */
public class RouteCapsule extends JComponent {

    public static final int W = 680, H = 104;
    private final Consumer<String> onAction;
    private String from = "", to = null, summary = null;
    private boolean summaryBad;
    private final Anim hFrom = new Anim(0, 12), hTo = new Anim(0, 12), hSwap = new Anim(0, 12), spin = new Anim(0, 7), sum = new Anim(0, 8);

    public RouteCapsule(Consumer<String> onAction) {
        this.onAction = onAction;
        setOpaque(false);
        MouseAdapter m = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                String h = hit(e.getX(), e.getY());
                hFrom.to("from".equals(h) ? 1 : 0);
                hTo.to("to".equals(h) ? 1 : 0);
                hSwap.to("swap".equals(h) ? 1 : 0);
                setCursor(Cursor.getPredefinedCursor(h != null ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
            @Override public void mouseExited(MouseEvent e) { hFrom.to(0); hTo.to(0); hSwap.to(0); }
            @Override public void mouseReleased(MouseEvent e) {
                String h = hit(e.getX(), e.getY());
                if (h == null) return;
                if (h.equals("swap")) spin.to(spin.target() + 1);
                onAction.accept(h);
            }
        };
        addMouseListener(m);
        addMouseMotionListener(m);
    }

    public void setValues(String from, String to, String summary, boolean bad) {
        this.from = from;
        this.to = to;
        this.summary = summary;
        this.summaryBad = bad;
        sum.to(summary == null ? 0 : 1);
    }

    private String hit(int x, int y) {
        if (Point2D.distance(x, y, W / 2.0, 32) < 24) return "swap";
        if (y >= 4 && y <= 60) {
            if (x >= 6 && x < W / 2 - 26) return "from";
            if (x > W / 2 + 26 && x <= W - 6) return "to";
        }
        return null;
    }

    @Override
    public boolean contains(int x, int y) {
        if (y >= 0 && y <= 64 && x >= 0 && x <= W) return true;
        return summary != null && y > 64 && y < H && Math.abs(x - W / 2) < 200;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        Theme.glass(g, 0, 0, W, 64, 64);
        pill(g, 6, W / 2.0 - 32, "FROM", from, false, hFrom.get());
        pill(g, W / 2.0 + 32, W - 6, "TO", to, true, hTo.get());

        // swap orb
        float hs = hSwap.get();
        double cx = W / 2.0, cy = 32, r = 21 + hs * 2;
        g.setColor(new Color(0, 0, 0, 40));
        g.fill(new Ellipse2D.Double(cx - r, cy - r + 3, r * 2, r * 2));
        g.setPaint(new GradientPaint((float) cx, (float) (cy - r), Theme.lerp(Theme.NAVY, Theme.GOLD, hs), (float) cx, (float) (cy + r), Theme.lerp(Theme.NAVY_DEEP, Theme.GOLD, hs)));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        Graphics2D s = (Graphics2D) g.create();
        s.rotate(spin.get() * Math.PI, cx, cy);
        Icons.paint(s, "swap", cx, cy, 18, hs > 0.5 ? Theme.NAVY_DEEP : Color.WHITE);
        s.dispose();

        // summary strip
        float sv = sum.get();
        if (sv > 0.01 && summary != null) {
            g.setFont(Theme.font(Font.BOLD, 12.5f));
            int tw = g.getFontMetrics().stringWidth(summary) + 46;
            double y = 70 - (1 - sv) * 14;
            Graphics2D c = (Graphics2D) g.create();
            c.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, sv));
            Color bg = summaryBad ? Theme.RED : Theme.dn(Theme.NAVY, Theme.GOLD);
            c.setColor(new Color(0, 0, 0, 40));
            c.fill(new RoundRectangle2D.Double(W / 2.0 - tw / 2.0, y + 3, tw, 28, 28, 28));
            c.setColor(bg);
            c.fill(new RoundRectangle2D.Double(W / 2.0 - tw / 2.0, y, tw, 28, 28, 28));
            Color fg = summaryBad || Theme.night < 0.5f ? Color.WHITE : Theme.NAVY_DEEP;
            Icons.paint(c, summaryBad ? "barrier" : "walk", W / 2.0 - tw / 2.0 + 20, y + 14, 15, fg);
            c.setColor(fg);
            c.drawString(summary, (float) (W / 2.0 - tw / 2.0 + 34), (float) (y + 18.5));
            c.dispose();
        }
        g.dispose();
    }

    private void pill(Graphics2D g, double x0, double x1, String label, String value, boolean dest, float hv) {
        double w = x1 - x0;
        if (hv > 0.01) {
            g.setColor(Theme.alpha(Theme.GOLD, 0.18f * hv));
            g.fill(new RoundRectangle2D.Double(x0, 6, w, 52, 52, 52));
        }
        double ix = x0 + 30, cy = 32;
        if (dest) {
            g.setColor(Theme.GOLD);
            g.fill(new Ellipse2D.Double(ix - 15, cy - 15, 30, 30));
            Icons.paint(g, "pin", ix, cy, 16, Theme.NAVY_DEEP);
        } else {
            g.setColor(Theme.dn(Theme.NAVY, new Color(0x5B7CFA)));
            g.fill(new Ellipse2D.Double(ix - 15, cy - 15, 30, 30));
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(ix - 5, cy - 5, 10, 10));
        }
        g.setFont(Theme.font(Font.BOLD, 10f));
        g.setColor(Theme.subtext());
        Theme.spaced(g, label, (float) (x0 + 56), 26, 1.8f);
        g.setFont(Theme.font(Font.BOLD, 15f));
        boolean empty = value == null;
        g.setColor(empty ? Theme.subtext() : Theme.text());
        g.drawString(Theme.fit(g, empty ? "Choose destination" : value, w - 92), (float) (x0 + 56), 46);
        Icons.paint(g, "down", x1 - 20, cy + 1 + hv * 2, 14, Theme.subtext());
    }
}
