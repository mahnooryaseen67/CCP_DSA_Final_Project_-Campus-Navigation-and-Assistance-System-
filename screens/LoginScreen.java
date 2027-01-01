package campusnav.screens;

import campusnav.App;
import campusnav.Anim;
import campusnav.Icons;
import campusnav.Theme;
import campusnav.ds.CampusData;
import campusnav.ds.CampusGraph;
import campusnav.ds.Location;
import campusnav.map.MapRenderer;
import campusnav.map.Walker;
import campusnav.ui.GlassField;
import campusnav.ui.MorphButton;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.*;
import java.util.ArrayList;

/** Login page over a living night map of the campus. */
public class LoginScreen extends JPanel {

    private final App app;
    private final Timer timer;
    private final long t0 = System.nanoTime();
    private final MapRenderer renderer;
    private final MapRenderer.State st = new MapRenderer.State();
    private final ArrayList<Point2D> loop = new ArrayList<>();
    private double loopLen;

    private final Card card = new Card();
    private final GlassField user = new GlassField("Username", "user", false);
    private final GlassField pass = new GlassField("Password", "lock", true);
    private final MorphButton signIn;
    private final GuestLink guest;
    private String error = "";
    private long shakeAt;
    private java.awt.image.BufferedImage shade, cardBg;

    public LoginScreen(App app) {
        super(null);
        this.app = app;
        setOpaque(false);
        Theme.night = 1f;

        CampusGraph g = CampusData.build();
        renderer = new MapRenderer(g);
        renderer.ensureCache();
        int[] stops = {byName(g, "Main Gate"), byName(g, "CS Department"), byName(g, "Central Garden"),
                byName(g, "Auditorium"), byName(g, "Cafeteria"), byName(g, "Main Gate")};
        for (int i = 0; i + 1 < stops.length; i++) {
            ArrayList<Location> p = g.shortestPath(stops[i], stops[i + 1]).path;
            for (int k = (i == 0 ? 0 : 1); k < p.size(); k++) loop.add(new Point2D.Double(p.get(k).x, p.get(k).y));
        }
        for (int i = 0; i + 1 < loop.size(); i++) loopLen += loop.get(i).distance(loop.get(i + 1));

        signIn = new MorphButton("SIGN IN", this::attempt);
        guest = new GuestLink(() -> success("Guest"));
        card.add(user);
        card.add(pass);
        card.add(signIn);
        card.add(guest);
        add(card);
        user.field.addActionListener(e -> pass.field.requestFocusInWindow());
        pass.field.addActionListener(e -> attempt());

        timer = new Timer(16, e -> {
            Theme.night = 1f;
            layoutCard();
            repaint();
        });
    }

    private static int byName(CampusGraph g, String n) {
        for (Location l : g.getVertices()) if (l.name.equals(n)) return l.id;
        return 0;
    }

    @Override public void addNotify() {
        super.addNotify();
        timer.start();
        SwingUtilities.invokeLater(user.field::requestFocusInWindow);
    }
    @Override public void removeNotify() { timer.stop(); super.removeNotify(); }

    private void attempt() {
        if (signIn.state() != MorphButton.IDLE) return;
        String u = user.getText().trim(), p = pass.getText();
        if (u.isEmpty() || p.isEmpty()) {
            fail("Please enter your username and password.");
            return;
        }
        signIn.loading();
        error = "";
        Timer t = new Timer(900, e -> {
            boolean ok = (u.equalsIgnoreCase("student") && p.equals("hitms123"))
                    || (u.equalsIgnoreCase("admin") && p.equals("admin123"));
            if (ok) success(Character.toUpperCase(u.charAt(0)) + u.substring(1).toLowerCase());
            else {
                signIn.reset();
                fail("Wrong username or password. Try the demo login below.");
            }
        });
        t.setRepeats(false);
        t.start();
    }

    private void fail(String msg) {
        error = msg;
        shakeAt = System.nanoTime();
        user.setError(user.getText().trim().isEmpty() || !msg.startsWith("Please"));
        pass.setError(true);
    }

    private void success(String name) {
        error = "";
        signIn.success();
        Timer t = new Timer(650, e -> app.showNavigator(name));
        t.setRepeats(false);
        t.start();
    }

