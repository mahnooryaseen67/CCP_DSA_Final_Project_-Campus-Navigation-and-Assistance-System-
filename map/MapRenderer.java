package campusnav.map;
import campusnav.Theme;
import campusnav.ds.*;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static campusnav.Theme.lerp;


public class MapRenderer {

   
    public static class State {
        public float night;
        public double time;
        public double scale = 1;
        public Rectangle2D view = new Rectangle2D.Double(0, 0, 2400, 1540);
        public Location hover, selected;
        public Road hoverRoad;
        public boolean blockMode;
        public List<Point2D> route;      
        public boolean preview;         
        public double walked;            
        public boolean emergency;
        public CampusGraph.BfsResult bfs;
        public double bfsTime = -1;
    }

   
    static final Color OUT_D = new Color(0xC6D5BA), OUT_N = new Color(0x050918);
    static final Color LAWN_D = new Color(0xD5E8C4), LAWN_N = new Color(0x0B1730);
    static final Color WALL_D = new Color(0xA9B99D), WALL_N = new Color(0x1C2A55);
    static final Color PAVE_D = new Color(0xF1F2EC), PAVE_N = new Color(0x111A3A);
    static final Color WALK_D = new Color(0xEAEDE6), WALK_N = new Color(0x131C3E);
    static final Color EDGE_D = new Color(0xCDD4DE), EDGE_N = new Color(0x2B3A70);
    static final Color ROAD_D = new Color(0xFFFFFF), ROAD_N = new Color(0x1C2650);
    static final Color DASH_D = new Color(0xE9C55A), DASH_N = new Color(0x3C4C8A);
    static final Color SAND_D = new Color(0xEADCC0), SAND_N = new Color(0x1A2346);
    static final Color LAMP = new Color(0xFFD27A);

    public final CampusGraph graph;
    private final ArrayList<double[]> trees = new ArrayList<>();
    private final ArrayList<double[]> lamps = new ArrayList<>();
    private final ArrayList<double[]> tufts = new ArrayList<>();
    private final ArrayList<double[]> cars = new ArrayList<>();
    private final ArrayList<Location> buildings = new ArrayList<>();
    private final ArrayList<Path2D> linePaths = new ArrayList<>();
    private static final Color[] CAR = {new Color(0xE5484D), new Color(0x3B6FE0), new Color(0xF4F4F4), new Color(0x2B2F3A), new Color(0xF4BC1C), new Color(0x9AA3B5), new Color(0x12A37F)};

    public MapRenderer(CampusGraph graph) {
        this.graph = graph;
        for (RoadLine l : graph.getLines()) {
            Path2D p = new Path2D.Double();
            for (int i = 0; i < l.ids.length; i++) {
                Location v = graph.get(l.ids[i]);
                if (i == 0) p.moveTo(v.x, v.y); else p.lineTo(v.x, v.y);
            }
            linePaths.add(p);
        }
        for (Location l : graph.getVertices()) if (l.area != null) buildings.add(l);
        Collections.sort(buildings, (a, b) -> Double.compare(a.area.y, b.area.y));
        decorate();
    }

   
    private void decorate() {
        Random r = new Random(2025);
        Rectangle2D B = CampusData.BOUNDARY;
        int tries = 0;
        while (trees.size() < 170 && tries++ < 9000) {
            double x = B.getX() + 30 + r.nextDouble() * (B.getWidth() - 60);
            double y = B.getY() + 30 + r.nextDouble() * (B.getHeight() - 60);
            double rad = 13 + r.nextDouble() * 10;
            if (nearRoad(x, y, rad + 34) || insideArea(x, y, rad + 16)) continue;
            boolean close = false;
            for (double[] t : trees) if (Math.hypot(t[0] - x, t[1] - y) < t[2] + rad + 4) { close = true; break; }
            if (close) continue;
            trees.add(new double[]{x, y, rad, r.nextInt(3)});
        }
        tries = 0;
        while (tufts.size() < 260 && tries++ < 6000) {
            double x = B.getX() + 20 + r.nextDouble() * (B.getWidth() - 40);
            double y = B.getY() + 20 + r.nextDouble() * (B.getHeight() - 40);
            if (nearRoad(x, y, 30) || insideArea(x, y, 10)) continue;
            tufts.add(new double[]{x, y, 3 + r.nextDouble() * 4});
        }
       
        for (RoadLine l : graph.getLines()) {
            if (l.footpath) continue;
            int side = 1;
            for (int i = 0; i + 1 < l.ids.length; i++) {
                Location a = graph.get(l.ids[i]), b = graph.get(l.ids[i + 1]);
                double len = Math.hypot(b.x - a.x, b.y - a.y);
                double ux = (b.x - a.x) / len, uy = (b.y - a.y) / len;
                for (double d = 60; d < len - 30; d += 120) {
                    double off = 34 * side;
                    lamps.add(new double[]{a.x + ux * d - uy * off, a.y + uy * d + ux * off});
                    side = -side;
                }
            }
        }
       
        for (Location l : buildings) {
            if (l.category != Category.PARKING) continue;
            Rectangle2D a = l.area;
            for (int col = 0; col < 2; col++) {
                for (int row = 0; row < 8; row++) {
                    if (r.nextDouble() < 0.3) continue;
                    double x = a.getX() + 10 + col * (a.getWidth() - 76);
                    double y = a.getY() + 10 + row * 29;
                    cars.add(new double[]{x + 4, y + 4, 52, 19, r.nextInt(CAR.length)});
                }
            }
        }
    }

