package campusnav.screens;

import campusnav.Anim;
import campusnav.App;
import campusnav.Icons;
import campusnav.Theme;
import campusnav.ds.*;
import campusnav.map.MapCanvas;
import campusnav.ui.*;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;

/**
 * The navigator: a full-screen living map with floating controls (no dashboard).
 * This class is the controller that connects the GUI to the data structures.
 */
public class NavigatorScreen extends JPanel implements MapCanvas.Listener {

    private final App app;
    private final String user;

    // ---- data structures
    private final CampusGraph graph = CampusData.build();          // Graph + Dijkstra + BFS
    private final NavigationHistory history = new NavigationHistory(); // ArrayList
    private final HelpDeskQueue<HelpRequest> helpQueue = new HelpDeskQueue<>(); // Queue (FIFO)
    private HelpRequest nowServing;

    // ---- state
    private Location start, dest;
    private CampusGraph.PathResult preview;
    private boolean manualNight;
    private Timer finishTimer;

    // ---- view
    private final MapCanvas map = new MapCanvas(graph);
    private final BrandChip brand;
    private final RouteCapsule capsule;
    private final ZoomRail zoom;
    private final MiniMap mini;
    private final ArcDock dock;
    private final Drawer drawer;
    private final NavHud hud;
    private final Spotlight spotlight;
    private final PlaceCard placeCard;
    private final Toast toast = new Toast();
    private final Anim capShow = new Anim(0, 7), hudShow = new Anim(0, 7);
    private final Timer timer;
    private final long born = System.nanoTime();

    // drawer pages
    private ExplorePage explorePage;
    private BlockPage blockPage;
    private HelpPage helpPage;
    private HistoryPage historyPage;

    public NavigatorScreen(App app, String user) {
        super(null);
        this.app = app;
        this.user = user;
        setOpaque(false);

        start = find("Main Gate");
        map.setStart(start);
        map.setListener(this);
        helpQueue.enqueue(new HelpRequest("Ayesha", "Admission"));
        helpQueue.enqueue(new HelpRequest("Bilal", "Fee challan"));

        brand = new BrandChip(user, app::showLogin);
        capsule = new RouteCapsule(this::capsuleAction);
        zoom = new ZoomRail(this::zoomAction, map::getScale);
        mini = new MiniMap(map);
        dock = new ArcDock(this::dockAction);
        drawer = new Drawer(this::closeDrawer);
        drawer.setVisible(false);
        hud = new NavHud(this::stopNavigation);
        spotlight = new Spotlight(graph.getPlaces(), this::picked, this::closeSpotlight);
        placeCard = new PlaceCard(l -> { setStart(l); hidePlaceCard(); },
                l -> { setDest(l); hidePlaceCard(); go(); },
                this::hidePlaceCard);

        // first added = drawn on top
        add(spotlight);
        add(toast);
        add(placeCard);
        add(drawer);
        add(hud);
        add(capsule);
        add(brand);
        add(zoom);
        add(mini);
        add(dock);
        add(map);

        updateRoute();
        capShow.to(1);
        bindKeys();

        timer = new Timer(16, e -> tick());
        Timer hello = new Timer(1300, e -> toast.show("Welcome, " + user + "! Tap the TO box or any building to begin.", Toast.INFO));
        hello.setRepeats(false);
        hello.start();
    }

    @Override public boolean isOptimizedDrawingEnabled() { return false; }
    @Override public void addNotify() { super.addNotify(); timer.start(); }
    @Override public void removeNotify() { timer.stop(); super.removeNotify(); }

    private Location find(String name) {
        for (Location l : graph.getVertices()) if (l.name.equals(name)) return l;
        return graph.get(0);
    }

