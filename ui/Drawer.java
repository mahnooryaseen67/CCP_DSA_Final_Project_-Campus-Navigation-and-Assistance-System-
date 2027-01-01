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

/** Side sheet that slides in from the right with the content of one feature. */
public class Drawer extends JPanel {

    private String title = "", subtitle = "", icon = "search", id = "";
    private Color accent = Theme.GOLD;
    private JComponent content;
    private final Runnable onClose;
    private final Anim open = new Anim(0, 8), closeHover = new Anim(0, 12);

    public Drawer(Runnable onClose) {
        super(null);
        this.onClose = onClose;
        setOpaque(false);
        MouseAdapter m = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                boolean on = overClose(e.getX(), e.getY());
                closeHover.to(on ? 1 : 0);
                setCursor(Cursor.getPredefinedCursor(on ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
            @Override public void mouseExited(MouseEvent e) { closeHover.to(0); }
            @Override public void mouseReleased(MouseEvent e) { if (overClose(e.getX(), e.getY())) onClose.run(); }
        };
        addMouseListener(m);
        addMouseMotionListener(m);
    }

    private boolean overClose(int x, int y) { return Point2D.distance(x, y, getWidth() - 36, 40) < 18; }

    public void show(String id, String title, String subtitle, String icon, Color accent, JComponent c) {
        this.id = id;
        this.title = title;
        this.subtitle = subtitle;
        this.icon = icon;
        this.accent = accent;
        if (content != null) remove(content);
        content = c;
        add(c);
        c.invalidate();
        doLayout();
        open.to(1);
        setVisible(true);
    }

    public void close() { open.to(0); id = ""; }
    public boolean isOpen() { return open.target() > 0.5f; }
    public String currentId() { return id; }
    public float progress() { return open.get(); }

    @Override
    public void doLayout() {
        if (content != null) {
            content.setBounds(18, 86, getWidth() - 36, getHeight() - 104);
            content.validate();
        }
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        int w = getWidth(), h = getHeight();
        Theme.glass(g, 0, 0, w, h, 28);
        // header
        g.setColor(Theme.alpha(accent, 0.22f));
        g.fill(new Ellipse2D.Double(20, 20, 44, 44));
        g.setColor(accent);
        g.fill(new Ellipse2D.Double(26, 26, 32, 32));
        Icons.paint(g, icon, 42, 42, 18, accent == Theme.GOLD ? Theme.NAVY_DEEP : Color.WHITE);
        g.setFont(Theme.display(19f));
        g.setColor(Theme.text());
        g.drawString(Theme.fit(g, title, w - 140), 76, 40);
        g.setFont(Theme.font(Font.PLAIN, 12.5f));
        g.setColor(Theme.subtext());
        g.drawString(Theme.fit(g, subtitle, w - 130), 76, 60);
        float ch = closeHover.get();
        g.setColor(Theme.lerp(Theme.dn(new Color(20, 30, 80, 16), new Color(255, 255, 255, 18)), Theme.alpha(Theme.RED, 0.9f), ch));
        g.fill(new Ellipse2D.Double(w - 54, 22, 36, 36));
        Graphics2D r = (Graphics2D) g.create();
        r.rotate(ch * Math.PI / 2, w - 36, 40);
        Icons.paint(r, "close", w - 36, 40, 16, Theme.lerp(Theme.text(), Color.WHITE, ch));
        r.dispose();
        g.setColor(Theme.hairline());
        g.fillRect(20, 78, w - 40, 1);
        g.dispose();
    }
}
