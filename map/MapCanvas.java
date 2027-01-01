package campusnav.map;
import campusnav.Icons;
import campusnav.Theme;
import campusnav.ds.*;
import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Random;

import static campusnav.Theme.lerp;

public class MapCanvas extends JComponent {

    public interface Listener {
        void placeClicked(Location l);
        void roadClicked(Road r);
        void emptyClicked();
        void arrived();
    }

    public static final double MAX_SCALE = 2.6;

    public final CampusGraph graph;
    public final MapRenderer renderer;
    private final MapRenderer.State st = new MapRenderer.State();
    private Listener listener;

    
    private double s = 0.4, cx = 1200, cy = 785, ts = 0.4, tcx = 1200, tcy = 785;
    private boolean follow, camInit;

    private float night = 0f, nightTarget = 0f;

    private ArrayList<Location> routeLocs;
    private ArrayList<Point2D> routePts;
    private double[] cum;
    private double routeLen, walked, walkPhase, lastStepAt;
    private int phase;            
    private double phaseTime;
    private boolean emergency, previewMode, facingLeft;
    private Location start, dest;
    private final ArrayList<double[]> steps = new ArrayList<>();
    private final ArrayList<double[]> confetti = new ArrayList<>();


    private boolean blockMode;
    private Location hover, selected;
    private Road hoverRoad;
    private Point press, lastDrag;
    private boolean dragging;

  
    private CampusGraph.BfsResult bfs;
    private double bfsTime = -1;

    private double time;
    private long lastNs;