    /* ================================================================ frame loop + layout */
    private void tick() {
        map.tick();
        int W = getWidth(), H = getHeight();
        if (W <= 0) return;
        map.setBounds(0, 0, W, H);

        float dp = Theme.easeOutCubic(drawer.progress());
        int dw = Math.min(390, Math.max(330, W / 3));
        drawer.setBounds((int) (W - (dw + 20) * dp), 100, dw, H - 124);
        if (dp < 0.005f && !drawer.isOpen() && drawer.isVisible()) drawer.setVisible(false);

        float cv = Theme.easeOutCubic(capShow.get());
        int capX = Math.max((W - RouteCapsule.W) / 2, BrandChip.W + 40);
        capsule.setBounds(capX, (int) (18 - (1 - cv) * 140), RouteCapsule.W, RouteCapsule.H);
        float hv = Theme.easeOutCubic(hudShow.get());
        int hudX = Math.max((W - NavHud.W) / 2, BrandChip.W + 40);
        hud.setBounds(hudX, (int) (18 - (1 - hv) * 160), NavHud.W, NavHud.H);

        float intro = Theme.step((System.nanoTime() - born) / 1e9, 0.2, 0.7);
        brand.setBounds(20, (int) (18 - (1 - intro) * 90), BrandChip.W, BrandChip.H);
        zoom.setBounds((int) (W - ZoomRail.TOTAL_W - 20 - (dw + 20) * dp + (1 - intro) * 90), (H - ZoomRail.H) / 2, ZoomRail.TOTAL_W, ZoomRail.H);
        mini.setBounds((int) (20 - (1 - intro) * 280), H - MiniMap.H - 20, MiniMap.W, MiniMap.H);
        double dk = Theme.clamp(H / 900.0, 0.8, 1.0);
        dock.setScale(dk);
        int dw2 = (int) (560 * dk), dh2 = (int) (292 * dk);
        dock.setBounds((W - dw2) / 2, H - dh2, dw2, dh2);
        toast.setBounds((W - 700) / 2, H - 352, 700, 60);
        spotlight.setBounds(0, 0, W, H);
        spotlight.tickLayout();

        if (placeCard.isVisible() && placeCard.place() != null) {
            Location l = placeCard.place();
            double top = l.area != null ? l.area.getY() - 30 : l.y - 30;
            Point2D a = map.toScreen(l.area != null ? l.area.getCenterX() : l.x, top);
            int x = (int) Theme.clamp(a.getX() - PlaceCard.W / 2.0, 12, W - PlaceCard.W - 12);
            int y = (int) a.getY() - PlaceCard.H;
            boolean down = y > 96;
            if (!down) {
                Point2D b = map.toScreen(l.area != null ? l.area.getCenterX() : l.x, l.area != null ? l.area.getMaxY() + 8 : l.y + 20);
                y = (int) b.getY();
            }
            placeCard.setPointerDown(down);
            placeCard.setBounds(x, y, PlaceCard.W, PlaceCard.H);
        }

        boolean nav = map.isNavigating();
        dock.setReady(dest != null && preview != null && preview.found() && !nav);
        dock.setNavigating(nav);
        dock.setNight(map.isNightTarget());
        dock.setActive("block", map.isBlockMode());
        dock.setActive("explore", "explore".equals(drawer.currentId()));
        dock.setActive("help", "help".equals(drawer.currentId()));
        dock.setActive("history", "history".equals(drawer.currentId()));
        zoom.setFollow(map.isFollowing(), map.getPhase() == 2);

        if (nav) {
            Location d = map.getRoute() != null ? map.getRoute().get(map.getRoute().size() - 1) : dest;
            Location nx = map.nextPlace();
            double m = map.remainingMeters();
            hud.update(d == null ? "" : d.name, nx == null ? "" : nx.name, map.currentRoad(), m,
                    CampusGraph.minutesFor(m), map.progress(), map.isEmergency(), map.getPhase() == 3, map.getPhase() == 1);
        }
        if (explorePage != null && "explore".equals(drawer.currentId())) explorePage.sync();
        repaint();
    }

