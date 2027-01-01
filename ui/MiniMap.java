package campusnav.ui;

import campusnav.Theme;
import campusnav.map.MapCanvas;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.*;

/** Overview of the whole campus; drag the gold frame to move the main map. */
public class MiniMap extends JComponent {

    public static final int W = 240, H = 160;
    private final MapCanvas map;

    public MiniMap(MapCanvas map) {
        this.map = map;
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        MouseAdapter m = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { jump(e.getX(), e.getY()); }
            @Override public void mouseDragged(MouseEvent e) { jump(e.getX(), e.getY()); }
        };
        addMouseListener(m);
        addMouseMotionListener(m);
    }

    private double k() { return Math.min((W - 20) / 2340.0, (H - 34) / 1450.0); }
    private double ox() { return W / 2.0 - 1200 * k(); }
    private double oy() { return 28 + (H - 34) / 2.0 - 785 * k(); }

    private void jump(int x, int y) {
        map.centerOn((x - ox()) / k(), (y - oy()) / k());
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        Theme.glass(g, 0, 0, W, H, 22);
        g.setFont(Theme.font(Font.BOLD, 10f));
        g.setColor(Theme.subtext());
        Theme.spaced(g, "CAMPUS OVERVIEW", 14, 19, 1.5f);
        Graphics2D m = (Graphics2D) g.create();
        m.clip(new RoundRectangle2D.Double(8, 26, W - 16, H - 32, 14, 14));
        m.translate(ox(), oy());
        m.scale(k(), k());
        map.renderer.paintMini(m, map.miniState());
        Rectangle2D v = map.viewRect();
        m.setStroke(new BasicStroke((float) (2.2 / k())));
        m.setColor(Theme.alpha(Theme.GOLD, 0.25f));
        m.fill(v);
        m.setColor(Theme.GOLD);
        m.draw(v);
        Point2D w = map.walkerWorld();
        if (w != null) {
            double pulse = (System.nanoTime() / 1e9 * 1.2) % 1.0;
            double r = (6 + pulse * 10) / k();
            m.setColor(Theme.alpha(Theme.dn(Theme.NAVY, Theme.GOLD), (float) (0.6 * (1 - pulse))));
            m.fill(new Ellipse2D.Double(w.getX() - r, w.getY() - r, r * 2, r * 2));
            double r0 = 4.5 / k();
            m.setColor(Color.WHITE);
            m.fill(new Ellipse2D.Double(w.getX() - r0 - 1.5 / k(), w.getY() - r0 - 1.5 / k(), (r0 + 1.5 / k()) * 2, (r0 + 1.5 / k()) * 2));
            m.setColor(Theme.dn(Theme.NAVY, Theme.GOLD));
            m.fill(new Ellipse2D.Double(w.getX() - r0, w.getY() - r0, r0 * 2, r0 * 2));
        }
        m.dispose();
        g.dispose();
    }
}