    public MapCanvas(CampusGraph graph) {
        this.graph = graph;
        this.renderer = new MapRenderer(graph);
        renderer.ensureCache();
        setOpaque(true);
        MouseAdapter m = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                press = e.getPoint();
                lastDrag = press;
                dragging = false;
            }
            @Override public void mouseDragged(MouseEvent e) {
                if (press == null) return;
                if (!dragging && press.distance(e.getPoint()) > 5) dragging = true;
                if (dragging) {
                    cx -= (e.getX() - lastDrag.x) / s;
                    cy -= (e.getY() - lastDrag.y) / s;
                    tcx = cx;
                    tcy = cy;
                    follow = false;
                    clampCamera();
                    lastDrag = e.getPoint();
                    setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
                }
            }
            @Override public void mouseReleased(MouseEvent e) {
                if (press != null && !dragging) click(e.getPoint());
                dragging = false;
                press = null;
                updateHover(e.getPoint());
            }
            @Override public void mouseMoved(MouseEvent e) { updateHover(e.getPoint()); }
            @Override public void mouseExited(MouseEvent e) { hover = null; hoverRoad = null; }
            @Override public void mouseWheelMoved(MouseWheelEvent e) {
                zoomAt(e.getX(), e.getY(), Math.pow(1.2, -e.getPreciseWheelRotation()));
            }
        };
        addMouseListener(m);
        addMouseMotionListener(m);
        addMouseWheelListener(m);
    }

    public void setListener(Listener l) { listener = l; }

    /* =================================================================== camera */
    public double fitScale() {
        double W = Math.max(400, getWidth()), H = Math.max(300, getHeight());
        return Math.min((W - 60) / 2340.0, (H - 150) / 1440.0);
    }

    private double minScale() { return fitScale() * 0.75; }

    public void fitCampus() {
        ts = fitScale();
        tcx = 1200;
        tcy = 785 - 28 / ts;
        follow = false;
    }

    public void zoomBy(double f) {
        zoomAt(getWidth() / 2.0, getHeight() / 2.0, f);
    }

    public void zoomAt(double mx, double my, double f) {
        double W = getWidth(), H = getHeight();
        double ns = Theme.clamp(ts * f, minScale(), MAX_SCALE);
        if (phase == 2 && follow) { ts = ns; return; }
        double wx = tcx + (mx - W / 2) / ts, wy = tcy + (my - H / 2) / ts;
        tcx = wx - (mx - W / 2) / ns;
        tcy = wy - (my - H / 2) / ns;
        ts = ns;
        clampCamera();
    }

    public void flyTo(double wx, double wy, double scale) {
        follow = false;
        ts = Theme.clamp(scale, minScale(), MAX_SCALE);
        tcx = wx;
        tcy = wy;
        clampCamera();
    }

    public void centerOn(double wx, double wy) {
        follow = false;
        tcx = wx;
        tcy = wy;
        clampCamera();
    }

    public void setFollow(boolean f) { follow = f && phase == 2; if (follow) ts = Math.max(ts, 1.4); }
    public boolean isFollowing() { return follow; }
    public double getScale() { return s; }

    private void clampCamera() {
        tcx = Theme.clamp(tcx, 0, CampusData.WORLD_W);
        tcy = Theme.clamp(tcy, 0, CampusData.WORLD_H);
        cx = Theme.clamp(cx, -200, CampusData.WORLD_W + 200);
        cy = Theme.clamp(cy, -200, CampusData.WORLD_H + 200);
    }

    public Rectangle2D viewRect() {
        double w = getWidth() / s, h = getHeight() / s;
        return new Rectangle2D.Double(cx - w / 2, cy - h / 2, w, h);
    }

    public Point2D toScreen(double wx, double wy) {
        return new Point2D.Double((wx - cx) * s + getWidth() / 2.0, (wy - cy) * s + getHeight() / 2.0);
    }

    public Point2D toWorld(double sx, double sy) {
        return new Point2D.Double((sx - getWidth() / 2.0) / s + cx, (sy - getHeight() / 2.0) / s + cy);
    }


    public void setNight(boolean on) { nightTarget = on ? 1f : 0f; }
    public boolean isNightTarget() { return nightTarget > 0.5f; }

    public void setBlockMode(boolean on) {
        blockMode = on;
        hoverRoad = null;
        setCursor(Cursor.getDefaultCursor());
    }
    public boolean isBlockMode() { return blockMode; }

    public void setStart(Location l) { start = l; }
    public void setDest(Location l) { dest = l; }
    public void setSelected(Location l) { selected = l; }

    public void runBfs(CampusGraph.BfsResult r) { bfs = r; bfsTime = 0; }
    public void clearBfs() { bfs = null; bfsTime = -1; }
    public double bfsTime() { return bfsTime; }


    public void showPreview(CampusGraph.PathResult r) {
        if (phase != 0) return;
        if (r != null && r.found()) { setRoute(r.path); previewMode = true; }
        else clearRoute();
    }

    private void setRoute(ArrayList<Location> path) {
        routeLocs = path;
        routePts = new ArrayList<>();
        cum = new double[path.size()];
        for (int i = 0; i < path.size(); i++) {
            Location l = path.get(i);
            routePts.add(new Point2D.Double(l.x, l.y));
            if (i > 0) cum[i] = cum[i - 1] + routePts.get(i - 1).distance(routePts.get(i));
        }
        routeLen = cum[cum.length - 1];
    }

    private void clearRoute() {
        routeLocs = null;
        routePts = null;
        cum = null;
        routeLen = 0;
        walked = 0;
        previewMode = false;
    }

    public void startNavigation(CampusGraph.PathResult r, boolean em) {
        setRoute(r.path);
        previewMode = false;
        emergency = em;
        walked = 0;
        phase = 1;
        phaseTime = 0;
        steps.clear();
        lastStepAt = 0;
        clearBfs();
        nightTarget = 1f;
        follow = false;
        
        double minX = 1e9, minY = 1e9, maxX = -1e9, maxY = -1e9;
        for (Point2D p : routePts) {
            minX = Math.min(minX, p.getX()); maxX = Math.max(maxX, p.getX());
            minY = Math.min(minY, p.getY()); maxY = Math.max(maxY, p.getY());
        }
        double W = getWidth(), H = getHeight();
        double sc = Math.min((W - 380) / Math.max(200, maxX - minX), (H - 430) / Math.max(200, maxY - minY));
        ts = Theme.clamp(sc, minScale(), 1.3);
        tcx = (minX + maxX) / 2;
        tcy = (minY + maxY) / 2 + 40 / ts;
    }

  
    public Location stopNavigation() {
        Location at = currentVertex();
        phase = 0;
        emergency = false;
        follow = false;
        clearRoute();
        return at;
    }

    public boolean isNavigating() { return phase != 0; }
    public int getPhase() { return phase; }
    public boolean isEmergency() { return emergency; }
    public double remainingMeters() { return Math.max(0, routeLen - walked) * CampusGraph.METERS_PER_UNIT; }
    public double progress() { return routeLen <= 0 ? 0 : walked / routeLen; }
    public ArrayList<Location> getRoute() { return routeLocs; }

    private int segmentIndex() {
        if (cum == null) return 0;
        for (int i = 0; i + 1 < cum.length; i++) if (walked < cum[i + 1]) return i;
        return Math.max(0, cum.length - 2);
    }

    public Location currentVertex() {
        if (routeLocs == null) return start;
        if (walked >= routeLen) return routeLocs.get(routeLocs.size() - 1);
        return routeLocs.get(segmentIndex());
    }

    public Location nextPlace() {
        if (routeLocs == null) return null;
        for (int i = segmentIndex() + 1; i < routeLocs.size(); i++)
            if (!routeLocs.get(i).isJunction()) return routeLocs.get(i);
        return routeLocs.get(routeLocs.size() - 1);
    }

    public String currentRoad() {
        if (routeLocs == null || routeLocs.size() < 2) return "";
        int i = segmentIndex();
        Road r = graph.roadBetween(routeLocs.get(i).id, routeLocs.get(i + 1).id);
        return r == null ? "" : r.name;
    }

    private Point2D walkerPoint() {
        if (routePts != null && phase != 0) {
            int i = segmentIndex();
            Point2D a = routePts.get(i), b = routePts.get(i + 1);
            double len = cum[i + 1] - cum[i];
            double t = len <= 0 ? 0 : Theme.clamp((walked - cum[i]) / len, 0, 1);
            if (Math.abs(b.getX() - a.getX()) > 1) facingLeft = b.getX() < a.getX();
            return new Point2D.Double(a.getX() + (b.getX() - a.getX()) * t, a.getY() + (b.getY() - a.getY()) * t);
        }
        if (start != null) return new Point2D.Double(start.x, start.y);
        return null;
    }

  
    public void tick() {
        long now = System.nanoTime();
        double dt = lastNs == 0 ? 0.016 : Math.min(0.05, (now - lastNs) / 1e9);
        lastNs = now;
        time += dt;

        if (!camInit && getWidth() > 0) {
            fitCampus();
            s = ts * 0.7;
            cx = tcx;
            cy = tcy + 120;
            camInit = true;
        }

        night += (nightTarget - night) * Math.min(1, dt * 2.0);
        if (Math.abs(nightTarget - night) < 0.002f) night = nightTarget;
        Theme.night = night;

        if (phase == 1) {
            phaseTime += dt;
            if (phaseTime > 1.15) {
                phase = 2;
                follow = true;
                ts = Math.max(ts, emergency ? 1.25 : 1.45);
            }
        } else if (phase == 2) {
            double speed = Theme.clamp(routeLen / 9.0, 110, 250) * (emergency ? 1.4 : 1.0);
            walked += speed * dt;
            walkPhase += dt * (emergency ? 16 : 10.5);
            if (walked - lastStepAt > 24) {
                lastStepAt = walked;
                Point2D p = walkerPoint();
                if (p != null) steps.add(new double[]{p.getX(), p.getY(), 0, steps.size() % 2 == 0 ? 1 : -1});
            }
            if (walked >= routeLen) {
                walked = routeLen;
                phase = 3;
                phaseTime = 0;
                spawnConfetti();
                if (listener != null) listener.arrived();
            }
        } else if (phase == 3) {
            phaseTime += dt;
        }

        if (phase == 2 && follow) {
            Point2D p = walkerPoint();
            if (p != null) { tcx = p.getX(); tcy = p.getY(); }
        }
        double k = Math.min(1, dt * 5.5);
        s += (ts - s) * k;
        cx += (tcx - cx) * k;
        cy += (tcy - cy) * k;
        if (Math.abs(ts - s) < ts * 0.0008) s = ts; 

        for (int i = steps.size() - 1; i >= 0; i--) {
            steps.get(i)[2] += dt;
            if (steps.get(i)[2] > 2.6) steps.remove(i);
        }
        for (int i = confetti.size() - 1; i >= 0; i--) {
            double[] c = confetti.get(i);
            c[0] += c[2] * dt; c[1] += c[3] * dt;
            c[3] += 520 * dt; c[2] *= 0.985;
            c[4] += c[5] * dt;
            c[7] -= dt / 2.4;
            if (c[7] <= 0) confetti.remove(i);
        }
        if (bfsTime >= 0) bfsTime += dt;
    }

    private void spawnConfetti() {
        Random r = new Random();
        for (int i = 0; i < 120; i++) {
            double a = -Math.PI / 2 + (r.nextDouble() - 0.5) * 2.4;
            double v = 220 + r.nextDouble() * 420;
            confetti.add(new double[]{0, -30, Math.cos(a) * v, Math.sin(a) * v, r.nextDouble() * 6, (r.nextDouble() - 0.5) * 14,
                    r.nextInt(5), 1, 5 + r.nextDouble() * 6, 3 + r.nextDouble() * 3});
        }
    }

    private void click(Point p) {
        Point2D w = toWorld(p.x, p.y);
        if (blockMode) {
            Road r = roadAt(w.getX(), w.getY());
            if (r != null) { if (listener != null) listener.roadClicked(r); return; }
        }
        Location l = placeAt(w.getX(), w.getY());
        if (listener == null) return;
        if (l != null) listener.placeClicked(l);
        else listener.emptyClicked();
    }

    private void updateHover(Point p) {
        Point2D w = toWorld(p.x, p.y);
        hoverRoad = blockMode ? roadAt(w.getX(), w.getY()) : null;
        hover = hoverRoad == null ? placeAt(w.getX(), w.getY()) : null;
        if (!dragging)
            setCursor(Cursor.getPredefinedCursor(hover != null || hoverRoad != null ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    public Location placeAt(double x, double y) {
        Location found = null;
        for (Location l : graph.getVertices()) {
            if (l.area == null) continue;
            Rectangle2D a = l.area;
            if (x >= a.getX() - 6 && x <= a.getMaxX() + 6 && y >= a.getY() - 22 && y <= a.getMaxY() + 6) found = l;
        }
        return found;
    }

    public Road roadAt(double x, double y) {
        Road best = null;
        double bd = 1e9;
        for (Road r : graph.getRoads()) {
            Location a = graph.get(r.a), b = graph.get(r.b);
            double d = Line2D.ptSegDist(a.x, a.y, b.x, b.y, x, y);
            double tol = (r.footpath ? 14 : 26) + 6 / s;
            if (d < tol && d < bd) { bd = d; best = r; }
        }
        return best;
    }

   
    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        int W = getWidth(), H = getHeight();
        g.setColor(lerp(MapRenderer.OUT_D, MapRenderer.OUT_N, night));
        g.fillRect(0, 0, W, H);

        st.night = night;
        st.time = time;
        st.scale = s;
        st.view = viewRect();
        st.hover = hover;
        st.selected = selected;
        st.hoverRoad = hoverRoad;
        st.blockMode = blockMode;
        st.route = routePts;
        st.preview = previewMode;
        st.walked = walked;
        st.emergency = emergency;
        st.bfs = bfs;
        st.bfsTime = bfsTime;

        java.awt.geom.AffineTransform base = g.getTransform();
        double dsc = Math.max(1, base.getScaleX());
        double ox = cx - W / 2.0 / s, oy = cy - H / 2.0 / s;
        boolean ok = vp != null && vpScale == s && vpNight == night && vpDsc == dsc && vpW == W && vpH == H;
        double dx = 0, dy = 0;
        if (ok) {
            dx = (ox - vpOX) * s;
            dy = (oy - vpOY) * s;
            if (Math.abs(dx) > vpM - 2 || Math.abs(dy) > vpM - 2) ok = false;
        }
        if (!ok) {
          
            int margin = (vp != null && vpScale != s) ? 0 : MARGIN;
            rebuildView(W, H, dsc, ox, oy, margin);
            dx = dy = 0;
        }
        g.setTransform(new java.awt.geom.AffineTransform(1, 0, 0, 1, base.getTranslateX(), base.getTranslateY()));
        g.drawImage(vp, (int) -Math.round((vpM + dx) * dsc), (int) -Math.round((vpM + dy) * dsc), null);
        g.setTransform(base);

        st.view = viewRect();
        g.translate(W / 2.0, H / 2.0);
        g.scale(s, s);
        g.translate(-cx, -cy);
        renderer.paintDynamic(g, st);
        g.setTransform(base);

        paintFootprints(g);
        paintLabels(g);
        paintMarkers(g);
        paintWalker(g);
        paintConfetti(g);
        paintVignette(g, W, H);
        g.dispose();
    }

    private BufferedImage vp, vignette, redVignette;
    private double vpScale = -1, vpOX, vpOY, vpDsc;
    private float vpNight = -1;
    private int vpW, vpH, vpM;
    private static final int MARGIN = 200;

    
    private void rebuildView(int W, int H, double dsc, double ox, double oy, int margin) {
        int vw = (int) Math.ceil((W + 2 * margin) * dsc), vh = (int) Math.ceil((H + 2 * margin) * dsc);
        if (vp == null || vp.getWidth() != vw || vp.getHeight() != vh) vp = new BufferedImage(vw, vh, BufferedImage.TYPE_INT_RGB);
        Graphics2D v = vp.createGraphics();
        Theme.hq(v);
        v.setColor(lerp(MapRenderer.OUT_D, MapRenderer.OUT_N, night));
        v.fillRect(0, 0, vw, vh);
        v.scale(dsc, dsc);
        v.translate(margin, margin);
        v.scale(s, s);
        v.translate(-ox, -oy);
        st.view = new Rectangle2D.Double(ox - margin / s, oy - margin / s, (W + 2 * margin) / s, (H + 2 * margin) / s);
        renderer.drawStatic(v, st, s * dsc);
        v.dispose();
        vpScale = s;
        vpNight = night;
        vpDsc = dsc;
        vpOX = ox;
        vpOY = oy;
        vpW = W;
        vpH = H;
        vpM = margin;
    }

    private BufferedImage makeVignette(int W, int H, Color c, float inner) {
        BufferedImage img = new BufferedImage(Math.max(1, W), Math.max(1, H), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        float rad = (float) (Math.max(W, H) * 0.78);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(W / 2.0, H / 2.0), rad, new float[]{inner, 1f},
                new Color[]{Theme.alpha(c, 0), c}));
        g.fillRect(0, 0, W, H);
        g.dispose();
        return img;
    }

    private void paintFootprints(Graphics2D g) {
        for (double[] f : steps) {
            Point2D p = toScreen(f[0], f[1]);
            float a = (float) (1 - f[2] / 2.6);
            g.setColor(emergency ? Theme.alpha(Theme.RED, 0.7f * a) : lerp(Theme.alpha(Theme.NAVY, 0.55f * a), Theme.alpha(Theme.GOLD_SOFT, 0.8f * a), night));
            double r = Math.max(2.2, 3.2 * Math.min(1.6, s));
            g.fill(new Ellipse2D.Double(p.getX() - r + f[3] * 4, p.getY() - r * 0.7 + f[3] * 3, r * 2, r * 1.4));
        }
    }

    private Point2D labelAnchor(Location l) {
        Rectangle2D a = l.area;
        switch (l.category) {
            case GATE: return new Point2D.Double(l.x, a.getMaxY() + 30);
            case PARK: return new Point2D.Double(l.x + 165, l.y);
            case PARKING:
            case SPORTS: return new Point2D.Double(a.getCenterX(), a.getY() + 22);
            default:
                if (l.name.startsWith("Bus")) return new Point2D.Double(a.getCenterX(), a.getY() - 22);
                if (l.name.startsWith("Assembly")) return new Point2D.Double(a.getCenterX(), a.getY() + 24);
                return new Point2D.Double(a.getCenterX(), a.getCenterY() - 16);
        }
    }

    private void paintLabels(Graphics2D g) {
        float fs = (float) Theme.clamp(9 + s * 5.5, 10.5, 13.5);
        g.setFont(Theme.font(Font.BOLD, fs));
        FontMetrics fm = g.getFontMetrics();
        Rectangle2D view = viewRect();
     
        ArrayList<Location> order = new ArrayList<>();
        for (Location l : graph.getVertices()) if (l.area != null && view.intersects(l.area)) order.add(l);
        order.sort((p1, p2) -> {
            int h1 = (p1 == hover || p1 == selected || p1 == dest) ? 1 : 0, h2 = (p2 == hover || p2 == selected || p2 == dest) ? 1 : 0;
            if (h1 != h2) return h2 - h1;
            return Double.compare(p2.area.getWidth() * p2.area.getHeight(), p1.area.getWidth() * p1.area.getHeight());
        });
        ArrayList<Rectangle2D> placed = new ArrayList<>();
        for (Location l : order) {
            Point2D anchor = labelAnchor(l);
            Point2D p = toScreen(anchor.getX(), anchor.getY());
            boolean hot = l == hover || l == selected || l == dest;
            double ph = fs + 10, pw = fm.stringWidth(l.name) + 24;
            Rectangle2D box = new Rectangle2D.Double(p.getX() - pw / 2 - 3, p.getY() - ph / 2 - 2, pw + 6, ph + 4);
            boolean clash = false;
            for (Rectangle2D r : placed) if (r.intersects(box)) { clash = true; break; }
            if ((s < 0.33 || clash) && !hot) {
                g.setColor(Color.WHITE);
                g.fill(new Ellipse2D.Double(p.getX() - 6, p.getY() - 6, 12, 12));
                g.setColor(l.category.color);
                g.fill(new Ellipse2D.Double(p.getX() - 4, p.getY() - 4, 8, 8));
                continue;
            }
            placed.add(box);
            double x = p.getX() - pw / 2, y = p.getY() - ph / 2;
            g.setColor(new Color(0, 0, 0, hot ? 60 : 30));
            g.fill(new RoundRectangle2D.Double(x + 1, y + 2.5, pw, ph, ph, ph));
            g.setColor(hot ? Theme.GOLD : lerp(new Color(255, 255, 255, 238), new Color(16, 22, 56, 225), night));
            g.fill(new RoundRectangle2D.Double(x, y, pw, ph, ph, ph));
            if (!hot && night > 0.2) {
                g.setColor(new Color(120, 140, 230, (int) (60 * night)));
                g.draw(new RoundRectangle2D.Double(x + 0.5, y + 0.5, pw - 1, ph - 1, ph, ph));
            }
            g.setColor(hot ? Theme.NAVY_DEEP : l.category.color);
            g.fill(new Ellipse2D.Double(x + 8, p.getY() - 3.5, 7, 7));
            g.setColor(hot ? Theme.NAVY_DEEP : lerp(new Color(0x18224F), new Color(0xE8ECFF), night));
            g.drawString(l.name, (float) (x + 18), (float) (p.getY() + fm.getAscent() / 2.0 - 1.5));
        }
    }

    private void paintMarkers(Graphics2D g) {
       
        if (phase != 0 && routePts != null) {
            Point2D o = toScreen(routePts.get(0).getX(), routePts.get(0).getY());
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(o.getX() - 8, o.getY() - 8, 16, 16));
            g.setColor(emergency ? Theme.RED : Theme.NAVY);
            g.fill(new Ellipse2D.Double(o.getX() - 5, o.getY() - 5, 10, 10));
        }
       
        Location d = dest;
        if (d == null && routeLocs != null) d = routeLocs.get(routeLocs.size() - 1);
        if (d != null && (dest != null || phase != 0)) {
            Point2D p = toScreen(d.x, d.y);
            double bounce = phase == 3 ? 0 : Math.abs(Math.sin(time * 3)) * 7;
            double pulse = (time * 0.9) % 1.0;
            Color c = emergency ? Theme.RED : Theme.GOLD;
            g.setStroke(new BasicStroke(2.5f));
            g.setColor(Theme.alpha(c, (float) (1 - pulse)));
            double pr = 8 + pulse * 30;
            g.draw(new Ellipse2D.Double(p.getX() - pr, p.getY() - pr * 0.5, pr * 2, pr));
            g.setColor(new Color(0, 0, 0, 60));
            g.fill(new Ellipse2D.Double(p.getX() - 9, p.getY() - 4, 18, 8));
            double py = p.getY() - 10 - bounce;
            Path2D pin = new Path2D.Double();
            pin.moveTo(p.getX(), py + 10);
            pin.curveTo(p.getX() - 6, py, p.getX() - 15, py - 8, p.getX() - 15, py - 18);
            pin.curveTo(p.getX() - 15, py - 27, p.getX() - 8, py - 34, p.getX(), py - 34);
            pin.curveTo(p.getX() + 8, py - 34, p.getX() + 15, py - 27, p.getX() + 15, py - 18);
            pin.curveTo(p.getX() + 15, py - 8, p.getX() + 6, py, p.getX(), py + 10);
            g.setColor(c);
            g.fill(pin);
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2f));
            g.draw(pin);
            Icons.paint(g, "flag", p.getX() + 1, py - 18, 15, emergency ? Color.WHITE : Theme.NAVY_DEEP);
        }
    }

    private void paintWalker(Graphics2D g) {
        Point2D w = walkerPoint();
        if (w == null) return;
        Point2D p = toScreen(w.getX(), w.getY());
        double k = Theme.clamp(s * 1.25, 0.75, 1.9);
        boolean moving = phase == 2;
        if (phase == 0) { 
            double pulse = (time * 0.8) % 1.0;
            g.setColor(Theme.alpha(lerp(Theme.NAVY, Theme.GOLD, night), (float) (0.5 * (1 - pulse))));
            double r = 10 + pulse * 34 * k;
            g.fill(new Ellipse2D.Double(p.getX() - r, p.getY() - r * 0.55, r * 2, r * 1.1));
        }
        Walker.paint(g, p.getX(), p.getY(), k, walkPhase, moving, facingLeft, night, emergency, time);
        if (phase == 0 && s >= 0.75) {
            g.setFont(Theme.font(Font.BOLD, 11f));
            String t = "YOU ARE HERE";
            double tw = Theme.spacedWidth(g, t, 1.2f) + 18;
            double y = p.getY() + 12 * k + 6;
            g.setColor(lerp(Theme.NAVY, Theme.GOLD, night));
            g.fill(new RoundRectangle2D.Double(p.getX() - tw / 2, y, tw, 20, 20, 20));
            Path2D tip = new Path2D.Double();
            tip.moveTo(p.getX() - 5, y + 1); tip.lineTo(p.getX() + 5, y + 1); tip.lineTo(p.getX(), y - 5); tip.closePath();
            g.fill(tip);
            g.setColor(night > 0.5 ? Theme.NAVY_DEEP : Color.WHITE);
            Theme.spaced(g, t, (float) (p.getX() - tw / 2 + 9), (float) (y + 14), 1.2f);
        }
    }

    private void paintConfetti(Graphics2D g) {
        if (confetti.isEmpty()) return;
        Location d = routeLocs != null ? routeLocs.get(routeLocs.size() - 1) : dest;
        if (d == null) return;
        Point2D base = toScreen(d.x, d.y);
        Color[] cols = {Theme.GOLD, new Color(0x5B7CFA), new Color(0xFF6B8B), new Color(0x22C55E), Color.WHITE};
        for (double[] c : confetti) {
            Graphics2D t = (Graphics2D) g.create();
            t.translate(base.getX() + c[0], base.getY() + c[1]);
            t.rotate(c[4]);
            t.setColor(Theme.alpha(cols[(int) c[6]], (float) Math.min(1, c[7] * 1.5)));
            t.fill(new Rectangle2D.Double(-c[8] / 2, -c[9] / 2, c[8], c[9] * Math.abs(Math.cos(c[4] * 1.7))));
            t.dispose();
        }
    }

    private void paintVignette(Graphics2D g, int W, int H) {
        if (vignette == null || vignette.getWidth() != W || vignette.getHeight() != H) {
            vignette = makeVignette(W, H, new Color(3, 6, 20, 150), 0.45f);
            redVignette = makeVignette(W, H, new Color(239, 68, 68, 120), 0.5f);
        }
        Composite c = g.getComposite();
        if (night > 0.02) {
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Theme.clamp(night, 0, 1)));
            g.drawImage(vignette, 0, 0, null);
        }
        if (emergency && phase != 0) {
            float p = (float) (0.5 + 0.5 * Math.sin(time * 5));
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.35f + 0.65f * p));
            g.drawImage(redVignette, 0, 0, null);
        }
        g.setComposite(c);
    }

  
    public MapRenderer.State miniState() {
        st.route = routePts;
        st.emergency = emergency;
        st.night = night;
        return st;
    }

    public Point2D walkerWorld() { return walkerPoint(); }
}