    /* ================================================================ route logic */
    private void setStart(Location l) {
        if (map.isNavigating()) { toast.show("Stop the current walk first", Toast.WARN); return; }
        start = l;
        map.setStart(l);
        if (dest == l) { dest = null; map.setDest(null); }
        updateRoute();
        toast.show("Start set to " + l.name, Toast.OK);
    }

    private void setDest(Location l) {
        if (map.isNavigating()) { toast.show("Stop the current walk first", Toast.WARN); return; }
        if (l == start) { toast.show("You are already at " + l.name, Toast.INFO); return; }
        dest = l;
        map.setDest(l);
        updateRoute();
    }

    private void updateRoute() {
        String summary = null;
        boolean bad = false;
        if (start != null && dest != null && start != dest) {
            preview = graph.shortestPath(start.id, dest.id);
            if (preview.found()) {
                summary = fmtMeters(preview.meters()) + "  \u00b7  " + preview.minutes() + " min walk  \u00b7  shortest path";
            } else {
                summary = "No open route \u2014 a blocked road cuts it off";
                bad = true;
            }
            map.showPreview(preview);
        } else {
            preview = null;
            map.showPreview(null);
        }
        capsule.setValues(start == null ? "" : start.name, dest == null ? null : dest.name, summary, bad);
    }

    private void go() {
        if (map.isNavigating()) { stopNavigation(); return; }
        if (dest == null) {
            toast.show("Choose where you want to go", Toast.INFO);
            openSpotlight("to");
            return;
        }
        if (preview == null || !preview.found()) {
            toast.show("No route \u2014 reopen a blocked road first", Toast.WARN);
            return;
        }
        startNavigation(preview, false);
    }

    private void startNavigation(CampusGraph.PathResult r, boolean emergency) {
        spotlight.close();
        hidePlaceCard();
        closeDrawer();
        if (finishTimer != null) finishTimer.stop();
        map.startNavigation(r, emergency);
        history.add(r.path.get(0), r.path.get(r.path.size() - 1), r.meters(), emergency);
        capShow.to(0);
        hudShow.to(1);
        if (emergency) toast.show("Emergency route to " + r.path.get(r.path.size() - 1).name, Toast.WARN);
        else toast.show("Night guidance on \u2014 " + fmtMeters(r.meters()) + " to go", Toast.OK);
    }

    private void stopNavigation() {
        if (!map.isNavigating()) return;
        if (map.getPhase() == 3) { completeArrival(); return; }
        if (finishTimer != null) finishTimer.stop();
        Location at = map.stopNavigation();
        finish(at);
        toast.show("Walk stopped at " + at.name, Toast.INFO);
    }

    private void finish(Location at) {
        if (at != null && at.isJunction()) at = nearestPlace(at);
        start = at;
        map.setStart(at);
        dest = null;
        map.setDest(null);
        map.setNight(manualNight);
        hudShow.to(0);
        capShow.to(1);
        updateRoute();
        map.fitCampus();
    }

    /** If the student already arrived, finish now instead of waiting for the timer. */
    private void completeArrival() {
        if (map.getPhase() != 3) return;
        if (finishTimer != null) finishTimer.stop();
        finish(map.stopNavigation());
    }

    private Location nearestPlace(Location j) {
        Location best = null;
        double bd = 1e9;
        for (Location l : graph.getPlaces()) {
            double d = Math.hypot(l.x - j.x, l.y - j.y);
            if (d < bd) { bd = d; best = l; }
        }
        return best;
    }

    @Override
    public void arrived() {
        finishTimer = new Timer(2800, e -> {
            Location at = map.stopNavigation();
            finish(at);
            toast.show("Arrived at " + at.name + " \u2014 saved to history", Toast.OK);
        });
        finishTimer.setRepeats(false);
        finishTimer.start();
    }

