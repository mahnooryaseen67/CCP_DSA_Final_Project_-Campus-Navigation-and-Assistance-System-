package campusnav.ui;

import campusnav.Anim;
import campusnav.Icons;
import campusnav.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.*;
import java.util.function.Consumer;

/**
 * Arc dock: a big radar "GO" hub with feature buttons orbiting on a half-ring above it.
 * Transparent parts let mouse events fall through to the map.
 */
public class ArcDock extends JComponent {

    public static final String[] IDS = {"search", "explore", "block", "emergency", "help", "history", "theme"};
    private static final String[] ICONS = {"search", "network", "barrier", "siren", "headset", "clock", "moon"};
    private static final String[] LABELS = {"Search", "Explore (BFS)", "Block roads", "Emergency", "Help desk", "History", "Night mode"};

    private final Consumer<String> onAction;
    private final Anim[] hov = new Anim[IDS.length];
    private final boolean[] active = new boolean[IDS.length];
    private final Anim hubHover = new Anim(0, 10), hubPress = new Anim(0, 20);
    private int hover = -1;      // -1 none, 99 hub
    private boolean ready, navigating, nightOn;
    private final long born = System.nanoTime();
    private long clickedAt;
    private int clicked = -1;

    private double R = 128, HUB = 44, SAT = 27, K = 1;
    private static final double A0 = Math.toRadians(196), A1 = Math.toRadians(-16);