    private void layoutCard() {
        int w = getWidth(), h = getHeight();
        int cw = 410, ch = 540;
        int x = (int) (w - cw - Math.max(50, w * 0.08));
        double st = (System.nanoTime() - shakeAt) / 1e9;
        if (shakeAt != 0 && st < 0.7) x += (int) (Math.sin(st * 42) * 14 * Math.exp(-st * 5));
        int y = (h - ch) / 2;
        float in = Theme.step((System.nanoTime() - t0) / 1e9, 0.15, 0.7);
        y += (int) ((1 - in) * 40);
        card.setBounds(x, y, cw, ch);
    }

    @Override
    public void doLayout() { layoutCard(); }

    /* ================================================================== painting */
    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        int w = getWidth(), h = getHeight();
        double t = (System.nanoTime() - t0) / 1e9;

        // living night map, slowly drifting
        g.setColor(new Color(0x050918));
        g.fillRect(0, 0, w, h);
        double s = Math.max(w / 1500.0, h / 950.0);
        double cx = 1200 + Math.sin(t * 0.07) * 260, cy = 760 + Math.cos(t * 0.05) * 140;
        st.night = 1f;
        st.time = t;
        st.scale = s;
        st.view = new Rectangle2D.Double(cx - w / 2.0 / s, cy - h / 2.0 / s, w / s, h / s);
        java.awt.geom.AffineTransform base = g.getTransform();
        g.translate(w / 2.0, h / 2.0);
        g.scale(s, s);
        g.translate(-cx, -cy);
        renderer.drawStatic(g, st, s * Math.max(1, base.getScaleX()));
        renderer.paintDynamic(g, st);
        g.setTransform(base);
        // walker on its loop
        double d = (t * 120) % loopLen;
        double acc = 0;
        for (int i = 0; i + 1 < loop.size(); i++) {
            Point2D a = loop.get(i), b = loop.get(i + 1);
            double len = a.distance(b);
            if (d <= acc + len) {
                double k = (d - acc) / len;
                double wx = a.getX() + (b.getX() - a.getX()) * k, wy = a.getY() + (b.getY() - a.getY()) * k;
                Walker.paint(g, (wx - cx) * s + w / 2.0, (wy - cy) * s + h / 2.0, s * 1.2, t * 10, true, b.getX() < a.getX() - 1, 1f, false, t);
                break;
            }
            acc += len;
        }

        // shading so text stays readable (cached per size)
        if (shade == null || shade.getWidth() != w || shade.getHeight() != h) {
            shade = new java.awt.image.BufferedImage(Math.max(1, w), Math.max(1, h), java.awt.image.BufferedImage.TYPE_INT_ARGB);
            Graphics2D sg = shade.createGraphics();
            sg.setPaint(new GradientPaint(0, 0, new Color(6, 10, 32, 238), (float) (w * 0.62), 0, new Color(6, 10, 32, 120)));
            sg.fillRect(0, 0, w, h);
            sg.setPaint(new RadialGradientPaint(new Point2D.Double(w * 0.78, h * 0.5), (float) (w * 0.4), new float[]{0f, 1f},
                    new Color[]{Theme.alpha(Theme.GOLD, 34), Theme.alpha(Theme.GOLD, 0)}));
            sg.fillRect(0, 0, w, h);
            sg.dispose();
        }
        g.drawImage(shade, 0, 0, null);