    private void emergency() {
        if (map.isNavigating()) {
            if (finishTimer != null) finishTimer.stop();
            Location at = map.stopNavigation();
            finish(at);
        }
        CampusGraph.PathResult r = graph.nearestEmergency(start.id);
        if (!r.found()) {
            toast.show("No safe point reachable \u2014 reopen blocked roads!", Toast.WARN);
            return;
        }
        dest = r.path.get(r.path.size() - 1);
        map.setDest(dest);
        if (map.isBlockMode()) map.setBlockMode(false);
        startNavigation(r, true);
    }

    /* ================================================================ map listener */
    @Override
    public void placeClicked(Location l) {
        map.setSelected(l);
        placeCard.setPlace(l, distanceText(l));
    }

    @Override
    public void roadClicked(Road r) {
        if (map.isNavigating()) { toast.show("Stop the walk to change roads", Toast.WARN); return; }
        r.blocked = !r.blocked;
        toast.show((r.blocked ? "Blocked: " : "Reopened: ") + r.name + " (" + segName(r) + ")", r.blocked ? Toast.WARN : Toast.OK);
        updateRoute();
        if (blockPage != null) blockPage.refresh();
    }

    @Override
    public void emptyClicked() { hidePlaceCard(); }

    private void hidePlaceCard() {
        placeCard.hideCard();
        map.setSelected(null);
    }

    private String distanceText(Location l) {
        if (l == start) return "You are here";
        CampusGraph.PathResult r = graph.shortestPath(start.id, l.id);
        if (!r.found()) return "Unreachable from " + start.name + " (blocked roads)";
        return fmtMeters(r.meters()) + " from " + start.name + "  \u00b7  " + r.minutes() + " min";
    }

    /* ================================================================ overlays */
    private void capsuleAction(String id) {
        switch (id) {
            case "from": openSpotlight("from"); break;
            case "to": openSpotlight("to"); break;
            case "swap":
                if (dest == null) { toast.show("Pick a destination first", Toast.INFO); return; }
                if (map.isNavigating()) return;
                Location t = start;
                start = dest;
                dest = t;
                map.setStart(start);
                map.setDest(dest);
                updateRoute();
                break;
            default:
        }
    }

    private void openSpotlight(String mode) {
        completeArrival();
        hidePlaceCard();
        if (mode.equals("from")) spotlight.open("from", "Where are you starting from?", "Pick your current location \u2014 the student will start there.");
        else if (mode.equals("to")) spotlight.open("to", "Where do you want to go?", "Pick a destination \u2014 Dijkstra finds the shortest open route.");
        else spotlight.open("find", "Search the campus", "Type to filter with linear search \u2014 results sorted A to Z.");
    }

    private void picked(String mode, Location l) {
        spotlight.close();
        if (mode.equals("from")) setStart(l);
        else if (mode.equals("to")) {
            setDest(l);
            if (preview != null && preview.found()) toast.show("Route ready \u2014 tap GO to start walking", Toast.OK);
        } else {
            double cy = l.area != null ? l.area.getCenterY() : l.y;
            map.flyTo(l.x, cy - 40, Math.max(1.2, map.getScale()));
            map.setSelected(l);
            placeCard.setPlace(l, distanceText(l));
        }
    }

    private void zoomAction(String id) {
        switch (id) {
            case "zoomin": map.zoomBy(1.35); break;
            case "zoomout": map.zoomBy(1 / 1.35); break;
            case "fit": map.fitCampus(); break;
            case "follow":
                if (map.getPhase() == 2) map.setFollow(true);
                else toast.show("Follow works while walking", Toast.INFO);
                break;
            default:
        }
    }

