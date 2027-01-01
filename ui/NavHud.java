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

/** Turn-by-turn card shown while walking: destination, next stop, distance left, ETA and progress. */
public class NavHud extends JComponent {

    public static final int W = 600, H = 118;
    private final Runnable onStop;
    private String dest = "", next = "", road = "";
    private double meters, progress;
    private int minutes;
    private boolean emergency, arrived, overview;
    private final Anim stopHover = new Anim(0, 12);
    private final long born = System.nanoTime();

    public NavHud(Runnable onStop) {
        this.onStop = onStop;
        setOpaque(false);
        MouseAdapter m = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                boolean on = overStop(e.getX(), e.getY());
                stopHover.to(on ? 1 : 0);
                setCursor(Cursor.getPredefinedCursor(on ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
            @Override public void mouseExited(MouseEvent e) { stopHover.to(0); }
            @Override public void mouseReleased(MouseEvent e) { if (overStop(e.getX(), e.getY())) onStop.run(); }
        };
        addMouseListener(m);
        addMouseMotionListener(m);
    }

    private boolean overStop(int x, int y) { return !arrived && Point2D.distance(x, y, W - 44, 46) < 22; }

    public void update(String dest, String next, String road, double meters, int minutes, double progress,
                       boolean emergency, boolean arrived, boolean overview) {
        this.dest = dest;
        this.next = next;
        this.road = road;
        this.meters = meters;
        this.minutes = minutes;
        this.progress = progress;
        this.emergency = emergency;
        this.arrived = arrived;
        this.overview = overview;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        double t = (System.nanoTime() - born) / 1e9;
        Theme.glass(g, 0, 0, W, H - 6, 30);
        Color acc = arrived ? Theme.GREEN : emergency ? Theme.RED : Theme.dn(Theme.NAVY, Theme.GOLD);

        // left orb
        double ox = 50, oy = 46;
        double pulse = (t * 1.2) % 1.0;
        g.setColor(Theme.alpha(acc, (float) (0.35 * (1 - pulse))));
        double pr = 26 + pulse * 14;
        g.fill(new Ellipse2D.Double(ox - pr, oy - pr, pr * 2, pr * 2));
        g.setColor(acc);
        g.fill(new Ellipse2D.Double(ox - 26, oy - 26, 52, 52));
        Color ic = (acc == Theme.GOLD) ? Theme.NAVY_DEEP : Color.WHITE;
        Icons.paint(g, arrived ? "check" : emergency ? "siren" : "walk", ox, oy, 26, ic);

        // texts
        g.setFont(Theme.font(Font.BOLD, 10.5f));
        g.setColor(emergency && !arrived ? Theme.RED : Theme.subtext());
        String eyebrow = arrived ? "YOU HAVE ARRIVED" : emergency ? "EMERGENCY ROUTE  \u2022  NEAREST SAFE POINT" : overview ? "ROUTE OVERVIEW  \u2022  DIJKSTRA SHORTEST PATH" : "WALKING  \u2022  NIGHT GUIDANCE ON";
        Theme.spaced(g, eyebrow, 92, 28, 1.4f);
        g.setFont(Theme.display(20f));
        g.setColor(Theme.text());
        g.drawString(Theme.fit(g, dest, W - 290), 92, 54);
        g.setFont(Theme.font(Font.PLAIN, 12.5f));
        g.setColor(Theme.subtext());
        String sub = arrived ? "Great walk! Your location is now updated." : ("Next: " + next + (road.isEmpty() ? "" : "   \u00b7   " + road));
        g.drawString(Theme.fit(g, sub, W - 290), 92, 74);

        // distance block
        if (!arrived) {
            double rx = W - 92;
            g.setFont(Theme.display(24f));
            g.setColor(Theme.text());
            String m = meters >= 1000 ? String.format("%.1f km", meters / 1000) : Math.round(meters) + " m";
            int mw = g.getFontMetrics().stringWidth(m);
            g.drawString(m, (float) (rx - mw), 52);
            g.setFont(Theme.font(Font.BOLD, 12f));
            g.setColor(acc);
            String eta = minutes + " min left";
            int ew = g.getFontMetrics().stringWidth(eta);
            g.drawString(eta, (float) (rx - ew), 72);

            float sh = stopHover.get();
            g.setColor(Theme.lerp(Theme.dn(new Color(20, 30, 80, 18), new Color(255, 255, 255, 22)), Theme.RED, sh));
            g.fill(new Ellipse2D.Double(W - 66, 24, 44, 44));
            Icons.paint(g, "stop", W - 44, 46, 16, Theme.lerp(Theme.RED, Color.WHITE, sh));
        }

        // progress track with a tiny walker
        double px = 24, pw = W - 48, py = H - 26;
        g.setColor(Theme.hairline());
        g.fill(new RoundRectangle2D.Double(px, py, pw, 6, 6, 6));
        double done = pw * Theme.clamp(progress, 0, 1);
        g.setPaint(new GradientPaint((float) px, 0, Theme.alpha(acc, 0.6f), (float) (px + pw), 0, acc));
        g.fill(new RoundRectangle2D.Double(px, py, Math.max(6, done), 6, 6, 6));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(px + done - 7, py - 4, 14, 14));
        g.setColor(acc);
        g.fill(new Ellipse2D.Double(px + done - 4, py - 1, 8, 8));
        g.dispose();
    }
}
