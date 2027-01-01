package campusnav.screens;
import campusnav.App;
import campusnav.Icons;
import campusnav.Theme;
import campusnav.ui.SlideToLaunch;
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.Random;


public class IntroScreen extends JPanel {

    private static final String[][] TEAM = {
            {"Mahnoor Shaikh Yaseen", "25BSSW025"},
            {"Maryam Munshara", "25BSSW007"},
            {"Roshni M. Shahid", "25BSSW019"},
            {"Muhammad Umar", "25BSSW037"},
    };
    private static final String[] DS = {"Graph", "Dijkstra", "BFS", "Queue", "Linear Search", "Bubble Sort", "ArrayList"};

    private final App app;
    private final SlideToLaunch slider;
    private final Timer timer;
    private final long t0 = System.nanoTime();

    // drifting constellation
    private final int N = 46;
    private final double[] nx = new double[N], ny = new double[N], vx = new double[N], vy = new double[N];
    private final double[][] packets = new double[4][4]; // from, to, progress, speed
    private BufferedImage topo;
    private int hoverMember = -1;
    private final Rectangle2D[] memberRects = new Rectangle2D[TEAM.length];

    public IntroScreen(App app) {
        super(null);
        this.app = app;
        setOpaque(false);
        Random r = new Random(7);
        for (int i = 0; i < N; i++) {
            nx[i] = r.nextDouble();
            ny[i] = r.nextDouble();
            vx[i] = (r.nextDouble() - 0.5) * 0.004;
            vy[i] = (r.nextDouble() - 0.5) * 0.004;
        }
        for (double[] p : packets) { p[0] = r.nextInt(N); p[1] = -1; p[2] = 1; p[3] = 0.9 + r.nextDouble(); }

        slider = new SlideToLaunch(app::showLogin);
        add(slider);

        MouseAdapter hover = new MouseAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                hoverMember = -1;
                for (int i = 0; i < memberRects.length; i++)
                    if (memberRects[i] != null && memberRects[i].contains(e.getPoint())) hoverMember = i;
            }
        };
        addMouseMotionListener(hover);

        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("ENTER"), "go");
        getActionMap().put("go", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { slider.complete(); }
        });

        timer = new Timer(16, e -> repaint());
    }

    @Override public void addNotify() { super.addNotify(); timer.start(); }
    @Override public void removeNotify() { timer.stop(); super.removeNotify(); }

    @Override
    public void doLayout() {
        int w = getWidth(), h = getHeight();
        int sw = 340, sh = 62;
        double lcx = w * 0.27;
        double cy = h * 0.38, R = logoR(w, h);
        int y = (int) Math.min(h - 100, cy + R + 150);
        slider.setBounds((int) (lcx - sw / 2.0), y, sw, sh);
        topo = null;
    }

    private double secs() { return (System.nanoTime() - t0) / 1e9; }

    private static double logoR(int w, int h) { return Math.min(h * 0.18, w * 0.13); }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        int w = getWidth(), h = getHeight();
        double t = secs();

        // background (gradients + contour lines, cached per size)
        if (topo == null || topo.getWidth() != w || topo.getHeight() != h) topo = makeTopo(w, h);
        g.drawImage(topo, 0, 0, null);
        paintConstellation(g, w, h, t);

        // top strip
        g.setFont(Theme.font(Font.BOLD, 12f));
        g.setColor(new Color(255, 255, 255, 150));
        Theme.spaced(g, "HITMS  \u2022  FACULTY OF COMPUTING & EMERGING TECHNOLOGY", 36, 38, 1.6f);
        g.setFont(Theme.font(Font.PLAIN, 12f));
        String ver = "Java Swing  \u2022  v1.0";
        g.drawString(ver, w - 36 - g.getFontMetrics().stringWidth(ver), 38);

        paintLogo(g, w, h, t);
        paintInfo(g, w, h, t);

        slider.setAppear(Theme.step(t, 1.5, 0.6));
        g.dispose();
    }

    /* ------------------------------------------------------------------ logo column */
    private void paintLogo(Graphics2D g, int w, int h, double t) {
        double cx = w * 0.27, cy = h * 0.38;
        double R = logoR(w, h);
        float pin = Theme.easeOutBack((float) Theme.clamp(t / 0.95, 0, 1));
        float ring = Theme.step(t, 0.35, 0.8);

        // halo
        double pulse = 0.5 + 0.5 * Math.sin(t * 2.0);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx, cy), (float) (R * 2.1),
                new float[]{0f, 0.55f, 1f},
                new Color[]{Theme.alpha(Theme.GOLD, (int) ((60 + 40 * pulse) * ring)), Theme.alpha(Theme.GOLD, (int) (18 * ring)), Theme.alpha(Theme.GOLD, 0)}));
        g.fill(new Ellipse2D.Double(cx - R * 2.1, cy - R * 2.1, R * 4.2, R * 4.2));

        // rotating dashed orbit
        Graphics2D o = (Graphics2D) g.create();
        o.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, ring));
        o.translate(cx, cy);
        o.rotate(t * 0.35);
        o.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{2f, 11f}, 0f));
        o.setColor(Theme.alpha(Theme.GOLD, 200));
        double r1 = R + 26;
        o.draw(new Ellipse2D.Double(-r1, -r1, r1 * 2, r1 * 2));
        o.rotate(-t * 0.8);
        double r2 = R + 50;
        o.setStroke(new BasicStroke(1.2f));
        o.setColor(new Color(150, 170, 255, 90));
        o.draw(new Ellipse2D.Double(-r2, -r2, r2 * 2, r2 * 2));
        for (int i = 0; i < 3; i++) {
            double a = i * Math.PI * 2 / 3;
            double px = Math.cos(a) * r2, py = Math.sin(a) * r2;
            o.setColor(i == 0 ? Theme.GOLD : new Color(160, 180, 255));
            o.fill(new Ellipse2D.Double(px - 5, py - 5, 10, 10));
            o.setColor(Theme.alpha(o.getColor(), 60));
            o.fill(new Ellipse2D.Double(px - 10, py - 10, 20, 20));
        }
        o.dispose();

        // logo disc
        double rr = R * pin;
        if (rr > 1) {
            g.setColor(new Color(0, 0, 0, 90));
            g.fill(new Ellipse2D.Double(cx - rr - 4, cy - rr + 8, rr * 2 + 8, rr * 2 + 8));
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(cx - rr - 7, cy - rr - 7, rr * 2 + 14, rr * 2 + 14));
            Theme.drawLogo(g, cx, cy, rr);
        }

        // captions under the logo
        float cap = Theme.step(t, 0.9, 0.6);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, cap));
        g.setFont(Theme.font(Font.BOLD, 15f));
        g.setColor(Color.WHITE);
        Theme.centerText(g, "Hyderabad Institute for Technology", cx, cy + R + 72 - (1 - cap) * 10);
        Theme.centerText(g, "and Management Sciences", cx, cy + R + 94 - (1 - cap) * 10);
        g.setFont(Theme.font(Font.PLAIN, 12.5f));
        g.setColor(new Color(190, 200, 240, 200));
        Theme.centerText(g, "Department of Computer Sciences & Related Studies", cx, cy + R + 119);
        g.setComposite(AlphaComposite.SrcOver);

        float hint = Theme.step(t, 2.0, 0.6);
        g.setFont(Theme.font(Font.PLAIN, 11.5f));
        g.setColor(new Color(255, 255, 255, (int) (110 * hint)));
        Theme.centerText(g, "or press Enter", cx, slider.getY() + slider.getHeight() + 22);
    }

    /* ------------------------------------------------------------------ info column */
    private void paintInfo(Graphics2D g, int w, int h, double t) {
        double x = w * 0.5, colW = Math.min(w * 0.44, 640);
        double y = h * 0.15;

        // eyebrow
        float e1 = Theme.step(t, 0.3, 0.5);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, e1));
        g.setColor(Theme.GOLD);
        g.fill(new RoundRectangle2D.Double(x, y - 10, 28, 3, 3, 3));
        g.setFont(Theme.font(Font.BOLD, 12.5f));
        Theme.spaced(g, "DATA STRUCTURES LAB  \u00b7  PROJECT", (float) (x + 40), (float) y - 4, 2.4f);
        g.setComposite(AlphaComposite.SrcOver);

        // title lines revealed from below
        float ts = (float) Theme.clamp(h * 0.068, 38, 62);
        g.setFont(Theme.display(ts));
        FontMetrics fm = g.getFontMetrics();
        double l1 = y + 18 + fm.getAscent();
        double l2 = l1 + fm.getHeight() * 0.98;
        revealText(g, "Campus Navigation", x, l1, fm, Theme.step(t, 0.45, 0.6), Color.WHITE, null);
        revealText(g, "& Assistance System", x, l2, fm, Theme.step(t, 0.6, 0.6), Theme.GOLD, Theme.GOLD_SOFT);

        // tagline
        float d = Theme.step(t, 0.85, 0.5);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, d));
        g.setFont(Theme.font(Font.PLAIN, 15f));
        g.setColor(new Color(205, 212, 245));
        double ty = l2 + 38;
        g.drawString("Find any place on campus and walk the shortest way there \u2014", (float) x, (float) ty);
        g.drawString("with live road blocking, emergency routes and a help-desk queue.", (float) x, (float) (ty + 22));
        g.setComposite(AlphaComposite.SrcOver);

        // instructor + section cards
        double cy = ty + 50;
        double cw = (colW - 14) / 2;
        float c1 = Theme.step(t, 1.0, 0.55);
        infoCard(g, x, cy + (1 - c1) * 18, cw, 70, "user", "COURSE INSTRUCTOR", "Sir Mohid Hassan", c1, true);
        float c2 = Theme.step(t, 1.1, 0.55);
        infoCard(g, x + cw + 14, cy + (1 - c2) * 18, cw, 70, "building", "SECTION / BATCH", "25 Software Alpha", c2, false);

        // team
        double my = cy + 100;
        float tl = Theme.step(t, 1.15, 0.5);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, tl));
        g.setFont(Theme.font(Font.BOLD, 12f));
        g.setColor(new Color(180, 190, 235));
        Theme.spaced(g, "GROUP MEMBERS", (float) x, (float) my, 2.2f);
        g.setColor(new Color(255, 255, 255, 30));
        g.fill(new Rectangle2D.Double(x + 132, my - 4, colW - 132, 1));
        g.setComposite(AlphaComposite.SrcOver);

        double mh = 54, gap = 10;
        double mw = (colW - gap) / 2;
        for (int i = 0; i < TEAM.length; i++) {
            int col = i % 2, row = i / 2;
            double mx = x + col * (mw + gap);
            double myy = my + 14 + row * (mh + gap);
            float a = Theme.step(t, 1.25 + i * 0.09, 0.5);
            memberRects[i] = new Rectangle2D.Double(mx, myy, mw, mh);
            memberCard(g, mx + (1 - a) * 30, myy, mw, mh, TEAM[i][0], TEAM[i][1], a, i == hoverMember, i, t);
        }

        // data structures chips
        int rows = (TEAM.length + 1) / 2;
        double cyy = my + 14 + rows * (mh + gap) + 16;
        float chipFont = 11.5f;
        int pad = 24;
        while (true) { // shrink chips until all seven fit on one row
            g.setFont(Theme.font(Font.BOLD, chipFont));
            double total = 0;
            for (String ds : DS) total += g.getFontMetrics().stringWidth(ds) + pad + 8;
            if (total - 8 <= colW || chipFont <= 9.5f) break;
            chipFont -= 0.5f;
            pad = Math.max(16, pad - 2);
        }
        double cx = x;
        for (int i = 0; i < DS.length; i++) {
            float a = Theme.step(t, 1.7 + i * 0.06, 0.4);
            int sw = g.getFontMetrics().stringWidth(DS[i]) + pad;
            if (cx + sw > x + colW) { cx = x; cyy += 34; }
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            RoundRectangle2D chip = new RoundRectangle2D.Double(cx, cyy, sw, 26, 26, 26);
            g.setColor(new Color(255, 255, 255, 14));
            g.fill(chip);
            g.setColor(Theme.alpha(Theme.GOLD, 110));
            g.setStroke(new BasicStroke(1f));
            g.draw(chip);
            g.setColor(new Color(255, 230, 160));
            g.drawString(DS[i], (float) (cx + pad / 2.0), (float) (cyy + 17.5));
            cx += sw + 8;
        }
        g.setComposite(AlphaComposite.SrcOver);
    }

    private void revealText(Graphics2D g, String s, double x, double baseline, FontMetrics fm, float p, Color c1, Color c2) {
        Graphics2D t = (Graphics2D) g.create();
        t.clip(new Rectangle2D.Double(x - 4, baseline - fm.getAscent() - 4, getWidth(), fm.getHeight() + 8));
        double off = (1 - p) * fm.getHeight();
        if (c2 != null) t.setPaint(new GradientPaint((float) x, 0, c1, (float) (x + fm.stringWidth(s)), 0, c2));
        else t.setColor(c1);
        t.drawString(s, (float) x, (float) (baseline + off));
        t.dispose();
    }

    private void infoCard(Graphics2D g, double x, double y, double w, double h, String icon, String label, String value, float a, boolean gold) {
        Graphics2D c = (Graphics2D) g.create();
        c.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
        RoundRectangle2D rr = new RoundRectangle2D.Double(x, y, w, h, 20, 20);
        c.setPaint(new GradientPaint((float) x, (float) y, new Color(255, 255, 255, 26), (float) (x + w), (float) (y + h), new Color(255, 255, 255, 8)));
        c.fill(rr);
        c.setColor(gold ? Theme.alpha(Theme.GOLD, 120) : new Color(255, 255, 255, 40));
        c.setStroke(new BasicStroke(1.1f));
        c.draw(rr);
        double ic = y + h / 2;
        c.setColor(gold ? Theme.GOLD : new Color(120, 140, 255));
        c.fill(new Ellipse2D.Double(x + 14, ic - 20, 40, 40));
        Icons.paint(c, icon, x + 34, ic, 20, Theme.NAVY_DEEP);
        c.setFont(Theme.font(Font.BOLD, 10.5f));
        c.setColor(new Color(180, 190, 235));
        Theme.spaced(c, label, (float) (x + 66), (float) (ic - 6), 1.6f);
        float fs = 17f;
        c.setFont(Theme.font(Font.BOLD, fs));
        while (fs > 12.5f && c.getFontMetrics().stringWidth(value) > w - 80) c.setFont(Theme.font(Font.BOLD, fs -= 0.5f));
        c.setColor(Color.WHITE);
        c.drawString(Theme.fit(c, value, w - 80), (float) (x + 66), (float) (ic + 16));
        c.dispose();
    }

    private void memberCard(Graphics2D g, double x, double y, double w, double h, String name, String roll, float a, boolean hov, int i, double t) {
        Graphics2D c = (Graphics2D) g.create();
        c.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
        double lift = hov ? 3 : 0;
        y -= lift;
        RoundRectangle2D rr = new RoundRectangle2D.Double(x, y, w, h, 16, 16);
        c.setColor(hov ? new Color(255, 255, 255, 34) : new Color(255, 255, 255, 14));
        c.fill(rr);
        c.setColor(hov ? Theme.alpha(Theme.GOLD, 180) : new Color(255, 255, 255, 30));
        c.draw(rr);
        // avatar with initials and a rotating gold arc
        double ax = x + 12, ay = y + h / 2 - 17;
        Color[] tones = {new Color(0x5B7CFA), new Color(0xF28C38), new Color(0x12A37F), new Color(0xE5484D), new Color(0x9B6BFF)};
        c.setPaint(new GradientPaint((float) ax, (float) ay, tones[i % tones.length], (float) (ax + 34), (float) (ay + 34), Theme.NAVY));
        c.fill(new Ellipse2D.Double(ax, ay, 34, 34));
        c.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        c.setColor(Theme.GOLD);
        double start = (t * (hov ? 260 : 60) + i * 70) % 360;
        c.draw(new Arc2D.Double(ax - 3, ay - 3, 40, 40, start, hov ? 300 : 90, Arc2D.OPEN));
        c.setFont(Theme.font(Font.BOLD, 12.5f));
        c.setColor(Color.WHITE);
        Theme.centerText(c, initials(name), ax + 17, ay + 17);
        float fs = 14f;
        c.setFont(Theme.font(Font.BOLD, fs));
        while (fs > 11.5f && c.getFontMetrics().stringWidth(name) > w - 66) c.setFont(Theme.font(Font.BOLD, fs -= 0.5f));
        c.drawString(Theme.fit(c, name, w - 66), (float) (x + 56), (float) (y + h / 2 - 2));
        c.setFont(Theme.font(Font.PLAIN, 12f));
        c.setColor(hov ? Theme.GOLD_SOFT : new Color(175, 185, 230));
        c.drawString(roll, (float) (x + 56), (float) (y + h / 2 + 15));
        c.dispose();
    }

    private static String initials(String n) {
        String[] p = n.replace(".", "").split(" ");
        if (p.length == 1) return p[0].substring(0, Math.min(2, p[0].length())).toUpperCase();
        return ("" + p[0].charAt(0) + p[p.length - 1].charAt(0)).toUpperCase();
    }

    /* ------------------------------------------------------------------ background art */
    private void paintConstellation(Graphics2D g, int w, int h, double t) {
        for (int i = 0; i < N; i++) {
            nx[i] += vx[i] * 0.06; ny[i] += vy[i] * 0.06;
            if (nx[i] < 0 || nx[i] > 1) vx[i] = -vx[i];
            if (ny[i] < 0 || ny[i] > 1) vy[i] = -vy[i];
        }
        double maxD = Math.min(w, h) * 0.2;
        g.setStroke(new BasicStroke(1f));
        for (int i = 0; i < N; i++) {
            for (int j = i + 1; j < N; j++) {
                double dx = (nx[i] - nx[j]) * w, dy = (ny[i] - ny[j]) * h;
                double d = Math.sqrt(dx * dx + dy * dy);
                if (d < maxD) {
                    g.setColor(new Color(150, 170, 255, (int) (38 * (1 - d / maxD))));
                    g.draw(new Line2D.Double(nx[i] * w, ny[i] * h, nx[j] * w, ny[j] * h));
                }
            }
        }
        for (int i = 0; i < N; i++) {
            g.setColor(new Color(190, 205, 255, 90));
            g.fill(new Ellipse2D.Double(nx[i] * w - 2, ny[i] * h - 2, 4, 4));
        }
        // gold "data packets" hopping to the nearest neighbour, like a path search
        for (double[] p : packets) {
            if (p[2] >= 1) {
                int from = (int) (p[1] < 0 ? p[0] : p[1]);
                int best = -1;
                double bd = 1e9;
                for (int j = 0; j < N; j++) {
                    if (j == from || j == (int) p[0]) continue;
                    double dx = (nx[from] - nx[j]) * w, dy = (ny[from] - ny[j]) * h;
                    double d = dx * dx + dy * dy;
                    if (d < bd && Math.random() > 0.3) { bd = d; best = j; }
                }
                if (best < 0) best = (from + 1) % N;
                p[0] = from; p[1] = best; p[2] = 0;
            }
            p[2] += 0.016 * p[3];
            int a = (int) p[0], b = (int) p[1];
            double px = nx[a] * w + (nx[b] - nx[a]) * w * p[2];
            double py = ny[a] * h + (ny[b] - ny[a]) * h * p[2];
            g.setColor(Theme.alpha(Theme.GOLD, 90));
            g.setStroke(new BasicStroke(1.6f));
            g.draw(new Line2D.Double(nx[a] * w, ny[a] * h, px, py));
            g.setColor(Theme.alpha(Theme.GOLD, 60));
            g.fill(new Ellipse2D.Double(px - 7, py - 7, 14, 14));
            g.setColor(Theme.GOLD_SOFT);
            g.fill(new Ellipse2D.Double(px - 3, py - 3, 6, 6));
        }
    }

    private BufferedImage makeTopo(int w, int h) {
        BufferedImage img = new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        Theme.hq(g);
        g.setPaint(new GradientPaint(0, 0, Theme.INK, w, h, new Color(0x1A2363)));
        g.fillRect(0, 0, w, h);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(w * 0.85, h * 0.1), (float) (w * 0.55),
                new float[]{0f, 1f}, new Color[]{Theme.alpha(Theme.GOLD, 46), Theme.alpha(Theme.GOLD, 0)}));
        g.fillRect(0, 0, w, h);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(w * 0.22, h * 0.55), (float) (w * 0.45),
                new float[]{0f, 1f}, new Color[]{new Color(70, 95, 220, 70), new Color(70, 95, 220, 0)}));
        g.fillRect(0, 0, w, h);
        g.setStroke(new BasicStroke(1f));
        double[][] centers = {{w * 0.82, h * 0.78}, {w * 0.12, h * 0.15}};
        for (double[] c : centers) {
            for (int k = 1; k <= 14; k++) {
                Path2D p = new Path2D.Double();
                double base = k * Math.min(w, h) * 0.045;
                for (int s = 0; s <= 180; s++) {
                    double a = s / 180.0 * Math.PI * 2;
                    double rr = base * (1 + 0.12 * Math.sin(3 * a + k * 0.7) + 0.07 * Math.sin(5 * a - k));
                    double px = c[0] + Math.cos(a) * rr * 1.3, py = c[1] + Math.sin(a) * rr;
                    if (s == 0) p.moveTo(px, py); else p.lineTo(px, py);
                }
                g.setColor(new Color(160, 180, 255, k % 4 == 0 ? 26 : 13));
                g.draw(p);
            }
        }
        g.dispose();
        return img;
    }
}