    private void dockAction(String id) {
        if (!id.equals("go") && !id.equals("theme")) completeArrival();
        switch (id) {
            case "go": go(); break;
            case "search": openSpotlight("find"); break;
            case "emergency": emergency(); break;
            case "theme":
                boolean on = !map.isNightTarget();
                map.setNight(on);
                if (!map.isNavigating()) manualNight = on;
                toast.show(on ? "Night mode" : "Day mode", Toast.INFO);
                break;
            case "explore":
            case "block":
            case "help":
            case "history":
                if (id.equals(drawer.currentId())) closeDrawer();
                else openDrawer(id);
                break;
            default:
        }
    }

    private void openDrawer(String id) {
        if (map.isNavigating() && (id.equals("block") || id.equals("explore"))) {
            toast.show("Stop the walk to use this", Toast.WARN);
            return;
        }
        String prev = drawer.currentId();
        if ("block".equals(prev)) map.setBlockMode(false);
        if ("explore".equals(prev)) map.clearBfs();
        hidePlaceCard();
        switch (id) {
            case "explore":
                if (explorePage == null) explorePage = new ExplorePage();
                explorePage.run();
                drawer.show(id, "Explore campus", "Breadth-First Search from " + start.name, "network", Theme.CYAN, explorePage);
                break;
            case "block":
                if (blockPage == null) blockPage = new BlockPage();
                blockPage.refresh();
                map.setBlockMode(true);
                drawer.show(id, "Block & restore roads", "Tap a road on the map to close or reopen it", "barrier", Theme.RED, blockPage);
                break;
            case "help":
                if (helpPage == null) helpPage = new HelpPage();
                helpPage.refresh();
                drawer.show(id, "Help desk queue", "First in, first out \u2014 fair for everyone", "headset", Theme.GOLD, helpPage);
                break;
            case "history":
                if (historyPage == null) historyPage = new HistoryPage();
                historyPage.refresh();
                drawer.show(id, "Navigation history", history.size() + (history.size() == 1 ? " walk" : " walks") + " saved this session", "clock", new Color(0x7B61FF), historyPage);
                break;
            default:
        }
    }

    private void closeSpotlight() { spotlight.close(); }

    private void closeDrawer() {
        if ("block".equals(drawer.currentId())) map.setBlockMode(false);
        if ("explore".equals(drawer.currentId())) map.clearBfs();
        drawer.close();
    }

