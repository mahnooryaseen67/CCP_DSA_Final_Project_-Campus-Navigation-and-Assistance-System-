package campusnav.ui;

import campusnav.Icons;
import campusnav.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

/** "Slide to launch" control: drag the gold knob to the end (or click the track). */
public class SlideToLaunch extends JComponent {

    private final Runnable onDone;
    private double knob;           // 0..1
    private double from, to;       // animation endpoints
    private long animStart;
    private boolean animating, dragging, done, hover;
    private int grabOffset;
    private float appear = 0f;
    private final long born = System.nanoTime();

    public SlideToLaunch(Runnable onDone) {
        this.onDone = onDone;
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        MouseAdapter m = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (done) return;
                double kx = knobX();
                if (Math.abs(e.getX() - (kx + knobR())) <= knobR() + 4) {
                    dragging = true;
                    animating = false;
                    grabOffset = (int) (e.getX() - kx);
                } else {
                    complete();
                }
            }
            @Override public void mouseDragged(MouseEvent e) {
                if (!dragging) return;
                double range = range();
                knob = Theme.clamp((e.getX() - grabOffset - pad()) / range, 0, 1);
                repaint();
            }
            @Override public void mouseReleased(MouseEvent e) {
                if (!dragging) return;
                dragging = false;
                if (knob > 0.82) complete();
                else animateTo(0);
            }
            @Override public void mouseEntered(MouseEvent e) { hover = true; }
            @Override public void mouseExited(MouseEvent e) { hover = false; }
        };
        addMouseListener(m);
        addMouseMotionListener(m);
    }

    public void setAppear(float a) { appear = a; }

    public void complete() {
        if (done) return;
        done = true;
        animateTo(1);
        Timer t = new Timer(520, e -> onDone.run());
        t.setRepeats(false);
        t.start();
    }

    private void animateTo(double target) {
        from = knob;
        to = target;
        animStart = System.nanoTime();
        animating = true;
    }

    private double pad() { return 6; }
    private double knobR() { return (getHeight() - 12) / 2.0; }
    private double range() { return getWidth() - 2 * pad() - 2 * knobR(); }
    private double knobX() { return pad() + knob * range(); }

    @Override
    protected void paintComponent(Graphics g0) {
        if (animating) {
            float p = (System.nanoTime() - animStart) / 1e9f / (to > from ? 0.42f : 0.55f);
            knob = from + (to - from) * (to > from ? Theme.easeInOutCubic(p) : Theme.easeOutBack(p));
            if (p >= 1) { knob = to; animating = false; }
        }
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Theme.clamp(appear, 0, 1)));
        int w = getWidth(), h = getHeight();
        double t = (System.nanoTime() - born) / 1e9;

        // track
        RoundRectangle2D track = new RoundRectangle2D.Double(0, 0, w, h, h, h);
        g.setColor(new Color(255, 255, 255, hover ? 26 : 18));
        g.fill(track);
        g.setStroke(new BasicStroke(1.4f));
        g.setPaint(new GradientPaint(0, 0, Theme.alpha(Theme.GOLD, 150), w, 0, new Color(255, 255, 255, 40)));
        g.draw(new RoundRectangle2D.Double(0.7, 0.7, w - 1.4, h - 1.4, h, h));

        // filled trail
        double kx = knobX(), r = knobR();
        if (knob > 0.001) {
            g.setPaint(new GradientPaint(0, 0, Theme.alpha(Theme.GOLD, 40), (float) (kx + r), 0, Theme.alpha(Theme.GOLD, 150)));
            g.fill(new RoundRectangle2D.Double(pad(), pad(), kx - pad() + 2 * r, 2 * r, 2 * r, 2 * r));
        }

        // label with moving shimmer
        g.setFont(Theme.font(Font.BOLD, 13.5f));
        String label = done ? "LAUNCHING" : "SLIDE TO LAUNCH";
        float lw = Theme.spacedWidth(g, label, 3.2f);
        float lx = (float) (w / 2.0 - lw / 2.0 + r * 0.6);
        float ly = (float) (h / 2.0 + 5);
        float shimmer = (float) ((t * 0.55) % 1.0);
        float sx = lx - 60 + shimmer * (lw + 120);
        float textAlpha = (float) (1 - knob * 1.4);
        if (textAlpha > 0) {
            Color base = new Color(255, 255, 255, (int) (110 * textAlpha));
            Color hi = new Color(255, 236, 170, (int) (255 * textAlpha));
            g.setPaint(new LinearGradientPaint(sx - 50, 0, sx + 50, 0, new float[]{0f, 0.5f, 1f}, new Color[]{base, hi, base}));
            Theme.spaced(g, label, lx, ly, 3.2f);
        }

        // chevrons hinting direction
        for (int i = 0; i < 3; i++) {
            double ph = (t * 1.6 - i * 0.22) % 1.0;
            int a = (int) (Math.max(0, Math.sin(ph * Math.PI)) * 150 * Math.max(0, 1 - knob * 2));
            Icons.paint(g, "chevron", w - 34 - (2 - i) * 11, h / 2.0, 14, new Color(255, 220, 120, a));
        }

        // knob
        double cy = h / 2.0;
        double glow = 0.5 + 0.5 * Math.sin(t * 3.2);
        g.setColor(Theme.alpha(Theme.GOLD, (int) (40 + 50 * glow)));
        g.fill(new Ellipse2D.Double(kx - 6, cy - r - 6, 2 * r + 12, 2 * r + 12));
        g.setPaint(new GradientPaint((float) kx, (float) (cy - r), Theme.GOLD_SOFT, (float) kx, (float) (cy + r), Theme.GOLD));
        g.fill(new Ellipse2D.Double(kx, cy - r, 2 * r, 2 * r));
        g.setColor(new Color(255, 255, 255, 120));
        g.setStroke(new BasicStroke(1.5f));
        g.draw(new Ellipse2D.Double(kx + 1.5, cy - r + 1.5, 2 * r - 3, 2 * r - 3));
        Icons.paint(g, done ? "check" : "arrow", kx + r, cy, 22, Theme.NAVY_DEEP);
        g.dispose();
    }
}