    public ArcDock(Consumer<String> onAction) {
        this.onAction = onAction;
        setOpaque(false);
        for (int i = 0; i < hov.length; i++) hov[i] = new Anim(0, 12);
        MouseAdapter m = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) { setHover(hit(e.getX(), e.getY())); }
            @Override public void mouseExited(MouseEvent e) { setHover(-1); hubPress.to(0); }
            @Override public void mousePressed(MouseEvent e) { if (hit(e.getX(), e.getY()) == 99) hubPress.to(1); }
            @Override public void mouseReleased(MouseEvent e) {
                hubPress.to(0);
                int h = hit(e.getX(), e.getY());
                if (h < 0) return;
                clicked = h;
                clickedAt = System.nanoTime();
                onAction.accept(h == 99 ? "go" : IDS[h]);
            }
        };
        addMouseListener(m);
        addMouseMotionListener(m);
    }

    /** Shrinks the dock on short windows (1 = full size). */
    public void setScale(double k) { K = k; R = 128 * k; HUB = 44 * k; SAT = 27 * k; }

    public void setReady(boolean r) { ready = r; }
    public void setNavigating(boolean n) { navigating = n; }
    public void setNight(boolean n) { nightOn = n; }
    public void setActive(String id, boolean on) {
        for (int i = 0; i < IDS.length; i++) if (IDS[i].equals(id)) active[i] = on;
    }

    private void setHover(int h) {
        hover = h;
        for (int i = 0; i < hov.length; i++) hov[i].to(i == h ? 1 : 0);
        hubHover.to(h == 99 ? 1 : 0);
        setCursor(Cursor.getPredefinedCursor(h >= 0 ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    private double hx() { return getWidth() / 2.0; }
    private double hy() { return getHeight() - 82 * K; }

    private double angle(int i) { return A0 + (A1 - A0) * i / (IDS.length - 1); }

    private double appear(int i) {
        double t = (System.nanoTime() - born) / 1e9;
        return Theme.easeOutBack((float) ((t - 0.35 - i * 0.06) / 0.5));
    }

    private int hit(int x, int y) {
        if (Point2D.distance(x, y, hx(), hy()) <= HUB + 4) return 99;
        for (int i = 0; i < IDS.length; i++) {
            double a = angle(i), r = R * appear(i);
            if (Point2D.distance(x, y, hx() + Math.cos(a) * r, hy() - Math.sin(a) * r) <= SAT + 6) return i;
        }
        return -1;
    }

    @Override
    public boolean contains(int x, int y) {
        double d = Point2D.distance(x, y, hx(), hy());
        if (d <= HUB + 8) return true;
        if (d >= R - 40 * K && d <= R + 40 * K) {
            double a = Math.atan2(hy() - y, x - hx());
            if (a < -Math.PI / 2) a += Math.PI * 2;
            return a <= A0 + 0.2 && a >= A1 - 0.2;
        }
        return false;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        double cx = hx(), cy = hy();
        double t = (System.nanoTime() - born) / 1e9;
        float n = Theme.night;
        float base = Theme.step(t, 0.1, 0.5);

        // glass half-ring track
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, base));
        Arc2D arc = new Arc2D.Double(cx - R, cy - R, R * 2, R * 2, Math.toDegrees(A1), Math.toDegrees(A0 - A1), Arc2D.OPEN);
        g.setStroke(new BasicStroke((float) (76 * K), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(0, 0, 0, 30));
        g.translate(0, 5);
        g.draw(arc);
        g.translate(0, -5);
        g.setColor(Theme.dn(new Color(255, 255, 255, 170), new Color(16, 22, 58, 175)));
        g.draw(arc);
        g.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{2f, 7f}, campusnav.map.MapRenderer.phase(-t * 6, 9)));
        g.setColor(Theme.dn(new Color(38, 49, 110, 70), new Color(244, 188, 28, 90)));
        g.draw(arc);
        g.setComposite(AlphaComposite.SrcOver);

        // satellites
        for (int i = 0; i < IDS.length; i++) {
            double ap = appear(i);
            if (ap <= 0.01) continue;
            double a = angle(i);
            double sx = cx + Math.cos(a) * R * ap, sy = cy - Math.sin(a) * R * ap;
            float hv = hov[i].get();
            double r = SAT * (1 + 0.2 * hv) * Math.min(1, ap);
            boolean em = IDS[i].equals("emergency");
            boolean on = active[i] || (IDS[i].equals("theme") && nightOn);

            // click ripple
            if (clicked == i) {
                double ct = (System.nanoTime() - clickedAt) / 1e9;
                if (ct < 0.6) {
                    double rr = r + ct * 60;
                    g.setStroke(new BasicStroke(2f));
                    g.setColor(Theme.alpha(em ? Theme.RED : Theme.GOLD, (float) (1 - ct / 0.6)));
                    g.draw(new Ellipse2D.Double(sx - rr, sy - rr, rr * 2, rr * 2));
                }
            }
            Color fill;
            if (em) fill = Theme.lerp(new Color(0xFF5A5A), Theme.RED, (float) (0.5 + 0.5 * Math.sin(t * 3)));
            else if (on) fill = Theme.GOLD;
            else fill = Theme.dn(new Color(0xF1F3FA), new Color(0x252F6A));
            g.setColor(new Color(0, 0, 0, (int) (40 + 30 * hv)));
            g.fill(new Ellipse2D.Double(sx - r + 1, sy - r + 3, r * 2, r * 2));
            g.setPaint(new GradientPaint((float) sx, (float) (sy - r), Theme.lerp(fill, Color.WHITE, 0.18f), (float) sx, (float) (sy + r), fill));
            g.fill(new Ellipse2D.Double(sx - r, sy - r, r * 2, r * 2));
            // hover sweep ring
            if (hv > 0.02) {
                g.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(em ? new Color(0xFFB3B3) : Theme.GOLD);
                g.draw(new Arc2D.Double(sx - r - 5, sy - r - 5, r * 2 + 10, r * 2 + 10, 90 - (t * 220 % 360), -300 * hv, Arc2D.OPEN));
            }
            Color ic = em ? Color.WHITE : on ? Theme.NAVY_DEEP : Theme.dn(Theme.NAVY, new Color(0xDCE2FF));
            String icon = ICONS[i];
            if (IDS[i].equals("theme")) icon = nightOn ? "sun" : "moon";
            Icons.paint(g, icon, sx, sy, (20 + 3 * hv) * K, ic);

            // floating label
            if (hv > 0.02) {
                String lb = IDS[i].equals("theme") ? (nightOn ? "Day mode" : "Night mode") : LABELS[i];
                g.setFont(Theme.font(Font.BOLD, 12f));
                int lw = g.getFontMetrics().stringWidth(lb) + 20;
                double lx = cx + Math.cos(a) * (R + 58 * K + 6 * hv), ly = cy - Math.sin(a) * (R + 58 * K + 6 * hv);
                Graphics2D l = (Graphics2D) g.create();
                l.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, hv));
                l.setColor(Theme.NAVY_DEEP);
                l.fill(new RoundRectangle2D.Double(lx - lw / 2.0, ly - 13, lw, 26, 26, 26));
                l.setColor(Color.WHITE);
                Theme.centerText(l, lb, lx, ly);
                l.dispose();
            }
        }

        // hub
        float hh = hubHover.get(), hp = hubPress.get();
        double sc = Theme.easeOutBack((float) Math.min(1, t / 0.6)) * (1 + 0.05 * hh - 0.06 * hp);
        double r = HUB * sc;
        Color hubC = navigating ? Theme.RED : (ready ? Theme.GOLD : Theme.dn(Theme.NAVY, new Color(0x34408A)));
        if (ready || navigating) { // radar pulses
            for (int k = 0; k < 2; k++) {
                double ph = (t * 0.7 + k * 0.5) % 1.0;
                double rr = r + ph * 46 * K;
                g.setColor(Theme.alpha(hubC, (float) (0.45 * (1 - ph))));
                g.setStroke(new BasicStroke(2.4f));
                g.draw(new Ellipse2D.Double(cx - rr, cy - rr, rr * 2, rr * 2));
            }
        }
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(new Ellipse2D.Double(cx - r, cy - r + 6, r * 2, r * 2));
        g.setColor(Theme.dn(Color.WHITE, new Color(0x10163A)));
        g.fill(new Ellipse2D.Double(cx - r - 6 * K, cy - r - 6 * K, r * 2 + 12 * K, r * 2 + 12 * K));
        g.setPaint(new GradientPaint((float) cx, (float) (cy - r), Theme.lerp(hubC, Color.WHITE, 0.22f), (float) cx, (float) (cy + r), Theme.lerp(hubC, Color.BLACK, 0.12f)));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        // rotating dashed ring
        Graphics2D o = (Graphics2D) g.create();
        o.translate(cx, cy);
        o.rotate(t * 0.9);
        o.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{3f, 8f}, 0f));
        o.setColor(new Color(255, 255, 255, 140));
        o.draw(new Ellipse2D.Double(-r + 6, -r + 6, (r - 6) * 2, (r - 6) * 2));
        o.dispose();
        Color ic = ready && !navigating ? Theme.NAVY_DEEP : Color.WHITE;
        if (navigating) {
            Icons.paint(g, "stop", cx, cy - 7 * K, 22 * K, ic);
        } else {
            Graphics2D a = (Graphics2D) g.create();
            a.rotate(Math.sin(t * 1.6) * 0.12, cx, cy - 7 * K);
            Icons.paint(a, "go", cx, cy - 7 * K, 24 * K, ic);
            a.dispose();
        }
        g.setFont(Theme.font(Font.BOLD, 11f));
        g.setColor(ic);
        String lab = navigating ? "STOP" : "GO";
        float lw = Theme.spacedWidth(g, lab, 2f);
        Theme.spaced(g, lab, (float) (cx - lw / 2), (float) (cy + 20 * K), 2f);
        g.dispose();
    }
}