    private boolean nearRoad(double x, double y, double d) {
        for (Road rd : graph.getRoads()) {
            Location a = graph.get(rd.a), b = graph.get(rd.b);
            if (Line2D.ptSegDist(a.x, a.y, b.x, b.y, x, y) < d) return true;
        }
        if (Line2D.ptSegDist(-300, 760, 100, 760, x, y) < d) return true;
        return Line2D.ptSegDist(2150, 760, 2700, 760, x, y) < d;
    }

    private boolean insideArea(double x, double y, double pad) {
        for (Location l : buildings) {
            Rectangle2D a = l.area;
            if (x > a.getX() - pad && x < a.getMaxX() + pad && y > a.getY() - pad - 16 && y < a.getMaxY() + pad) return true;
        }
        return false;
    }

    private boolean visible(State s, double x, double y, double r) {
        return s.view.intersects(x - r, y - r, r * 2, r * 2);
    }


    private static final double[] RES = {0.55, 1.5};
    private static final BufferedImage[][] CACHE = new BufferedImage[2][2]; 
    private static boolean building;

    private static synchronized BufferedImage cache(int mode, int lvl) {
        return CACHE[mode][lvl] != null ? CACHE[mode][lvl] : CACHE[mode][1 - lvl];
    }

    private static synchronized void store(int mode, int lvl, BufferedImage img) { CACHE[mode][lvl] = img; }

   
    public void ensureCache() {
        synchronized (MapRenderer.class) {
            if (building) return;
            building = true;
        }
        Thread t = new Thread(() -> {
            int[][] order = {{1, 0}, {0, 0}, {1, 1}, {0, 1}};
            try {
                for (int[] o : order) store(o[0], o[1], renderCache(o[0], RES[o[1]]));
            } catch (Throwable ignored) { 
            }
        }, "campus-map-cache");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        t.start();
    }

