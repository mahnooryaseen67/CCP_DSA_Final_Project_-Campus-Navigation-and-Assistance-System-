package campusnav;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;

/** Colours, fonts, easing and small painting helpers shared by every screen. */
public final class Theme {

    private Theme() {}

    /* ---------------------------------------------------------- brand colours (from the HITMS logo) */
    public static final Color NAVY = new Color(0x26316E);
    public static final Color NAVY_DEEP = new Color(0x141B45);
    public static final Color INK = new Color(0x0A0F2C);
    public static final Color GOLD = new Color(0xF4BC1C);
    public static final Color GOLD_SOFT = new Color(0xFFD866);
    public static final Color CREAM = new Color(0xF7F4EC);
    public static final Color WHITE = Color.WHITE;
    public static final Color RED = new Color(0xEF4444);
    public static final Color GREEN = new Color(0x22C55E);
    public static final Color CYAN = new Color(0x38D9F5);
    public static final Color MUTED = new Color(0x8A94B8);

    /** 0 = day, 1 = night. Updated by the map, read by every overlay so the whole UI changes together. */
    public static volatile float night = 0f;

    /** day/night colour for the current mode. */
    public static Color dn(Color day, Color nightC) {
        return lerp(day, nightC, night);
    }

    /* ---------------------------------------------------------- fonts */
    private static String family;
    private static String displayFamily;

    private static String pick(String... names) {
        String[] all = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        for (String n : names)
            for (String a : all)
                if (a.equalsIgnoreCase(n)) return a;
        return "SansSerif";
    }

    public static Font font(int style, float size) {
        if (family == null) family = pick("Poppins", "Segoe UI", "Montserrat", "Inter", "Helvetica Neue", "Arial", "DejaVu Sans");
        return new Font(family, style, 12).deriveFont(size);
    }

    public static Font display(float size) {
        if (displayFamily == null)
            displayFamily = pick("Montserrat", "Poppins", "Segoe UI Black", "Segoe UI", "Arial Black", "DejaVu Sans");
        return new Font(displayFamily, Font.BOLD, 12).deriveFont(size);
    }

    /* ---------------------------------------------------------- maths */
    public static float clamp(float v, float a, float b) { return v < a ? a : (v > b ? b : v); }
    public static double clamp(double v, double a, double b) { return v < a ? a : (v > b ? b : v); }

    public static Color lerp(Color a, Color b, float t) {
        t = clamp(t, 0f, 1f);
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t),
                (int) (a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
    }

