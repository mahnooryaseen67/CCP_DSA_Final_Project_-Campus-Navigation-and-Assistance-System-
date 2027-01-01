package campusnav.ui;

import campusnav.Theme;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;

/** Wrapped paragraph text (optionally with a small bold heading). */
public class TextNote extends JComponent {

    private String heading, text;
    private float size = 12.5f;
    private Color headColor;

    public TextNote(String heading, String text) {
        this.heading = heading;
        this.text = text;
        setOpaque(false);
    }

    public void setText(String t) { text = t; }
    public void setHeading(String h) { heading = h; }
    public void setHeadColor(Color c) { headColor = c; }
    public TextNote size(float s) { size = s; return this; }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        float y = 0;
        if (heading != null) {
            g.setFont(Theme.font(Font.BOLD, 11f));
            g.setColor(headColor != null ? headColor : Theme.dn(Theme.NAVY, Theme.GOLD));
            y += 12;
            Theme.spaced(g, heading.toUpperCase(), 0, y, 1.6f);
            y += 8;
        }
        g.setFont(Theme.font(Font.PLAIN, size));
        g.setColor(Theme.subtext());
        FontMetrics fm = g.getFontMetrics();
        for (String line : wrap(text, fm, getWidth())) {
            y += fm.getHeight();
            g.drawString(line, 0, y - fm.getDescent());
        }
        g.dispose();
    }

    static ArrayList<String> wrap(String s, FontMetrics fm, int w) {
        ArrayList<String> out = new ArrayList<>();
        if (s == null) return out;
        for (String para : s.split("\n")) {
            StringBuilder line = new StringBuilder();
            for (String word : para.split(" ")) {
                String t = line.length() == 0 ? word : line + " " + word;
                if (fm.stringWidth(t) > w && line.length() > 0) {
                    out.add(line.toString());
                    line = new StringBuilder(word);
                } else {
                    line = new StringBuilder(t);
                }
            }
            out.add(line.toString());
        }
        return out;
    }
}
