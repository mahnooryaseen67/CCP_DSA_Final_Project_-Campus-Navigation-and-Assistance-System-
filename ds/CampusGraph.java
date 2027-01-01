package campusnav.ds;
import java.util.ArrayList;
import java.util.Collections;

public class CampusGraph {

    public static final double METERS_PER_UNIT = 0.5;
    public static final double WALK_SPEED_MPS = 1.3;

    private final ArrayList<Location> vertices = new ArrayList<>();
    private final ArrayList<ArrayList<Road>> adj = new ArrayList<>();
    private final ArrayList<Road> roads = new ArrayList<>();
    private final ArrayList<RoadLine> lines = new ArrayList<>();


    public Location addLocation(String name, Category c, double x, double y,
                                java.awt.geom.Rectangle2D.Double area, String desc, boolean emergency) {
        Location l = new Location(vertices.size(), name, c, x, y, area, desc, emergency);
        vertices.add(l);
        adj.add(new ArrayList<Road>());
        return l;
    }

    public Road addRoad(int a, int b, String name, boolean footpath) {
        Location p = vertices.get(a), q = vertices.get(b);
        double len = Math.hypot(p.x - q.x, p.y - q.y);
        Road r = new Road(a, b, len, name, footpath);
        roads.add(r);
        adj.get(a).add(r);
        adj.get(b).add(r);
        return r;
    }

    public void addLine(String name, boolean footpath, int... ids) {
        lines.add(new RoadLine(name, footpath, ids));
        for (int i = 0; i + 1 < ids.length; i++) addRoad(ids[i], ids[i + 1], name, footpath);
    }

    public ArrayList<Location> getVertices() { return vertices; }
    public ArrayList<Road> getRoads() { return roads; }
    public ArrayList<RoadLine> getLines() { return lines; }
    public ArrayList<Road> neighbours(int v) { return adj.get(v); }
    public Location get(int id) { return vertices.get(id); }
    public int size() { return vertices.size(); }


    public ArrayList<Location> getPlaces() {
        ArrayList<Location> out = new ArrayList<>();
        for (Location l : vertices) if (!l.isJunction()) out.add(l);
        return out;
    }

    public Road roadBetween(int a, int b) {
        for (Road r : adj.get(a)) if (r.other(a) == b) return r;
        return null;
    }

    public int blockedCount() {
        int c = 0;
        for (Road r : roads) if (r.blocked) c++;
        return c;
    }

    public void restoreAll() {
        for (Road r : roads) r.blocked = false;
    }

 
    public static class PathResult {
        public final ArrayList<Location> path;
        public final double length; 
        PathResult(ArrayList<Location> path, double length) {
            this.path = path;
            this.length = length;
        }
        public boolean found() { return path != null && path.size() > 1; }
        public double meters() { return length * METERS_PER_UNIT; }
        public int minutes() { return minutesFor(meters()); }
    }

    public static int minutesFor(double meters) {
        return Math.max(1, (int) Math.ceil(meters / WALK_SPEED_MPS / 60.0));
    }

    public double[] dijkstra(int src, int[] prev) {
        int n = vertices.size();
        double[] dist = new double[n];
        boolean[] done = new boolean[n];
        for (int i = 0; i < n; i++) { dist[i] = Double.POSITIVE_INFINITY; prev[i] = -1; }
        dist[src] = 0;

        for (int step = 0; step < n; step++) {
            
            int u = -1;
            for (int i = 0; i < n; i++)
                if (!done[i] && (u == -1 || dist[i] < dist[u])) u = i;
            if (u == -1 || dist[u] == Double.POSITIVE_INFINITY) break;
            done[u] = true;

            
            for (Road r : adj.get(u)) {
                if (r.blocked) continue;
                int v = r.other(u);
                double nd = dist[u] + r.length;
                if (nd < dist[v]) {
                    dist[v] = nd;
                    prev[v] = u;
                }
            }
        }
        return dist;
    }

    public PathResult shortestPath(int src, int dst) {
        int[] prev = new int[vertices.size()];
        double[] dist = dijkstra(src, prev);
        if (dist[dst] == Double.POSITIVE_INFINITY) return new PathResult(null, Double.POSITIVE_INFINITY);
        ArrayList<Location> path = new ArrayList<>();
        for (int v = dst; v != -1; v = prev[v]) path.add(vertices.get(v));
        Collections.reverse(path);
        return new PathResult(path, dist[dst]);
    }

   
    public PathResult nearestEmergency(int src) {
        int[] prev = new int[vertices.size()];
        double[] dist = dijkstra(src, prev);
        int best = -1;
        for (Location l : vertices) {
            if (!l.emergency || l.id == src) continue;
            if (dist[l.id] == Double.POSITIVE_INFINITY) continue;
            if (best == -1 || dist[l.id] < dist[best]) best = l.id;
        }
        if (best == -1) return new PathResult(null, Double.POSITIVE_INFINITY);
        ArrayList<Location> path = new ArrayList<>();
        for (int v = best; v != -1; v = prev[v]) path.add(vertices.get(v));
        Collections.reverse(path);
        return new PathResult(path, dist[best]);
    }


    public static class BfsResult {
        public final ArrayList<Integer> order = new ArrayList<>();
        public final int[] level;
        public final int[] parent;
        BfsResult(int n) {
            level = new int[n];
            parent = new int[n];
        }
    }

    public BfsResult bfs(int src) {
        int n = vertices.size();
        BfsResult res = new BfsResult(n);
        boolean[] seen = new boolean[n];
        for (int i = 0; i < n; i++) { res.level[i] = -1; res.parent[i] = -1; }

        HelpDeskQueue<Integer> queue = new HelpDeskQueue<>(); 
        queue.enqueue(src);
        seen[src] = true;
        res.level[src] = 0;

        while (!queue.isEmpty()) {
            int u = queue.dequeue();
            res.order.add(u);
            for (Road r : adj.get(u)) {
                if (r.blocked) continue;
                int v = r.other(u);
                if (!seen[v]) {
                    seen[v] = true;
                    res.level[v] = res.level[u] + 1;
                    res.parent[v] = u;
                    queue.enqueue(v);
                }
            }
        }
        return res;
    }
}
