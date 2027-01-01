package campusnav.ui;

import campusnav.Icons;
import campusnav.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Smooth-scrolling list with staggered row entrance, used in drawers and search. */
public class ListView extends JComponent {

    public static class Item {
        public String title, sub, badge, icon;
        public Color accent;
        public Object data;
        public boolean highlight;

        public Item(String title, String sub, String icon, Color accent, Object data) {
            this.title = title;
            this.sub = sub;
            this.icon = icon;
            this.accent = accent;
            this.data = data;
        }

        public Item badge(String b) { badge = b; return this; }
        public Item hi(boolean h) { highlight = h; return this; }
    }

    private List<Item> items = new ArrayList<>();
    private Consumer<Item> onClick;
    private double scroll, target;
    private int hover = -1;
    private long shownAt = System.nanoTime();
    private String empty = "Nothing here yet";
    public int rowH = 56;

    public ListView() {
        setOpaque(false);
        MouseAdapter m = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                hover = indexAt(e.getY());
                setCursor(Cursor.getPredefinedCursor(hover >= 0 && onClick != null ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
            @Override public void mouseExited(MouseEvent e) { hover = -1; }
            @Override public void mouseReleased(MouseEvent e) {
                int i = indexAt(e.getY());
                if (i >= 0 && onClick != null) onClick.accept(items.get(i));
            }
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                target = Theme.clamp(target + e.getPreciseWheelRotation() * 60, 0, maxScroll());
            }
        };
        addMouseListener(m);
        addMouseMotionListener(m);
        addMouseWheelListener(m);
    }

    public void setItems(List<Item> list) {
        items = list == null ? new ArrayList<Item>() : list;
        scroll = target = 0;
        hover = -1;
        shownAt = System.nanoTime();
    }

    public void setOnClick(Consumer<Item> c) { onClick = c; }
    public void setEmpty(String s) { empty = s; }
    public List<Item> getItems() { return items; }

    private double maxScroll() { return Math.max(0, items.size() * rowH - getHeight() + 6); }

    private int indexAt(int y) {
        int i = (int) ((y + scroll) / rowH);
        return i >= 0 && i < items.size() ? i : -1;
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        int w = getWidth(), h = getHeight();
        scroll += (target - scroll) * 0.25;
        g.clip(new RoundRectangle2D.Double(0, 0, w, h, 14, 14));
        double age = (System.nanoTime() - shownAt) / 1e9;

        if (items.isEmpty()) {
            g.setFont(Theme.font(Font.PLAIN, 13f));
            g.setColor(Theme.subtext());
            Theme.centerText(g, empty, w / 2.0, 40);
        }
        for (int i = 0; i < items.size(); i++) {
            double y = i * rowH - scroll;
            if (y > h || y + rowH < 0) continue;
            float a = Theme.step(age, Math.min(i, 10) * 0.035, 0.3);
            Item it = items.get(i);
            Graphics2D r = (Graphics2D) g.create();
            r.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            r.translate((1 - a) * 24, y);
            boolean hv = i == hover;
            if (hv || it.highlight) {
                r.setColor(it.highlight ? Theme.alpha(Theme.GOLD, hv ? 70 : 46) : Theme.dn(new Color(20, 40, 120, 14), new Color(255, 255, 255, 18)));
                r.fill(new RoundRectangle2D.Double(2, 3, w - 4, rowH - 6, 16, 16));
            }
            Color acc = it.accent == null ? Theme.NAVY : it.accent;
            r.setColor(Theme.alpha(acc, Theme.night > 0.5f ? 70 : 38));
            r.fill(new Ellipse2D.Double(10, rowH / 2.0 - 17, 34, 34));
            Icons.paint(r, it.icon == null ? "building" : it.icon, 27, rowH / 2.0, 17, Theme.lerp(acc, Color.WHITE, Theme.night * 0.4f));

            double right = w - 12;
            if (it.badge != null) {
                r.setFont(Theme.font(Font.BOLD, 11f));
                int bw = r.getFontMetrics().stringWidth(it.badge) + 16;
                r.setColor(Theme.alpha(acc, 40));
                r.fill(new RoundRectangle2D.Double(right - bw, rowH / 2.0 - 11, bw, 22, 22, 22));
                r.setColor(Theme.lerp(acc, Theme.text(), 0.25f));
                Theme.centerText(r, it.badge, right - bw / 2.0, rowH / 2.0);
                right -= bw + 8;
            }
            r.setFont(Theme.font(Font.BOLD, 14f));
            r.setColor(Theme.text());
            r.drawString(Theme.fit(r, it.title, right - 56), 56, (float) (rowH / 2.0 - (it.sub == null ? -5 : 1)));
            if (it.sub != null) {
                r.setFont(Theme.font(Font.PLAIN, 12f));
                r.setColor(Theme.subtext());
                r.drawString(Theme.fit(r, it.sub, right - 56), 56, (float) (rowH / 2.0 + 16));
            }
            r.dispose();
        }
        // fade edges when scrolled
        if (scroll > 2) {
            g.setPaint(new GradientPaint(0, 0, Theme.dn(new Color(250, 251, 254, 230), new Color(16, 22, 56, 230)), 0, 18, Theme.dn(new Color(250, 251, 254, 0), new Color(16, 22, 56, 0))));
            g.fillRect(0, 0, w, 18);
        }
        g.dispose();
    }
}