    private BufferedImage renderCache(int mode, double res) {
        int w = (int) Math.ceil(CampusData.WORLD_W * res), h = (int) Math.ceil(CampusData.WORLD_H * res);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        Theme.hq(g);
        float n = mode;
        g.setColor(lerp(OUT_D, OUT_N, n));
        g.fillRect(0, 0, w, h);
        g.scale(res, res);
        State st = new State();
        st.night = n;
        st.scale = res;
        st.view = new Rectangle2D.Double(-20, -20, CampusData.WORLD_W + 40, CampusData.WORLD_H + 40);
        paintStatic(g, st, n);
        g.dispose();
        return img;
    }

   
    public void drawStatic(Graphics2D g, State s, double deviceScale) {
        float n = s.night;
        int lvl = deviceScale > 0.8 ? 1 : 0;
        boolean needDay = n < 0.999f, needNight = n > 0.001f;
        BufferedImage day = needDay ? cache(0, lvl) : null, nig = needNight ? cache(1, lvl) : null;
        if ((needDay && day == null) || (needNight && nig == null)) {
            paintStatic(g, s, n);
            return;
        }
        paintOutsideRoads(g, n);
        Object hint = g.getRenderingHint(RenderingHints.KEY_INTERPOLATION);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        if (needDay) {
            double r = day.getWidth() / CampusData.WORLD_W;
            g.drawImage(day, AffineTransform.getScaleInstance(1 / r, 1 / r), null);
        }
        if (needNight) {
            double r = nig.getWidth() / CampusData.WORLD_W;
            Composite c = g.getComposite();
            if (needDay) g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, n));
            g.drawImage(nig, AffineTransform.getScaleInstance(1 / r, 1 / r), null);
            g.setComposite(c);
        }
        if (hint != null) g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, hint);
    }

  
    public void paintWorld(Graphics2D g, State s) {
        paintStatic(g, s, s.night);
        paintDynamic(g, s);
    }

    private void paintOutsideRoads(Graphics2D g, float n) {
        g.setStroke(new BasicStroke(64, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
        g.setColor(lerp(new Color(0xB4BFC9), new Color(0x10183A), n));
        g.draw(new Line2D.Double(-600, 760, 100, 760));
        g.draw(new Line2D.Double(2150, 760, 3000, 760));
    }


    public void paintStatic(Graphics2D g, State s, float n) {
        Rectangle2D B = CampusData.BOUNDARY;
        RoundRectangle2D campus = new RoundRectangle2D.Double(B.getX(), B.getY(), B.getWidth(), B.getHeight(), 90, 90);
        paintOutsideRoads(g, n);

     
        g.setColor(lerp(LAWN_D, LAWN_N, n));
        g.fill(campus);
        Shape oldClip = g.getClip();
        g.clip(campus);
        g.setStroke(new BasicStroke(55));
        g.setColor(lerp(new Color(255, 255, 255, 34), new Color(120, 160, 255, 7), n));
        for (int i = -10; i < 32; i++) {
            double x0 = i * 120;
            g.draw(new Line2D.Double(x0, 0, x0 + 700, 1600));
        }
        if (s.scale > 0.45) {
            g.setColor(lerp(new Color(120, 170, 95, 60), new Color(40, 80, 90, 50), n));
            for (double[] t : tufts) if (visible(s, t[0], t[1], 8)) g.fill(new Ellipse2D.Double(t[0] - t[2], t[1] - t[2] * 0.6, t[2] * 2, t[2] * 1.2));
        }
        g.setClip(oldClip);

        
        g.setStroke(new BasicStroke(12));
        g.setColor(lerp(WALL_D, WALL_N, n));
        g.draw(campus);
        g.setStroke(new BasicStroke(2.5f));
        g.setColor(lerp(new Color(255, 255, 255, 120), new Color(110, 130, 220, 60), n));
        g.draw(new RoundRectangle2D.Double(B.getX() + 7, B.getY() + 7, B.getWidth() - 14, B.getHeight() - 14, 80, 80));

        
        Color pave = lerp(PAVE_D, PAVE_N, n);
        for (Location l : buildings) {
            if (special(l)) continue;
            Rectangle2D a = l.area;
            g.setColor(pave);
            g.fill(new RoundRectangle2D.Double(a.getX() - 14, a.getY() - 30, a.getWidth() + 28, a.getHeight() + 44, 26, 26));
            Point2D door = doorPoint(l);
            g.setStroke(new BasicStroke(18, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(door.getX(), door.getY(), l.x, l.y));
        }

        paintRoads(g, s, n);

        if (n > 0.02) {
            for (double[] lp : lamps) {
                if (!visible(s, lp[0], lp[1], 80)) continue;
                g.setPaint(new RadialGradientPaint(new Point2D.Double(lp[0], lp[1]), 78f,
                        new float[]{0f, 0.35f, 1f},
                        new Color[]{Theme.alpha(LAMP, 0.42f * n), Theme.alpha(LAMP, 0.16f * n), Theme.alpha(LAMP, 0f)}));
                g.fill(new Ellipse2D.Double(lp[0] - 78, lp[1] - 78, 156, 156));
            }
        }

        for (Location l : buildings) if (special(l) && visible(s, l.area.getCenterX(), l.area.getCenterY(), 300)) paintSpecial(g, l, s, n);
        for (Location l : buildings) {
            if (special(l)) continue;
            if (!visible(s, l.area.getCenterX(), l.area.getCenterY(), 200)) continue;
            paintBuilding(g, l, n);
        }
        paintTrees(g, s, n);
        paintLampPosts(g, s, n);
    }

    public void paintDynamic(Graphics2D g, State s) {
        float n = s.night;
     
        if (s.blockMode && s.hoverRoad != null) {
            Road r = s.hoverRoad;
            Location a = graph.get(r.a), b = graph.get(r.b);
            float pulse = (float) (0.5 + 0.5 * Math.sin(s.time * 6));
            g.setStroke(new BasicStroke(r.footpath ? 30 : 58, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(r.blocked ? Theme.alpha(Theme.GREEN, 0.35f + 0.25f * pulse) : Theme.alpha(Theme.GOLD, 0.35f + 0.3f * pulse));
            g.draw(new Line2D.Double(a.x, a.y, b.x, b.y));
        }
        paintBlocked(g, s, n);
        if (s.bfs != null) paintBfsEdges(g, s);
        if (s.route != null && s.route.size() > 1) paintRoute(g, s, n);

        for (Location l : buildings) {
            if (!visible(s, l.area.getCenterX(), l.area.getCenterY(), 300)) continue;
            Rectangle2D a = l.area;
            if (l.category == Category.PARK) paintRipples(g, l, s, n);
            boolean sp = special(l);
            if (!sp && n > 0.3) { 
                float bl = (float) (0.5 + 0.5 * Math.sin(s.time * 2 + l.id));
                g.setColor(Theme.alpha(l.category.color, 0.55f * n * bl));
                g.fill(new Ellipse2D.Double(a.getMaxX() - 26, a.getY() - 6, 14, 14));
            }
            if (l == s.hover || l == s.selected) {
                float p = (float) (0.5 + 0.5 * Math.sin(s.time * 5));
                g.setStroke(new BasicStroke(5f));
                g.setColor(Theme.alpha(Theme.GOLD, 0.55f + 0.4f * p));
                if (sp) g.draw(new RoundRectangle2D.Double(a.getX() - 8, a.getY() - 8, a.getWidth() + 16, a.getHeight() + 16, 24, 24));
                else g.draw(new RoundRectangle2D.Double(a.getX() - 5, a.getY() - 21, a.getWidth() + 10, a.getHeight() + 26, 20, 20));
            }
        }
        if (s.bfs != null) paintBfsNodes(g, s);
    }

    private void paintRipples(Graphics2D g, Location l, State s, float n) {
        double cx = l.x, cy = l.y;
        g.setStroke(new BasicStroke(1.8f));
        for (int k = 0; k < 3; k++) {
            double ph = (s.time * 0.8 + k / 3.0) % 1.0;
            double rr = 5 + ph * 21;
            g.setColor(new Color(255, 255, 255, (int) (200 * (1 - ph))));
            g.draw(new Ellipse2D.Double(cx - rr, cy - rr, rr * 2, rr * 2));
        }
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Double(cx - 4, cy - 4, 8, 8));
    }

  
    private void paintRoads(Graphics2D g, State s, float n) {
        ArrayList<RoadLine> lines = graph.getLines();
        
        g.setColor(lerp(WALK_D, WALK_N, n));
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).footpath) continue;
            g.setStroke(new BasicStroke(70, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(linePaths.get(i));
        }
        
        g.setColor(lerp(EDGE_D, EDGE_N, n));
        for (int i = 0; i < lines.size(); i++) {
            g.setStroke(new BasicStroke(lines.get(i).footpath ? 26 : 50, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(linePaths.get(i));
        }
      
        for (int i = 0; i < lines.size(); i++) {
            boolean fp = lines.get(i).footpath;
            g.setColor(fp ? lerp(SAND_D, SAND_N, n) : lerp(ROAD_D, ROAD_N, n));
            g.setStroke(new BasicStroke(fp ? 21 : 44, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(linePaths.get(i));
        }
    
        for (int i = 0; i < lines.size(); i++) {
            boolean fp = lines.get(i).footpath;
            if (fp) {
                g.setColor(lerp(new Color(0xD6C6A4), new Color(0x2A3563), n));
                g.setStroke(new BasicStroke(9, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{1f, 16f}, 0f));
            } else {
                g.setColor(lerp(DASH_D, DASH_N, n));
                g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, new float[]{18f, 16f}, 0f));
            }
            g.draw(linePaths.get(i));
        }
   
        g.setColor(lerp(new Color(0xDDE2EA), new Color(0x33427A), n));
        for (Location v : graph.getVertices()) {
            if (!v.isJunction() || graph.neighbours(v.id).size() < 3) continue;
            if (!visible(s, v.x, v.y, 60)) continue;
            for (int k = -2; k <= 2; k++) {
                g.fill(new Rectangle2D.Double(v.x + k * 8 - 2.5, v.y - 46, 5, 12));
                g.fill(new Rectangle2D.Double(v.x + k * 8 - 2.5, v.y + 34, 5, 12));
            }
        }
    }

    private void paintBlocked(Graphics2D g, State s, float n) {
        for (Road r : graph.getRoads()) {
            if (!r.blocked) continue;
            Location a = graph.get(r.a), b = graph.get(r.b);
            double w = r.footpath ? 20 : 42;
            Line2D seg = new Line2D.Double(a.x, a.y, b.x, b.y);
            float pulse = (float) (0.5 + 0.5 * Math.sin(s.time * 4));
            g.setStroke(new BasicStroke((float) w + 14, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(Theme.alpha(Theme.RED, 0.15f + 0.2f * pulse * (0.4f + n)));
            g.draw(seg);
            g.setStroke(new BasicStroke((float) w, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            g.setColor(lerp(new Color(0xF9C9C9), new Color(0x5A1C2C), n));
            g.draw(seg);
            g.setStroke(new BasicStroke((float) w * 0.55f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND, 1f, new float[]{12f, 12f}, (float) (s.time * 10)));
            g.setColor(Theme.alpha(Theme.RED, 0.85f));
            g.draw(seg);
            
            double mx = (a.x + b.x) / 2, my = (a.y + b.y) / 2;
            double ang = Math.atan2(b.y - a.y, b.x - a.x) + Math.PI / 2;
            Graphics2D t = (Graphics2D) g.create();
            t.translate(mx, my);
            t.rotate(ang);
            t.setColor(new Color(0, 0, 0, 60));
            t.fill(new RoundRectangle2D.Double(-w * 0.75 + 3, -6 + 4, w * 1.5, 12, 6, 6));
            t.setColor(Color.WHITE);
            t.fill(new RoundRectangle2D.Double(-w * 0.75, -6, w * 1.5, 12, 6, 6));
            t.setColor(Theme.RED);
            for (double k = -w * 0.75 + 4; k < w * 0.75 - 4; k += 12)
                t.fill(new Rectangle2D.Double(k, -6, 6, 12));
            t.setColor(Theme.alpha(new Color(0xFF8A3D), 1f));
            t.fill(new Ellipse2D.Double(-w * 0.75 - 9, -4, 8, 8));
            t.fill(new Ellipse2D.Double(w * 0.75 + 1, -4, 8, 8));
            t.dispose();
        }
    }

  
    private void paintRoute(Graphics2D g, State s, float n) {
        List<Point2D> pts = s.route;
        Path2D full = poly(pts, 0, Double.MAX_VALUE);
        Color core = s.emergency ? Theme.RED : lerp(Theme.NAVY, Theme.GOLD, n);
        Color glow = s.emergency ? new Color(0xFF6B6B) : lerp(new Color(0x4C63E0), Theme.GOLD, n);

        if (s.preview) {
            g.setStroke(new BasicStroke(18, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(Theme.alpha(glow, 0.18f));
            g.draw(full);
            g.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{2f, 14f}, phase(-s.time * 40, 16)));
            g.setColor(core);
            g.draw(full);
            return;
        }
        float glowA = 0.10f + 0.22f * n + (s.emergency ? 0.1f : 0f);
        g.setStroke(new BasicStroke(48, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.alpha(glow, glowA * 0.45f));
        g.draw(full);
        g.setStroke(new BasicStroke(30, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.alpha(glow, glowA));
        g.draw(full);
        g.setStroke(new BasicStroke(19, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(lerp(Color.WHITE, new Color(255, 245, 210, 90), n));
        g.draw(full);
        g.setStroke(new BasicStroke(12, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(core);
        g.draw(full);
      
        if (s.walked > 0) {
            Path2D done = poly(pts, 0, s.walked);
            g.setStroke(new BasicStroke(13, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(lerp(new Color(0xB8C0D4), new Color(0x3A3F66), n));
            g.draw(done);
        }
      
        Path2D ahead = poly(pts, s.walked, Double.MAX_VALUE);
        g.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{10f, 20f}, phase(-s.time * 70, 30)));
        g.setColor(lerp(new Color(255, 255, 255, 230), new Color(0xFFF6CF), n));
        g.draw(ahead);
    }

  
    public static float phase(double v, double period) {
        double p = v % period;
        return (float) (p < 0 ? p + period : p);
    }


    public static Path2D poly(List<Point2D> pts, double d0, double d1) {
        Path2D p = new Path2D.Double();
        double acc = 0;
        boolean started = false;
        for (int i = 0; i + 1 < pts.size(); i++) {
            Point2D a = pts.get(i), b = pts.get(i + 1);
            double len = a.distance(b);
            double s0 = acc, s1 = acc + len;
            if (s1 >= d0 && s0 <= d1 && len > 0) {
                double ta = Math.max(0, (d0 - s0) / len), tb = Math.min(1, (d1 - s0) / len);
                double ax = a.getX() + (b.getX() - a.getX()) * ta, ay = a.getY() + (b.getY() - a.getY()) * ta;
                double bx = a.getX() + (b.getX() - a.getX()) * tb, by = a.getY() + (b.getY() - a.getY()) * tb;
                if (!started) { p.moveTo(ax, ay); started = true; }
                else p.lineTo(ax, ay);
                p.lineTo(bx, by);
            }
            acc = s1;
        }
        if (!started && !pts.isEmpty()) p.moveTo(pts.get(pts.size() - 1).getX(), pts.get(pts.size() - 1).getY());
        return p;
    }


    public static final double BFS_STEP = 0.13;

    private void paintBfsEdges(Graphics2D g, State s) {
        CampusGraph.BfsResult b = s.bfs;
        for (int k = 0; k < b.order.size(); k++) {
            double age = s.bfsTime - k * BFS_STEP;
            if (age < 0) break;
            int v = b.order.get(k), p = b.parent[v];
            if (p < 0) continue;
            Location a = graph.get(p), c = graph.get(v);
            double f = Math.min(1, age / 0.25);
            Line2D ln = new Line2D.Double(a.x, a.y, a.x + (c.x - a.x) * f, a.y + (c.y - a.y) * f);
            g.setStroke(new BasicStroke(22, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(Theme.alpha(Theme.CYAN, 0.18f));
            g.draw(ln);
            g.setStroke(new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(Theme.alpha(Theme.CYAN, 0.9f));
            g.draw(ln);
        }
    }

    private void paintBfsNodes(Graphics2D g, State s) {
        CampusGraph.BfsResult b = s.bfs;
        int maxL = 1;
        for (int v : b.order) maxL = Math.max(maxL, b.level[v]);
        g.setFont(Theme.font(Font.BOLD, 13f));
        for (int k = 0; k < b.order.size(); k++) {
            double age = s.bfsTime - k * BFS_STEP;
            if (age < 0) break;
            int v = b.order.get(k);
            Location l = graph.get(v);
            if (age < 0.9) {
                double rr = 12 + age * 90;
                g.setStroke(new BasicStroke(4f));
                g.setColor(Theme.alpha(Theme.CYAN, (float) (1 - age / 0.9)));
                g.draw(new Ellipse2D.Double(l.x - rr, l.y - rr, rr * 2, rr * 2));
            }
            double pop = Theme.easeOutBack((float) Math.min(1, age / 0.35));
            double r = 15 * pop;
            Color c = lerp(Theme.GOLD, Theme.CYAN, b.level[v] / (float) maxL);
            g.setColor(new Color(0, 0, 0, 70));
            g.fill(new Ellipse2D.Double(l.x - r + 2, l.y - r + 4, r * 2, r * 2));
            g.setColor(c);
            g.fill(new Ellipse2D.Double(l.x - r, l.y - r, r * 2, r * 2));
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(3f));
            g.draw(new Ellipse2D.Double(l.x - r, l.y - r, r * 2, r * 2));
            if (pop > 0.6) {
                g.setColor(Theme.NAVY_DEEP);
                Theme.centerText(g, String.valueOf(b.level[v]), l.x, l.y);
            }
        }
    }


    public static boolean special(Location l) {
        return l.category == Category.GATE || l.category == Category.PARKING || l.category == Category.SPORTS
                || l.category == Category.PARK || l.name.startsWith("Assembly") || l.name.startsWith("Bus");
    }


    public static Point2D doorPoint(Location l) {
        Rectangle2D a = l.area;
        if (l.y >= a.getMaxY()) return new Point2D.Double(l.x, a.getMaxY());
        if (l.y <= a.getY()) return new Point2D.Double(l.x, a.getY() - 16);
        if (l.x <= a.getX()) return new Point2D.Double(a.getX(), l.y);
        return new Point2D.Double(a.getMaxX(), l.y);
    }

    private void paintBuilding(Graphics2D g, Location l, float n) {
        Rectangle2D a = l.area;
        double H = 16, x = a.getX(), y = a.getY(), w = a.getWidth(), h = a.getHeight();
        Color acc = l.category.color;
        Color roof = lerp(lerp(acc, Color.WHITE, 0.82f), lerp(new Color(0x1A2350), acc, 0.17f), n);
        Color face = lerp(lerp(acc, new Color(0x7D8AA3), 0.58f), new Color(0x0E1536), n);

        g.setColor(lerp(new Color(30, 45, 70, 46), new Color(0, 0, 0, 120), n));
        g.fill(new RoundRectangle2D.Double(x + 14, y + 6, w, h, 16, 16));
        g.setColor(face);
        g.fill(new RoundRectangle2D.Double(x, y, w, h, 14, 14));

    
        int cols = Math.max(3, (int) (w / 18));
        double step = (w - 16) / cols;
        for (int i = 0; i < cols; i++) {
            double wx = x + 8 + i * step + step / 2 - 3.5;
            double wy = y + h - H + 4;
            int hsh = (l.id * 73 + i * 31) % 7;
            boolean lit = hsh > 1;
            float flick = hsh == 6 ? 0.75f : 1f;
            Color day = lerp(face, Color.WHITE, 0.45f);
            Color nightC = lit ? Theme.alpha(new Color(0xFFD76E), 0.9f * flick) : new Color(0x1E2852);
            g.setColor(lerp(day, nightC, n));
            g.fill(new Rectangle2D.Double(wx, wy, 7, 7));
        }

        
        Point2D door = doorPoint(l);
        g.setColor(lerp(lerp(acc, Color.BLACK, 0.25f), new Color(0xFFC94D), n));
        if (l.y >= a.getMaxY()) g.fill(new RoundRectangle2D.Double(l.x - 9, y + h - 13, 18, 13, 4, 4));

        
        RoundRectangle2D top = new RoundRectangle2D.Double(x, y - H, w, h, 14, 14);
        g.setColor(roof);
        g.fill(top);
        g.setPaint(new GradientPaint((float) x, (float) (y - H), new Color(255, 255, 255, n > 0.5 ? 10 : 70), (float) x, (float) (y - H + h), new Color(255, 255, 255, 0)));
        g.fill(top);
        g.setStroke(new BasicStroke(2.2f));
        g.setColor(lerp(lerp(acc, Color.WHITE, 0.6f), lerp(new Color(0x2C3875), acc, 0.3f), n));
        g.draw(new RoundRectangle2D.Double(x + 8, y - H + 8, w - 16, h - 16, 8, 8));
        
        g.setColor(lerp(acc, lerp(acc, new Color(0x0B1230), 0.25f), n));
        g.fill(new RoundRectangle2D.Double(x + 16, y - H + 16, Math.min(48, w * 0.3), 7, 7, 7));
        Color unit = lerp(lerp(roof, Color.BLACK, 0.12f), lerp(roof, Color.WHITE, 0.08f), n);
        g.setColor(unit);
        g.fill(new RoundRectangle2D.Double(x + w * 0.64, y - H + h * 0.3, 22, 14, 4, 4));
        g.fill(new RoundRectangle2D.Double(x + w * 0.64 + 28, y - H + h * 0.3, 14, 14, 4, 4));

        if (l.category == Category.RELIGIOUS) paintDome(g, l, n);

        if (l.y < a.getY()) { // door on the north side
            g.setColor(lerp(lerp(acc, Color.BLACK, 0.2f), new Color(0xFFC94D), n));
            g.fill(new RoundRectangle2D.Double(door.getX() - 9, door.getY() - 4, 18, 7, 4, 4));
        } else if (l.x <= a.getX() || l.x >= a.getMaxX()) {
            g.setColor(lerp(lerp(acc, Color.BLACK, 0.2f), new Color(0xFFC94D), n));
            g.fill(new RoundRectangle2D.Double(door.getX() - 4, door.getY() - H / 2 - 9, 8, 18, 4, 4));
        }

    }

    private void paintDome(Graphics2D g, Location l, float n) {
        Rectangle2D a = l.area;
        double cx = a.getCenterX() - 10, cy = a.getCenterY() - 16, r = Math.min(a.getWidth(), a.getHeight()) * 0.24;
        g.setColor(new Color(0, 0, 0, 50));
        g.fill(new Ellipse2D.Double(cx - r + 6, cy - r + 6, r * 2, r * 2));
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx - r * 0.3, cy - r * 0.4), (float) (r * 1.3),
                new float[]{0f, 1f}, new Color[]{lerp(new Color(0x7FE0C0), new Color(0x2FD1A0), n), lerp(new Color(0x12A37F), new Color(0x0B5B4A), n)}));
        g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
        g.setColor(Theme.GOLD);
        g.fill(new Ellipse2D.Double(cx - 4, cy - 4, 8, 8));
        double mx = a.getMaxX() - 26, my = a.getY() + 8;
        g.setColor(lerp(new Color(0xE9F7F1), new Color(0x1D6E5B), n));
        g.fill(new Ellipse2D.Double(mx - 11, my - 11, 22, 22));
        g.setColor(Theme.GOLD);
        g.fill(new Ellipse2D.Double(mx - 3.5, my - 3.5, 7, 7));
    }


    private void paintSpecial(Graphics2D g, Location l, State s, float n) {
        Rectangle2D a = l.area;
        double x = a.getX(), y = a.getY(), w = a.getWidth(), h = a.getHeight();
        switch (l.category) {
            case GATE: {
                double px = l.x - 16;
                g.setColor(new Color(0, 0, 0, 60));
                g.fill(new RoundRectangle2D.Double(px + 5, y + 6, 32, 32, 8, 8));
                g.fill(new RoundRectangle2D.Double(px + 5, y + h - 26, 32, 32, 8, 8));
                g.setStroke(new BasicStroke(10, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(lerp(Theme.NAVY, new Color(0x3A4AA0), n));
                g.draw(new Line2D.Double(l.x, y + 20, l.x, y + h - 20));
                g.setStroke(new BasicStroke(3));
                g.setColor(Theme.GOLD);
                g.draw(new Line2D.Double(l.x, y + 20, l.x, y + h - 20));
                Color pil = lerp(new Color(0xE8E2D3), new Color(0x2A3570), n);
                g.setColor(pil);
                g.fill(new RoundRectangle2D.Double(px, y, 32, 32, 8, 8));
                g.fill(new RoundRectangle2D.Double(px, y + h - 32, 32, 32, 8, 8));
                g.setColor(Theme.GOLD);
                g.fill(new Ellipse2D.Double(px + 10, y + 10, 12, 12));
                g.fill(new Ellipse2D.Double(px + 10, y + h - 22, 12, 12));
                if (n > 0.05) {
                    for (double gy : new double[]{y + 16, y + h - 16}) {
                        g.setPaint(new RadialGradientPaint(new Point2D.Double(l.x, gy), 50f, new float[]{0f, 1f},
                                new Color[]{Theme.alpha(Theme.GOLD, 0.5f * n), Theme.alpha(Theme.GOLD, 0f)}));
                        g.fill(new Ellipse2D.Double(l.x - 50, gy - 50, 100, 100));
                    }
                }
                break;
            }
            case PARKING: {
                g.setColor(lerp(new Color(0xC9CED6), new Color(0x141C3A), n));
                g.fill(new RoundRectangle2D.Double(x, y, w, h, 18, 18));
                g.setStroke(new BasicStroke(2f));
                g.setColor(lerp(Color.WHITE, new Color(0x2E3B70), n));
                for (int row = 0; row <= 8; row++) {
                    double ly = y + 10 + row * 29;
                    g.draw(new Line2D.Double(x + 8, ly, x + 70, ly));
                    g.draw(new Line2D.Double(x + w - 70, ly, x + w - 8, ly));
                }
                for (double[] c : cars) {
                    g.setColor(new Color(0, 0, 0, 50));
                    g.fill(new RoundRectangle2D.Double(c[0] + 3, c[1] + 3, c[2], c[3], 9, 9));
                    g.setColor(lerp(CAR[(int) c[4]], lerp(CAR[(int) c[4]], new Color(0x0A0F25), 0.6f), n));
                    g.fill(new RoundRectangle2D.Double(c[0], c[1], c[2], c[3], 9, 9));
                    g.setColor(lerp(new Color(255, 255, 255, 150), new Color(120, 150, 220, 80), n));
                    g.fill(new RoundRectangle2D.Double(c[0] + 30, c[1] + 3, 12, c[3] - 6, 4, 4));
                }
                g.setFont(Theme.display(44f));
                g.setColor(lerp(new Color(255, 255, 255, 170), new Color(120, 140, 220, 90), n));
                Theme.centerText(g, "P", x + w / 2, y + h / 2);
                break;
            }
            case SPORTS: {
                g.setColor(lerp(new Color(0xD9785B), new Color(0x3C2433), n));
                g.fill(new RoundRectangle2D.Double(x, y, w, h, h, h));
                g.setStroke(new BasicStroke(1.5f));
                g.setColor(lerp(new Color(255, 255, 255, 140), new Color(255, 255, 255, 40), n));
                for (int k = 1; k <= 3; k++)
                    g.draw(new RoundRectangle2D.Double(x + k * 6, y + k * 6, w - k * 12, h - k * 12, h - k * 12, h - k * 12));
                double fx = x + 30, fy = y + 26, fw = w - 60, fh = h - 52;
                g.setColor(lerp(new Color(0x7CC46A), new Color(0x0F3326), n));
                g.fill(new RoundRectangle2D.Double(fx, fy, fw, fh, fh, fh));
                g.setColor(lerp(new Color(0x8FD07B), new Color(0x123A2C), n));
                for (int k = 0; k < 8; k += 2) g.fill(new Rectangle2D.Double(fx + fh / 2 + k * (fw - fh) / 8, fy, (fw - fh) / 8, fh));
                g.setStroke(new BasicStroke(2.5f));
                g.setColor(lerp(Color.WHITE, new Color(200, 230, 255, 120), n));
                g.draw(new Line2D.Double(x + w / 2, fy + 6, x + w / 2, fy + fh - 6));
                g.draw(new Ellipse2D.Double(x + w / 2 - 30, y + h / 2 - 30, 60, 60));
                g.draw(new Rectangle2D.Double(fx + 40, y + h / 2 - 40, 60, 80));
                g.draw(new Rectangle2D.Double(fx + fw - 100, y + h / 2 - 40, 60, 80));
                if (n > 0.05) { 
                    double[][] fl = {{x + 20, y + 10}, {x + w - 20, y + 10}, {x + 20, y + h - 10}, {x + w - 20, y + h - 10}};
                    for (double[] f : fl) {
                        g.setPaint(new RadialGradientPaint(new Point2D.Double(f[0], f[1]), 150f, new float[]{0f, 1f},
                                new Color[]{new Color(200, 230, 255, (int) (90 * n)), new Color(200, 230, 255, 0)}));
                        g.fill(new Ellipse2D.Double(f[0] - 150, f[1] - 150, 300, 300));
                        g.setColor(new Color(240, 250, 255, (int) (255 * n)));
                        g.fill(new Ellipse2D.Double(f[0] - 6, f[1] - 6, 12, 12));
                    }
                }
                break;
            }
            case PARK: {
                double cx = l.x, cy = l.y;
                g.setColor(lerp(PAVE_D, PAVE_N, n));
                g.fill(new Ellipse2D.Double(cx - 62, cy - 62, 124, 124));
                g.setColor(lerp(new Color(0xBFE0A8), new Color(0x10283A), n));
                g.fill(new Ellipse2D.Double(cx - 50, cy - 50, 100, 100));
                Color[] fl = {new Color(0xFF6B8B), new Color(0xFFD166), new Color(0xB794F6), new Color(0xFF8A3D)};
                for (int k = 0; k < 16; k++) {
                    double ang = k * Math.PI / 8;
                    g.setColor(lerp(fl[k % 4], lerp(fl[k % 4], new Color(0x0B1230), 0.5f), n));
                    g.fill(new Ellipse2D.Double(cx + Math.cos(ang) * 42 - 5, cy + Math.sin(ang) * 42 - 5, 10, 10));
                }
                g.setColor(lerp(new Color(0xDCE3EA), new Color(0x22306A), n));
                g.fill(new Ellipse2D.Double(cx - 32, cy - 32, 64, 64));
                g.setPaint(new RadialGradientPaint(new Point2D.Double(cx, cy), 28f, new float[]{0f, 1f},
                        new Color[]{lerp(new Color(0xBEE9FF), new Color(0x7DF3FF), n), lerp(new Color(0x5AB8EA), new Color(0x1470A0), n)}));
                g.fill(new Ellipse2D.Double(cx - 27, cy - 27, 54, 54));
                if (n > 0.05) {
                    g.setPaint(new RadialGradientPaint(new Point2D.Double(cx, cy), 90f, new float[]{0f, 1f},
                            new Color[]{new Color(90, 230, 255, (int) (80 * n)), new Color(90, 230, 255, 0)}));
                    g.fill(new Ellipse2D.Double(cx - 90, cy - 90, 180, 180));
                }
                break;
            }
            default: {
                if (l.name.startsWith("Assembly")) {
                    g.setColor(lerp(new Color(0xE4F5DA), new Color(0x0F2A2A), n));
                    g.fill(new RoundRectangle2D.Double(x, y, w, h, 22, 22));
                    g.setStroke(new BasicStroke(3.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{14f, 10f}, 0f));
                    g.setColor(lerp(new Color(0x22A06B), new Color(0x2FD18A), n));
                    g.draw(new RoundRectangle2D.Double(x + 6, y + 6, w - 12, h - 12, 18, 18));
                    double cx = x + w / 2, cy = y + h / 2;
                    g.setColor(new Color(0x16A34A));
                    g.fill(new RoundRectangle2D.Double(cx - 30, cy - 30, 60, 60, 14, 14));
                    campusnav.Icons.paint(g, "walk", cx - 8, cy, 26, Color.WHITE);
                    campusnav.Icons.paint(g, "arrow", cx + 12, cy, 16, Color.WHITE);
                } else { // bus stop
                    g.setColor(lerp(new Color(0x0EA5B7), new Color(0x0B4F63), n));
                    g.fill(new RoundRectangle2D.Double(x + 6, y, 70, 22, 8, 8));
                    g.setColor(new Color(0, 0, 0, 50));
                    g.fill(new RoundRectangle2D.Double(x + 18, y + 33, 132, 26, 10, 10));
                    g.setColor(lerp(new Color(0xF4BC1C), new Color(0x8A6A12), n));
                    g.fill(new RoundRectangle2D.Double(x + 14, y + 30, 132, 25, 10, 10));
                    g.setColor(lerp(new Color(0x2B3A70), new Color(0xFFE29A), n));
                    for (int k = 0; k < 6; k++) g.fill(new RoundRectangle2D.Double(x + 24 + k * 19, y + 35, 13, 9, 3, 3));
                }
            }
        }
    }

    
    private void paintTrees(Graphics2D g, State s, float n) {
        Color[] day = {new Color(0x7DBB6A), new Color(0x66AC5A), new Color(0x8DC87A)};
        Color[] nig = {new Color(0x113049), new Color(0x0E2A40), new Color(0x153852)};
        Color sh = lerp(new Color(30, 60, 30, 46), new Color(0, 0, 0, 110), n);
        for (double[] t : trees) {
            if (!visible(s, t[0], t[1], t[2] + 10)) continue;
            double x = t[0], y = t[1], r = t[2];
            int v = (int) t[3];
            g.setColor(sh);
            g.fill(new Ellipse2D.Double(x - r + 7, y - r * 0.8 + 8, r * 2, r * 1.7));
            Color base = lerp(day[v], nig[v], n);
            g.setColor(base);
            g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
            g.setColor(lerp(base, Color.WHITE, n > 0.5 ? 0.06f : 0.25f));
            g.fill(new Ellipse2D.Double(x - r * 0.65, y - r * 0.75, r * 1.05, r * 1.05));
        }
    }

    private void paintLampPosts(Graphics2D g, State s, float n) {
        for (double[] lp : lamps) {
            if (!visible(s, lp[0], lp[1], 12)) continue;
            g.setColor(lerp(new Color(0x8C96AA), new Color(0xFFE9B0), n));
            g.fill(new Ellipse2D.Double(lp[0] - 4.5, lp[1] - 4.5, 9, 9));
            if (n > 0.05) {
                g.setColor(Theme.alpha(LAMP, 0.45f * n));
                g.fill(new Ellipse2D.Double(lp[0] - 11, lp[1] - 11, 22, 22));
            }
        }
    }

   
    public void paintMini(Graphics2D g, State s) {
        float n = s.night;
        BufferedImage low = cache(n > 0.5f ? 1 : 0, 0);
        if (low != null) {
            double r = low.getWidth() / CampusData.WORLD_W;
            g.drawImage(low, AffineTransform.getScaleInstance(1 / r, 1 / r), null);
            paintMiniOverlays(g, s, n);
            return;
        }
        Rectangle2D B = CampusData.BOUNDARY;
        g.setColor(lerp(LAWN_D, LAWN_N, n));
        g.fill(new RoundRectangle2D.Double(B.getX(), B.getY(), B.getWidth(), B.getHeight(), 90, 90));
        g.setColor(lerp(new Color(0xFFFFFF), new Color(0x2B3A70), n));
        for (int i = 0; i < linePaths.size(); i++) {
            g.setStroke(new BasicStroke(graph.getLines().get(i).footpath ? 20 : 40, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(linePaths.get(i));
        }
        for (Location l : buildings) {
            g.setColor(lerp(lerp(l.category.color, Color.WHITE, 0.45f), lerp(new Color(0x26306A), l.category.color, 0.35f), n));
            g.fill(new RoundRectangle2D.Double(l.area.getX(), l.area.getY(), l.area.getWidth(), l.area.getHeight(), 20, 20));
        }
        paintMiniOverlays(g, s, n);
    }

    private void paintMiniOverlays(Graphics2D g, State s, float n) {
        g.setColor(Theme.RED);
        for (Road r : graph.getRoads()) {
            if (!r.blocked) continue;
            Location a = graph.get(r.a), b = graph.get(r.b);
            g.setStroke(new BasicStroke(40, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(a.x, a.y, b.x, b.y));
        }
        if (s.route != null && s.route.size() > 1) {
            g.setStroke(new BasicStroke(30, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.setColor(s.emergency ? Theme.RED : lerp(Theme.NAVY, Theme.GOLD, n));
            g.draw(poly(s.route, 0, Double.MAX_VALUE));
        }
    }
}
