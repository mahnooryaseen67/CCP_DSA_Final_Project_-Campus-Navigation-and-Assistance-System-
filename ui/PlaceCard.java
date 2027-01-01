package campusnav.ui;

import campusnav.Anim;
import campusnav.Icons;
import campusnav.Theme;
import campusnav.ds.Location;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Consumer;

/** Pop-over that floats above a building: details, distance and quick actions. */
public class PlaceCard extends JPanel {

    public static final int W = 320, H = 176;
    private Location place;
    private String distance = "";
    private final PillButton fromBtn, goBtn;
    private final Anim show = new Anim(0, 12);
    private boolean pointerDown = true;

    public PlaceCard(Consumer<Location> setStart, Consumer<Location> navigate, Runnable onClose) {
        super(null);
        setOpaque(false);
        setVisible(false);
        fromBtn = new PillButton("Start here", "walk", PillButton.SECONDARY, () -> setStart.accept(place));
        goBtn = new PillButton("Navigate", "go", PillButton.PRIMARY, () -> navigate.accept(place));
        add(fromBtn);
        add(goBtn);
        addMouseListener(new MouseAdapter() {
            @Override public void mouseReleased(MouseEvent e) {
                if (Point2D.distance(e.getX(), e.getY(), W - 30, 28) < 14) onClose.run();
            }
        });
    }

    public void setPlace(Location l, String dist) {
        place = l;
        distance = dist;
        show.set(0);
        show.to(1);
        setVisible(true);
        doLayout();
    }

    public Location place() { return place; }

    public void hideCard() { place = null; setVisible(false); }

    public void setPointerDown(boolean d) {
        if (d != pointerDown) { pointerDown = d; doLayout(); }
    }

    public float appear() { return show.get(); }

    @Override
    public void doLayout() {
        int top = pointerDown ? 0 : 12;
        fromBtn.setBounds(16, top + 116, 136, 42);
        goBtn.setBounds(160, top + 116, 144, 42);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        if (place == null) return;
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        float p = show.get();
        int top = pointerDown ? 0 : 12;
        int bh = H - 12;
        Theme.glass(g, 0, top, W, bh, 24);
        // pointer
        Path2D tip = new Path2D.Double();
        if (pointerDown) {
            tip.moveTo(W / 2.0 - 11, bh - 1); tip.lineTo(W / 2.0 + 11, bh - 1); tip.lineTo(W / 2.0, bh + 11); tip.closePath();
        } else {
            tip.moveTo(W / 2.0 - 11, top + 1); tip.lineTo(W / 2.0 + 11, top + 1); tip.lineTo(W / 2.0, 1); tip.closePath();
        }
        g.setColor(Theme.dn(new Color(248, 249, 253), new Color(14, 20, 50)));
        g.fill(tip);

        Color acc = place.category.color;
        g.setFont(Theme.font(Font.BOLD, 10.5f));
        String cat = place.category.label.toUpperCase();
        int cw = (int) Theme.spacedWidth(g, cat, 1.3f) + 20;
        g.setColor(Theme.alpha(acc, 0.16f));
        g.fill(new RoundRectangle2D.Double(16, top + 16, cw, 22, 22, 22));
        g.setColor(Theme.lerp(acc, Theme.text(), Theme.night * 0.2f));
        Theme.spaced(g, cat, 26, top + 31, 1.3f);

        g.setFont(Theme.display(18f));
        g.setColor(Theme.text());
        g.drawString(Theme.fit(g, place.name, W - 60), 16, top + 64);
        g.setFont(Theme.font(Font.PLAIN, 12.5f));
        g.setColor(Theme.subtext());
        g.drawString(Theme.fit(g, place.description, W - 32), 16, top + 84);
        Icons.paint(g, "walk", 24, top + 101, 14, Theme.dn(Theme.NAVY, Theme.GOLD));
        g.setFont(Theme.font(Font.BOLD, 12f));
        g.setColor(Theme.dn(Theme.NAVY, Theme.GOLD));
        g.drawString(Theme.fit(g, distance, W - 50), 36, top + 105);

        Icons.paint(g, "close", W - 30, top + 28, 13, Theme.subtext());
        if (p < 1) { // pop-in scale is faked by a fading veil
            g.setColor(Theme.dn(new Color(255, 255, 255, (int) (255 * (1 - p))), new Color(14, 20, 50, (int) (255 * (1 - p)))));
            g.fill(new RoundRectangle2D.Double(0, top, W, bh, 24, 24));
        }
        g.dispose();
    }
}
