package campusnav.ui;

import campusnav.Anim;
import campusnav.Icons;
import campusnav.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.*;

/** Sign-in button: a gold liquid wave fills it on hover; on click it morphs into a spinner, then a tick. */
public class MorphButton extends JComponent {

    public static final int IDLE = 0, LOADING = 1, SUCCESS = 2;
    private final String text;
    private final Runnable onClick;
    private int state = IDLE;
    private boolean inside;
    private long stateAt = System.nanoTime();
    private final Anim hover = new Anim(0, 7), press = new Anim(0, 18), morph = new Anim(0, 7);

    public MorphButton(String text, Runnable onClick) {
        this.text = text;
        this.onClick = onClick;
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { inside = true; hover.to(1); }
            @Override public void mouseExited(MouseEvent e) { inside = false; hover.to(0); press.to(0); }
            @Override public void mousePressed(MouseEvent e) { press.to(1); }
            @Override public void mouseReleased(MouseEvent e) {
                press.to(0);
                if (inside && state == IDLE) onClick.run();
            }
        });
    }

    public void loading() { state = LOADING; stateAt = System.nanoTime(); morph.to(1); }
    public void success() { state = SUCCESS; stateAt = System.nanoTime(); morph.to(1); }
    public void reset() { state = IDLE; stateAt = System.nanoTime(); morph.to(0); }
    public int state() { return state; }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        int w = getWidth(), h = getHeight();
        float hv = hover.get(), pr = press.get(), m = morph.get();
        double t = (System.nanoTime() - stateAt) / 1e9;
        double now = System.nanoTime() / 1e9;

        double bw = w + (h - w) * m;
        double sc = 1 - 0.04 * pr;
        g.translate(w / 2.0, h / 2.0);
        g.scale(sc, sc);
        g.translate(-w / 2.0, -h / 2.0);
        double x = (w - bw) / 2;
        RoundRectangle2D pill = new RoundRectangle2D.Double(x, 0, bw, h, h, h);

        // glow
        g.setColor(Theme.alpha(Theme.GOLD, (int) (30 + 50 * hv)));
        g.fill(new RoundRectangle2D.Double(x - 4, 4, bw + 8, h + 2, h, h));

        Color base = state == SUCCESS ? Theme.GREEN : Theme.NAVY;
        g.setPaint(new GradientPaint((float) x, 0, Theme.lerp(base, Color.WHITE, 0.08f), (float) (x + bw), h, Theme.lerp(base, Color.BLACK, 0.15f)));
        g.fill(pill);

        if (state == IDLE || m < 0.9f) {
            // liquid wave
            Graphics2D c = (Graphics2D) g.create();
            c.clip(pill);
            double fill = -30 + hv * (bw + 60);
            Path2D wave = new Path2D.Double();
            wave.moveTo(x - 40, 0);
            for (int yy = 0; yy <= h; yy += 3) {
                double wx = x + fill + Math.sin(yy * 0.18 + now * 7) * 9;
                wave.lineTo(wx, yy);
            }
            wave.lineTo(x - 40, h);
            wave.closePath();
            c.setPaint(new GradientPaint((float) x, 0, Theme.GOLD_SOFT, (float) (x + bw), 0, Theme.GOLD));
            c.fill(wave);
            c.dispose();

            float ta = 1 - m * 1.6f;
            if (ta > 0) {
                g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Theme.clamp(ta, 0, 1)));
                g.setFont(Theme.font(Font.BOLD, 15f));
                Color tc = Theme.lerp(Color.WHITE, Theme.NAVY_DEEP, hv);
                g.setColor(tc);
                float tw = Theme.spacedWidth(g, text, 2.5f);
                float tx = (float) (w / 2.0 - tw / 2.0 - 12);
                Theme.spaced(g, text, tx, (float) (h / 2.0 + 5.5), 2.5f);
                Icons.paint(g, "arrow", tx + tw + 22 + hv * 6, h / 2.0, 18, tc);
                g.setComposite(AlphaComposite.SrcOver);
            }
        }
        if (state == LOADING && m > 0.6f) {
            double cx = w / 2.0, cy = h / 2.0, r = h * 0.28;
            g.setStroke(new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(new Color(255, 255, 255, 50));
            g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
            g.setColor(Theme.GOLD);
            double st = (t * 400) % 360;
            double ext = 80 + 60 * Math.sin(t * 4);
            g.draw(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, -st, ext, Arc2D.OPEN));
        }
        if (state == SUCCESS) {
            double cx = w / 2.0, cy = h / 2.0;
            float p = Theme.easeOutBack((float) Math.min(1, t / 0.4));
            Icons.paint(g, "check", cx, cy, 26 * p, Color.WHITE);
            double rr = h / 2.0 + t * 60;
            g.setStroke(new BasicStroke(2f));
            g.setColor(Theme.alpha(Theme.GREEN, (float) Math.max(0, 1 - t * 1.4)));
            g.draw(new Ellipse2D.Double(cx - rr, cy - rr, rr * 2, rr * 2));
        }
        g.dispose();
    }
}
