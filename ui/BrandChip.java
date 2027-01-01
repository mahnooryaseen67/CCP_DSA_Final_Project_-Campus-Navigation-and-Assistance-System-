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

/** Top-left identity chip: logo, app name, greeting and a sign-out orb. */
public class BrandChip extends JComponent {

    public static final int W = 300, H = 64;
    private final String user;
    private final Runnable onLogout;
    private final Anim hov = new Anim(0, 12);
    private final long born = System.nanoTime();

    public BrandChip(String user, Runnable onLogout) {
        this.user = user;
        this.onLogout = onLogout;
        setOpaque(false);
        MouseAdapter m = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                boolean on = over(e.getX(), e.getY());
                hov.to(on ? 1 : 0);
                setCursor(Cursor.getPredefinedCursor(on ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
            @Override public void mouseExited(MouseEvent e) { hov.to(0); }
            @Override public void mouseReleased(MouseEvent e) { if (over(e.getX(), e.getY())) onLogout.run(); }
        };
        addMouseListener(m);
        addMouseMotionListener(m);
    }

    private boolean over(int x, int y) { return Point2D.distance(x, y, W - 32, H / 2.0) < 18; }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        double t = (System.nanoTime() - born) / 1e9;
        Theme.glass(g, 0, 0, W, H, H);
        double cx = 32, cy = H / 2.0;
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.GOLD);
        g.draw(new java.awt.geom.Arc2D.Double(cx - 24, cy - 24, 48, 48, (t * 90) % 360, 120, java.awt.geom.Arc2D.OPEN));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(cx - 21, cy - 21, 42, 42));
        Theme.drawLogo(g, cx, cy, 20);
        g.setFont(Theme.display(15f));
        g.setColor(Theme.text());
        g.drawString("HITMS Navigator", 64, 29);
        g.setFont(Theme.font(Font.PLAIN, 12f));
        g.setColor(Theme.subtext());
        g.drawString(Theme.fit(g, "Hi, " + user + "  \u00b7  Campus guide", W - 120), 64, 47);
        float h = hov.get();
        g.setColor(Theme.lerp(Theme.dn(new Color(20, 30, 80, 16), new Color(255, 255, 255, 20)), Theme.RED, h));
        g.fill(new Ellipse2D.Double(W - 50, cy - 18, 36, 36));
        Icons.paint(g, "logout", W - 32 + h * 1.5, cy, 16, Theme.lerp(Theme.text(), Color.WHITE, h));
        g.dispose();
    }
}