    public static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a)));
    }

    public static Color alpha(Color c, float f) {
        return alpha(c, (int) (255 * clamp(f, 0f, 1f)));
    }

    public static float easeOutCubic(float t) { t = clamp(t, 0, 1); return 1 - (1 - t) * (1 - t) * (1 - t); }
    public static float easeInOutCubic(float t) {
        t = clamp(t, 0, 1);
        return t < 0.5f ? 4 * t * t * t : 1 - (float) Math.pow(-2 * t + 2, 3) / 2;
    }
    public static float easeOutBack(float t) {
        t = clamp(t, 0, 1);
        float c1 = 1.70158f, c3 = c1 + 1;
        return 1 + c3 * (float) Math.pow(t - 1, 3) + c1 * (float) Math.pow(t - 1, 2);
    }

    /** progress of a timeline step: 0 before start, eased 0..1 during dur, 1 after. */
    public static float step(double t, double start, double dur) {
        return easeOutCubic((float) ((t - start) / dur));
    }

    /* ---------------------------------------------------------- painting */
    public static void hq(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
    }

    /** Cheap soft shadow: stacked translucent round rects. */
    public static void shadow(Graphics2D g, double x, double y, double w, double h, double arc, int spread, int strength) {
        for (int i = spread; i > 0; i -= 2) {
            int a = (int) (strength * (1 - i / (double) (spread + 1)) / (spread / 2.0 + 1));
            g.setColor(new Color(0, 0, 0, Math.max(1, a)));
            g.fill(new RoundRectangle2D.Double(x - i / 2.0, y - i / 2.0 + i / 3.0, w + i, h + i, arc + i, arc + i));
        }
    }

    private static final java.util.LinkedHashMap<String, BufferedImage> GLASS =
            new java.util.LinkedHashMap<String, BufferedImage>(64, 0.75f, true) {
                @Override protected boolean removeEldestEntry(java.util.Map.Entry<String, BufferedImage> e) { return size() > 90; }
            };

    /** Frosted panel that follows day/night mode (cached as an image per size and mode). */
    public static void glass(Graphics2D g, double x, double y, double w, double h, double arc) {
        double dsc = Math.max(1, g.getTransform().getScaleX());
        int nb = Math.round(night * 12);
        int pad = 22;
        String key = Math.round(w) + "x" + Math.round(h) + "/" + Math.round(arc) + "/" + nb + "/" + dsc;
        BufferedImage img = GLASS.get(key);
        if (img == null) {
            img = new BufferedImage((int) Math.ceil((w + 2 * pad) * dsc), (int) Math.ceil((h + 2 * pad) * dsc), BufferedImage.TYPE_INT_ARGB);
            Graphics2D ig = img.createGraphics();
            hq(ig);
            ig.scale(dsc, dsc);
            ig.translate(pad, pad);
            float saved = night;
            night = nb / 12f;
            glassRaw(ig, 0, 0, w, h, arc);
            night = saved;
            ig.dispose();
            GLASS.put(key, img);
        }
        g.drawImage(img, new java.awt.geom.AffineTransform(1 / dsc, 0, 0, 1 / dsc, x - pad, y - pad), null);
    }

    private static void glassRaw(Graphics2D g, double x, double y, double w, double h, double arc) {
        shadow(g, x, y, w, h, arc, 18, 70);
        RoundRectangle2D rr = new RoundRectangle2D.Double(x, y, w, h, arc, arc);
        Color top = dn(new Color(255, 255, 255, 248), new Color(22, 30, 70, 240));
        Color bot = dn(new Color(246, 248, 252, 248), new Color(12, 17, 45, 244));
        g.setPaint(new GradientPaint((float) x, (float) y, top, (float) x, (float) (y + h), bot));
        g.fill(rr);
        g.setStroke(new BasicStroke(1.2f));
        g.setColor(dn(new Color(255, 255, 255, 255), new Color(120, 140, 230, 70)));
        g.draw(new RoundRectangle2D.Double(x + 0.5, y + 0.5, w - 1, h - 1, arc, arc));
    }

    public static Color text() { return dn(new Color(0x16204A), new Color(0xEEF1FF)); }
    public static Color subtext() { return dn(new Color(0x6A7396), new Color(0x9AA6D6)); }
    public static Color hairline() { return dn(new Color(0, 0, 30, 22), new Color(255, 255, 255, 26)); }

    public static void centerText(Graphics2D g, String s, double cx, double cy) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(s, (float) (cx - fm.stringWidth(s) / 2.0), (float) (cy + (fm.getAscent() - fm.getDescent()) / 2.0));
    }

    /** Draw text with extra letter spacing. Returns width. */
    public static float spaced(Graphics2D g, String s, float x, float y, float spacing) {
        FontMetrics fm = g.getFontMetrics();
        float cx = x;
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            g.drawString(ch, cx, y);
            cx += fm.stringWidth(ch) + spacing;
        }
        return cx - x - spacing;
    }

    public static float spacedWidth(Graphics2D g, String s, float spacing) {
        FontMetrics fm = g.getFontMetrics();
        float w = 0;
        for (int i = 0; i < s.length(); i++) w += fm.stringWidth(String.valueOf(s.charAt(i))) + spacing;
        return w - spacing;
    }

    /** Trims text with "…" to fit width. */
    public static String fit(Graphics2D g, String s, double maxW) {
        FontMetrics fm = g.getFontMetrics();
        if (fm.stringWidth(s) <= maxW) return s;
        String e = "\u2026";
        for (int i = s.length() - 1; i > 0; i--) {
            String t = s.substring(0, i) + e;
            if (fm.stringWidth(t) <= maxW) return t;
        }
        return e;
    }

    /* ---------------------------------------------------------- logo */
    private static BufferedImage logo;

    public static BufferedImage logo() {
        if (logo != null) return logo;
        try {
            InputStream in = Theme.class.getResourceAsStream("/campusnav/assets/logo.png");
            if (in != null) logo = ImageIO.read(in);
            if (logo == null) {
                File f = new File("logo.png");
                if (f.exists()) logo = ImageIO.read(f);
            }
        } catch (Exception ignored) { }
        if (logo == null) { // drawn fallback so the app never crashes without the file
            logo = new BufferedImage(256, 256, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = logo.createGraphics();
            hq(g);
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(0, 0, 255, 255));
            g.setColor(NAVY);
            g.setStroke(new BasicStroke(14));
            g.draw(new Ellipse2D.Double(10, 10, 235, 235));
            g.setFont(display(64));
            centerText(g, "HITMS", 128, 128);
            g.dispose();
        }
        return logo;
    }

    public static void drawLogo(Graphics2D g, double cx, double cy, double r) {
        g.drawImage(logo(), (int) Math.round(cx - r), (int) Math.round(cy - r), (int) Math.round(r * 2), (int) Math.round(r * 2), null);
    }
}
