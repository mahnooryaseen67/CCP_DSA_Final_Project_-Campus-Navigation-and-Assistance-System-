package campusnav.ui;

import campusnav.Anim;
import campusnav.Icons;
import campusnav.Theme;
import campusnav.ds.Location;
import campusnav.ds.SearchSort;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.function.BiConsumer;

/** Centered search sheet: linear search as you type, results bubble-sorted A to Z. */
public class Spotlight extends JPanel {

    private final ArrayList<Location> places;
    private final GlassField search = new GlassField("Search places, e.g. library, cafe, medical", "search", false);
    private final ListView list = new ListView();
    private final Chip sortChip;
    private final BiConsumer<String, Location> onPick;
    private final Runnable onClose;
    private final Anim open = new Anim(0, 10);
    private String mode = "find", title = "", subtitle = "";
    private boolean sorted = true;
    private int lastCompared, lastFound;

    public Spotlight(ArrayList<Location> places, BiConsumer<String, Location> onPick, Runnable onClose) {
        super(null);
        this.places = places;
        this.onPick = onPick;
        this.onClose = onClose;
        setOpaque(false);
        setVisible(false);
        sortChip = new Chip("A\u2013Z  \u00b7  Bubble Sort", true, () -> {
            sorted = !sorted;
            refresh();
        });
        add(search);
        add(sortChip);
        add(list);
        list.rowH = 54;
        list.setOnClick(it -> onPick.accept(mode, (Location) it.data));
        search.field.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refresh(); }
            public void removeUpdate(DocumentEvent e) { refresh(); }
            public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        search.field.addActionListener(e -> {
            if (!list.getItems().isEmpty()) onPick.accept(mode, (Location) list.getItems().get(0).data);
        });
        addMouseListener(new MouseAdapter() {
            @Override public void mouseReleased(MouseEvent e) {
                if (!card().contains(e.getPoint())) onClose.run();
            }
        });
    }

    public void open(String mode, String title, String subtitle) {
        this.mode = mode;
        this.title = title;
        this.subtitle = subtitle;
        search.setText("");
        refresh();
        setVisible(true);
        open.to(1);
        SwingUtilities.invokeLater(search.field::requestFocusInWindow);
    }

    public void close() { open.to(0); }
    public boolean isOpen() { return open.target() > 0.5f; }

    private void refresh() {
        ArrayList<Location> base = sorted ? SearchSort.bubbleSortByName(places) : places;
        ArrayList<Location> res = SearchSort.linearSearch(base, search.getText());
        lastCompared = SearchSort.lastComparisons;
        lastFound = res.size();
        sortChip.setSelected(sorted);
        ArrayList<ListView.Item> items = new ArrayList<>();
        for (Location l : res)
            items.add(new ListView.Item(l.name, l.category.label + "  \u00b7  " + l.description, Icons.forCategory(l.category), l.category.color, l));
        list.setItems(items);
        list.setEmpty("No place matches \u201c" + search.getText().trim() + "\u201d");
    }

    private Rectangle card() {
        int cw = Math.min(620, getWidth() - 80), ch = Math.min(540, getHeight() - 140);
        return new Rectangle((getWidth() - cw) / 2, Math.max(60, (getHeight() - ch) / 2 - 20), cw, ch);
    }

    /** Called every frame: slide-in animation and hide when closed. */
    public void tickLayout() {
        float p = open.get();
        if (p < 0.01f && open.target() == 0) { if (isVisible()) setVisible(false); return; }
        Rectangle c = card();
        int off = (int) ((1 - Theme.easeOutCubic(p)) * 30);
        search.setBounds(c.x + 24, c.y + 84 + off, c.width - 48, 58);
        sortChip.setBounds(c.x + 24, c.y + 154 + off, sortChip.prefWidth() + 4, 28);
        list.setBounds(c.x + 14, c.y + 196 + off, c.width - 28, c.height - 210);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        float p = open.get();
        g.setColor(new Color(6, 10, 30, (int) (140 * p)));
        g.fillRect(0, 0, getWidth(), getHeight());
        Rectangle c = card();
        int off = (int) ((1 - Theme.easeOutCubic(p)) * 30);
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Theme.clamp(p * 1.3f, 0, 1)));
        Theme.glass(g, c.x, c.y + off, c.width, c.height, 30);
        g.setFont(Theme.display(22f));
        g.setColor(Theme.text());
        g.drawString(title, c.x + 26, c.y + 44 + off);
        g.setFont(Theme.font(Font.PLAIN, 12.5f));
        g.setColor(Theme.subtext());
        g.drawString(subtitle, c.x + 26, c.y + 66 + off);
        String info = lastFound + " of " + lastCompared + " places  \u00b7  Linear Search";
        g.setFont(Theme.font(Font.BOLD, 11.5f));
        int iw = g.getFontMetrics().stringWidth(info);
        g.setColor(Theme.subtext());
        g.drawString(info, c.x + c.width - 26 - iw, c.y + 173 + off);
        g.setColor(Theme.alpha(Theme.GOLD, 0.9f));
        g.fill(new RoundRectangle2D.Double(c.x + c.width - 70, c.y + 26 + off, 44, 22, 22, 22));
        g.setFont(Theme.font(Font.BOLD, 10.5f));
        g.setColor(Theme.NAVY_DEEP);
        Theme.centerText(g, "ESC", c.x + c.width - 48, c.y + 37 + off);
        g.dispose();
    }
}