    private void bindKeys() {
        InputMap im = getInputMap(WHEN_IN_FOCUSED_WINDOW);
        ActionMap am = getActionMap();
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "esc");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK), "find");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_EQUALS, InputEvent.CTRL_DOWN_MASK), "zin");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_ADD, InputEvent.CTRL_DOWN_MASK), "zin");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_MINUS, InputEvent.CTRL_DOWN_MASK), "zout");
        im.put(KeyStroke.getKeyStroke(KeyEvent.VK_SUBTRACT, InputEvent.CTRL_DOWN_MASK), "zout");
        am.put("esc", act(() -> {
            if (spotlight.isOpen()) spotlight.close();
            else if (placeCard.isVisible()) hidePlaceCard();
            else if (drawer.isOpen()) closeDrawer();
        }));
        am.put("find", act(() -> openSpotlight("find")));
        am.put("zin", act(() -> map.zoomBy(1.35)));
        am.put("zout", act(() -> map.zoomBy(1 / 1.35)));
    }

    private static AbstractAction act(Runnable r) {
        return new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { r.run(); }
        };
    }

    /* ================================================================ helpers */
    static String fmtMeters(double m) {
        return m >= 1000 ? String.format("%.1f km", m / 1000) : Math.round(m) + " m";
    }

    private String segName(Road r) {
        return graph.get(r.a).name + "  -  " + graph.get(r.b).name;
    }

    /* ================================================================ drawer pages */

    /** BFS traversal, animated on the map level by level. */
    private class ExplorePage extends JPanel {
        final TextNote note = new TextNote("How BFS works", "");
        final PillButton replay = new PillButton("Replay traversal", "play", PillButton.DARK, this::run);
        final ListView list = new ListView();
        CampusGraph.BfsResult res;
        int shown = -1;

        ExplorePage() {
            super(null);
            setOpaque(false);
            add(note);
            add(replay);
            add(list);
            list.rowH = 50;
            list.setOnClick(it -> {
                Location l = (Location) it.data;
                map.flyTo(l.x, l.y, Math.max(1.1, map.getScale()));
            });
        }

        void run() {
            res = graph.bfs(start.id);
            map.runBfs(res);
            int maxL = 0;
            for (int v : res.order) maxL = Math.max(maxL, res.level[v]);
            note.setText("Starting at " + start.name + ", the queue visits every neighbour before going one level deeper. "
                    + res.order.size() + " of " + graph.size() + " points reached in " + (maxL + 1) + " levels (blocked roads are skipped).");
            ArrayList<ListView.Item> items = new ArrayList<>();
            for (int k = 0; k < res.order.size(); k++) {
                Location l = graph.get(res.order.get(k));
                items.add(new ListView.Item((k + 1) + ".  " + l.name, l.isJunction() ? "Road junction" : l.category.label,
                        l.isJunction() ? "route" : Icons.forCategory(l.category), l.isJunction() ? Theme.MUTED : l.category.color, l)
                        .badge("Level " + res.level[l.id]));
            }
            list.setItems(items);
            shown = -1;
        }

        /** Highlights the row of the vertex being visited right now. */
        void sync() {
            if (res == null) return;
            int k = (int) Math.min(res.order.size() - 1, Math.floor(map.bfsTime() / campusnav.map.MapRenderer.BFS_STEP));
            if (k == shown || k < 0) return;
            shown = k;
            for (int i = 0; i < list.getItems().size(); i++) list.getItems().get(i).hi(i == k && map.bfsTime() < res.order.size() * campusnav.map.MapRenderer.BFS_STEP + 0.3);
        }

        @Override public void doLayout() {
            int w = getWidth();
            note.setBounds(0, 0, w, 98);
            replay.setBounds(0, 104, w, 46);
            list.setBounds(0, 162, w, getHeight() - 162);
        }
    }

    /** Road blocking and restoration. */
    private class BlockPage extends JPanel {
        final TextNote note = new TextNote("Live road closures",
                "Closed roads are skipped by Dijkstra and BFS, so routes bend around them. Hover a road and click to toggle.");
        final ListView list = new ListView();
        final PillButton restore = new PillButton("Reopen all roads", "check", PillButton.SECONDARY, () -> {
            graph.restoreAll();
            updateRoute();
            refresh();
            toast.show("All roads are open again", Toast.OK);
        });

        BlockPage() {
            super(null);
            setOpaque(false);
            add(note);
            add(restore);
            add(list);
            list.rowH = 54;
            list.setOnClick(it -> roadClicked((Road) it.data));
        }

        void refresh() {
            ArrayList<ListView.Item> items = new ArrayList<>();
            // blocked roads first, then the rest
            for (int pass = 0; pass < 2; pass++) {
                for (Road r : graph.getRoads()) {
                    if (r.blocked != (pass == 0)) continue;
                    items.add(new ListView.Item(r.name, segName(r) + "  \u00b7  " + fmtMeters(r.length * CampusGraph.METERS_PER_UNIT),
                            r.blocked ? "barrier" : "route", r.blocked ? Theme.RED : Theme.GREEN, r)
                            .badge(r.blocked ? "BLOCKED" : "OPEN"));
                }
            }
            list.setItems(items);
            note.setHeading("Live road closures  \u00b7  " + graph.blockedCount() + " closed");
        }

        @Override public void doLayout() {
            int w = getWidth();
            note.setBounds(0, 0, w, 78);
            restore.setBounds(0, 84, w, 46);
            list.setBounds(0, 142, w, getHeight() - 142);
        }
    }

    /** Help desk queue (enqueue / dequeue). */
    private class HelpPage extends JPanel {
        final GlassField name = new GlassField("Your name", "user", false);
        final String[] topics = {"Admission", "Fee challan", "Timetable", "Lost & found", "Other"};
        final Chip[] chips = new Chip[topics.length];
        final PillButton join = new PillButton("Join queue", "ticket", PillButton.PRIMARY, this::join);
        final PillButton serve = new PillButton("Serve next", "next", PillButton.DARK, this::serve);
        final Ticket ticket = new Ticket();
        final ListView list = new ListView();
        final PillButton goDesk = new PillButton("Walk me to the Help Desk", "walk", PillButton.SECONDARY, () -> {
            closeDrawer();
            setDest(find("Reception & Help Desk"));
            go();
        });
        int topic = 0;

        HelpPage() {
            super(null);
            setOpaque(false);
            add(name);
            for (int i = 0; i < topics.length; i++) {
                final int k = i;
                chips[i] = new Chip(topics[i], i == 0, () -> {
                    topic = k;
                    for (int j = 0; j < chips.length; j++) chips[j].setSelected(j == k);
                });
                add(chips[i]);
            }
            add(join);
            add(serve);
            add(ticket);
            add(list);
            add(goDesk);
            list.rowH = 50;
            name.field.addActionListener(e -> join());
        }

        void join() {
            String n = name.getText().trim();
            if (n.isEmpty()) { name.setError(true); toast.show("Please type your name", Toast.WARN); return; }
            HelpRequest r = new HelpRequest(n, topics[topic]);
            helpQueue.enqueue(r);
            name.setText("");
            refresh();
            toast.show("Ticket #" + r.ticket + " \u2014 you are number " + helpQueue.size() + " in line", Toast.OK);
        }

        void serve() {
            if (helpQueue.isEmpty()) { toast.show("Queue is empty", Toast.INFO); return; }
            nowServing = helpQueue.dequeue();
            ticket.pop();
            refresh();
            toast.show("Now serving #" + nowServing.ticket + " " + nowServing.name, Toast.OK);
        }

        void refresh() {
            ArrayList<ListView.Item> items = new ArrayList<>();
            int pos = 1;
            for (HelpRequest r : helpQueue.toList()) {
                items.add(new ListView.Item("#" + r.ticket + "  " + r.name, r.topic + "  \u00b7  joined " + r.time,
                        "ticket", pos == 1 ? Theme.GOLD : Theme.NAVY, r).badge(pos == 1 ? "NEXT" : ordinal(pos)));
                pos++;
            }
            list.setItems(items);
            list.setEmpty("No one is waiting");
        }

        @Override public void doLayout() {
            int w = getWidth(), h = getHeight();
            name.setBounds(0, 0, w, 58);
            int x = 0, y = 68;
            for (Chip c : chips) {
                int cw = c.prefWidth();
                if (x + cw > w) { x = 0; y += 36; }
                c.setBounds(x, y, cw, 28);
                x += cw + 8;
            }
            y += 40;
            join.setBounds(0, y, w / 2 - 5, 46);
            serve.setBounds(w / 2 + 5, y, w / 2 - 5, 46);
            y += 58;
            ticket.setBounds(0, y, w, 78);
            y += 88;
            list.setBounds(0, y, w, Math.max(60, h - y - 56));
            goDesk.setBounds(0, h - 46, w, 46);
        }

        private String ordinal(int n) {
            if (n % 100 >= 11 && n % 100 <= 13) return n + "th";
            switch (n % 10) {
                case 1: return n + "st";
                case 2: return n + "nd";
                case 3: return n + "rd";
                default: return n + "th";
            }
        }

        /** "Now serving" ticket with a perforated edge. */
        class Ticket extends JComponent {
            long popAt;
            void pop() { popAt = System.nanoTime(); }

            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.hq(g);
                int w = getWidth(), h = getHeight();
                double t = (System.nanoTime() - popAt) / 1e9;
                double sc = popAt == 0 ? 1 : 0.92 + 0.08 * Theme.easeOutBack((float) Math.min(1, t / 0.45));
                g.translate(w / 2.0, h / 2.0);
                g.scale(sc, sc);
                g.translate(-w / 2.0, -h / 2.0);
                g.setPaint(new GradientPaint(0, 0, Theme.NAVY, w, h, new Color(0x3A4BB0)));
                g.fill(new RoundRectangle2D.Double(0, 0, w, h, 20, 20));
                g.setColor(Theme.dn(new Color(250, 251, 254), new Color(18, 24, 60)));
                for (int i = 0; i < 6; i++) g.fillOval(w - 92 - 5, 6 + i * 12, 10, 8);
                g.setFont(Theme.font(Font.BOLD, 10.5f));
                g.setColor(Theme.GOLD);
                Theme.spaced(g, "NOW SERVING", 18, 24, 1.6f);
                g.setFont(Theme.display(18f));
                g.setColor(Color.WHITE);
                String who = nowServing == null ? "Counter is free" : nowServing.name;
                g.drawString(Theme.fit(g, who, w - 130), 18, 48);
                g.setFont(Theme.font(Font.PLAIN, 12f));
                g.setColor(new Color(200, 210, 250));
                g.drawString(nowServing == null ? "Press \u201cServe next\u201d to call the front" : nowServing.topic + "  \u00b7  " + nowServing.time, 18, 66);
                g.setFont(Theme.display(24f));
                g.setColor(Theme.GOLD);
                Theme.centerText(g, nowServing == null ? "\u2014" : "#" + nowServing.ticket, w - 46, h / 2.0 - 6);
                g.setFont(Theme.font(Font.BOLD, 10.5f));
                g.setColor(new Color(200, 210, 250));
                Theme.centerText(g, helpQueue.size() + " waiting", w - 46, h / 2.0 + 18);
                g.dispose();
            }
        }
    }

    /** Navigation history (ArrayList, newest first). */
    private class HistoryPage extends JPanel {
        final TextNote note = new TextNote("Stored in an ArrayList", "Every walk is added to the list. Click one to load the same route again.");
        final ListView list = new ListView();
        final PillButton clear = new PillButton("Clear history", "trash", PillButton.SECONDARY, () -> {
            history.clear();
            refresh();
            toast.show("History cleared", Toast.INFO);
        });

        HistoryPage() {
            super(null);
            setOpaque(false);
            add(note);
            add(list);
            add(clear);
            list.rowH = 58;
            list.setOnClick(it -> {
                NavigationHistory.Entry e = (NavigationHistory.Entry) it.data;
                if (map.isNavigating()) { toast.show("Stop the current walk first", Toast.WARN); return; }
                start = e.from;
                map.setStart(start);
                dest = e.to;
                map.setDest(dest);
                updateRoute();
                closeDrawer();
                toast.show("Route loaded \u2014 tap GO to walk it again", Toast.OK);
            });
        }

        void refresh() {
            ArrayList<ListView.Item> items = new ArrayList<>();
            for (NavigationHistory.Entry e : history.newestFirst())
                items.add(new ListView.Item(e.from.name + "  to  " + e.to.name,
                        fmtMeters(e.meters) + "  \u00b7  " + CampusGraph.minutesFor(e.meters) + " min  \u00b7  " + e.time,
                        e.emergency ? "siren" : "route", e.emergency ? Theme.RED : new Color(0x7B61FF), e).badge(e.emergency ? "SOS" : "Again"));
            list.setItems(items);
            list.setEmpty("No walks yet \u2014 navigate somewhere first");
        }

        @Override public void doLayout() {
            int w = getWidth(), h = getHeight();
            note.setBounds(0, 0, w, 62);
            list.setBounds(0, 70, w, h - 70 - 56);
            clear.setBounds(0, h - 46, w, 46);
        }
    }
}