        paintLeft(g, w, h, t);
        g.dispose();
    }

    private void paintLeft(Graphics2D g, int w, int h, double t) {
        double x = Math.max(56, w * 0.07);
        double top = h * 0.16;
        float a0 = Theme.step(t, 0.1, 0.6);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a0));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(x, top - 26, 52, 52));
        Theme.drawLogo(g, x + 26, top, 24);
        g.setFont(Theme.display(17f));
        g.drawString("HITMS", (float) (x + 66), (float) (top - 2));
        g.setFont(Theme.font(Font.PLAIN, 12.5f));
        g.setColor(new Color(190, 200, 240));
        g.drawString("Campus Navigation & Assistance System", (float) (x + 66), (float) (top + 17));

        float hs = (float) Theme.clamp(h * 0.075, 40, 66);
        g.setFont(Theme.display(hs));
        FontMetrics fm = g.getFontMetrics();
        double y1 = top + 70 + fm.getAscent();
        float a1 = Theme.step(t, 0.25, 0.6), a2 = Theme.step(t, 0.4, 0.6);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a1));
        g.setColor(Color.WHITE);
        g.drawString("Find your way,", (float) x, (float) (y1 + (1 - a1) * 20));
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a2));
        double y2 = y1 + fm.getHeight() * 0.95;
        g.setPaint(new GradientPaint((float) x, 0, Theme.GOLD, (float) (x + fm.stringWidth("the smart way.")), 0, Theme.GOLD_SOFT));
        g.drawString("the smart way.", (float) x, (float) (y2 + (1 - a2) * 20));

        float a3 = Theme.step(t, 0.55, 0.6);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a3));
        g.setFont(Theme.font(Font.PLAIN, 15f));
        g.setColor(new Color(200, 208, 242));
        double py = y2 + 42;
        g.drawString("Shortest walking routes across campus, live road closures,", (float) x, (float) py);
        g.drawString("one-tap emergency guidance and a fair help-desk queue.", (float) x, (float) (py + 23));

        String[][] feats = {
                {"route", "Shortest path", "Dijkstra finds the quickest walk"},
                {"barrier", "Road blocking", "Closed roads are avoided instantly"},
                {"siren", "Emergency mode", "Nearest safe point in one tap"}};
        double fy = py + 66;
        for (int i = 0; i < feats.length; i++) {
            float a = Theme.step(t, 0.7 + i * 0.12, 0.5);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, a));
            double yy = fy + i * 64, xx = x + (1 - a) * 30;
            g.setColor(new Color(255, 255, 255, 18));
            g.fill(new RoundRectangle2D.Double(xx, yy, 340, 52, 52, 52));
            g.setColor(i == 2 ? Theme.RED : Theme.GOLD);
            g.fill(new Ellipse2D.Double(xx + 7, yy + 7, 38, 38));
            Icons.paint(g, feats[i][0], xx + 26, yy + 26, 19, i == 2 ? Color.WHITE : Theme.NAVY_DEEP);
            g.setFont(Theme.font(Font.BOLD, 14.5f));
            g.setColor(Color.WHITE);
            g.drawString(feats[i][1], (float) (xx + 58), (float) (yy + 23));
            g.setFont(Theme.font(Font.PLAIN, 12.5f));
            g.setColor(new Color(180, 190, 232));
            g.drawString(feats[i][2], (float) (xx + 58), (float) (yy + 41));
        }
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Theme.step(t, 1.2, 0.6)));
        g.setFont(Theme.font(Font.PLAIN, 12f));
        g.setColor(new Color(150, 160, 210));
        g.drawString("Data Structures Lab  \u00b7  25 Software Alpha  \u00b7  Instructor: Sir Mohid Hassan", (float) x, (float) (h - 36));
        g.setComposite(AlphaComposite.SrcOver);
    }

    /* ================================================================== card */
    private class Card extends JPanel {
        Card() { super(null); setOpaque(false); }

        @Override
        public void doLayout() {
            int w = getWidth();
            user.setBounds(32, 176, w - 64, 60);
            pass.setBounds(32, 248, w - 64, 60);
            signIn.setBounds(32, 352, w - 64, 58);
            guest.setBounds(32, 444, w - 64, 30);
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.hq(g);
            int w = getWidth(), h = getHeight();
            double t = (System.nanoTime() - t0) / 1e9;
            double dsc = Math.max(1, g.getTransform().getScaleX());
            int pad = 30;
            if (cardBg == null || cardBg.getWidth() != (int) Math.ceil((w + 2 * pad) * dsc)) {
                cardBg = new java.awt.image.BufferedImage((int) Math.ceil((w + 2 * pad) * dsc), (int) Math.ceil((h + 2 * pad) * dsc), java.awt.image.BufferedImage.TYPE_INT_ARGB);
                Graphics2D c = cardBg.createGraphics();
                Theme.hq(c);
                c.scale(dsc, dsc);
                c.translate(pad, pad);
                Theme.shadow(c, 0, 0, w, h, 34, 26, 120);
                RoundRectangle2D rr = new RoundRectangle2D.Double(0, 0, w, h, 34, 34);
                c.setPaint(new GradientPaint(0, 0, new Color(26, 34, 82, 236), 0, h, new Color(12, 16, 44, 242)));
                c.fill(rr);
                c.setPaint(new GradientPaint(0, 0, Theme.alpha(Theme.GOLD, 150), w, h, new Color(120, 140, 255, 50)));
                c.setStroke(new BasicStroke(1.4f));
                c.draw(new RoundRectangle2D.Double(0.7, 0.7, w - 1.4, h - 1.4, 34, 34));
                c.dispose();
            }
            g.drawImage(cardBg, new java.awt.geom.AffineTransform(1 / dsc, 0, 0, 1 / dsc, -pad, -pad), null);

            // lock orb with orbiting arc
            double cx = w / 2.0, cy = 62;
            g.setColor(Theme.alpha(Theme.GOLD, 40));
            g.fill(new Ellipse2D.Double(cx - 34, cy - 34, 68, 68));
            g.setColor(Theme.GOLD);
            g.fill(new Ellipse2D.Double(cx - 25, cy - 25, 50, 50));
            Icons.paint(g, "lock", cx, cy, 24, Theme.NAVY_DEEP);
            g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Arc2D.Double(cx - 40, cy - 40, 80, 80, -t * 120, 100, Arc2D.OPEN));
            g.draw(new Arc2D.Double(cx - 40, cy - 40, 80, 80, -t * 120 + 180, 40, Arc2D.OPEN));

            g.setFont(Theme.display(25f));
            g.setColor(Color.WHITE);
            Theme.centerText(g, "Welcome back", cx, 122);
            g.setFont(Theme.font(Font.PLAIN, 13f));
            g.setColor(new Color(170, 182, 230));
            Theme.centerText(g, "Sign in to explore your campus", cx, 148);

            if (!error.isEmpty()) {
                g.setFont(Theme.font(Font.BOLD, 12f));
                g.setColor(new Color(0xFF8A8A));
                Theme.centerText(g, Theme.fit(g, error, w - 50), cx, 332);
            }
            // divider
            g.setColor(new Color(255, 255, 255, 30));
            g.fill(new Rectangle2D.Double(32, 430, w / 2.0 - 52, 1));
            g.fill(new Rectangle2D.Double(w / 2.0 + 20, 430, w / 2.0 - 52, 1));
            g.setFont(Theme.font(Font.PLAIN, 11.5f));
            g.setColor(new Color(150, 160, 210));
            Theme.centerText(g, "or", cx, 430);

            // demo credentials ticket
            double ty = h - 52;
            g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{4f, 4f}, 0f));
            g.setColor(new Color(255, 255, 255, 50));
            g.draw(new RoundRectangle2D.Double(32, ty - 6, w - 64, 36, 14, 14));
            g.setFont(Theme.font(Font.PLAIN, 12f));
            g.setColor(new Color(190, 198, 236));
            Theme.centerText(g, "Demo login:  student  /  hitms123", cx, ty + 12);
            g.dispose();
        }
    }

    /** "Continue as Guest" text link with a growing underline. */
    private static class GuestLink extends JComponent {
        private final Anim hov = new Anim(0, 10);

        GuestLink(Runnable r) {
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hov.to(1); }
                @Override public void mouseExited(MouseEvent e) { hov.to(0); }
                @Override public void mouseReleased(MouseEvent e) { r.run(); }
            });
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.hq(g);
            float h = hov.get();
            g.setFont(Theme.font(Font.BOLD, 13.5f));
            String s = "Continue as Guest";
            int tw = g.getFontMetrics().stringWidth(s);
            double x = getWidth() / 2.0 - (tw + 22) / 2.0;
            g.setColor(Theme.lerp(new Color(220, 226, 255), Theme.GOLD, h));
            g.drawString(s, (float) x, 18);
            Icons.paint(g, "arrow", x + tw + 12 + h * 5, 13, 15, g.getColor());
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(x, 25, x + (tw + 20) * h, 25));
            g.dispose();
        }
    }
}
