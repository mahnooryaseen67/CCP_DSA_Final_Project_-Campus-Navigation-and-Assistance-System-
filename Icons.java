package campusnav;

import java.awt.*;
import java.awt.geom.*;

/** Vector icons drawn with Java2D (no image files needed). */
public final class Icons {

    private Icons() {}

    public static void paint(Graphics2D g0, String name, double cx, double cy, double size, Color c) {
        Graphics2D g = (Graphics2D) g0.create();
        g.translate(cx, cy);
        double k = size / 24.0;
        g.scale(k, k);
        g.setColor(c);
        g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (name) {
            case "search":
                g.draw(new Ellipse2D.Double(-8, -8, 13, 13));
                g.draw(new Line2D.Double(3.5, 3.5, 9, 9));
                break;
            case "compass": {
                g.draw(new Ellipse2D.Double(-10, -10, 20, 20));
                Path2D p = new Path2D.Double();
                p.moveTo(0, -7); p.lineTo(3, 0); p.lineTo(0, 7); p.lineTo(-3, 0); p.closePath();
                g.fill(p);
                break;
            }
            case "go": {
                Path2D p = new Path2D.Double();
                p.moveTo(-8, 9); p.lineTo(0, -10); p.lineTo(8, 9); p.lineTo(0, 4); p.closePath();
                g.fill(p);
                break;
            }
            case "network":
                g.draw(new Line2D.Double(0, -7, -7, 6));
                g.draw(new Line2D.Double(0, -7, 7, 6));
                g.draw(new Line2D.Double(-7, 6, 7, 6));
                g.fill(new Ellipse2D.Double(-3.5, -10.5, 7, 7));
                g.fill(new Ellipse2D.Double(-10.5, 2.5, 7, 7));
                g.fill(new Ellipse2D.Double(3.5, 2.5, 7, 7));
                break;
            case "barrier":
                g.draw(new RoundRectangle2D.Double(-10, -6, 20, 8, 3, 3));
                g.draw(new Line2D.Double(-6, 2, -6, 9));
                g.draw(new Line2D.Double(6, 2, 6, 9));
                g.draw(new Line2D.Double(-4, -6, -8, 2));
                g.draw(new Line2D.Double(3, -6, -1, 2));
                g.draw(new Line2D.Double(10, -6, 6, 2));
                break;
            case "siren": {
                Path2D p = new Path2D.Double();
                p.moveTo(-7, 6); p.lineTo(-7, -1); p.curveTo(-7, -9, 7, -9, 7, -1); p.lineTo(7, 6); p.closePath();
                g.draw(p);
                g.draw(new Line2D.Double(-10, 9, 10, 9));
                g.draw(new Line2D.Double(0, -12, 0, -10));
                g.draw(new Line2D.Double(-10, -8, -8.5, -6.5));
                g.draw(new Line2D.Double(10, -8, 8.5, -6.5));
                break;
            }
            case "headset":
                g.draw(new Arc2D.Double(-9, -10, 18, 18, 0, 180, Arc2D.OPEN));
                g.fill(new RoundRectangle2D.Double(-11, -1, 6, 9, 3, 3));
                g.fill(new RoundRectangle2D.Double(5, -1, 6, 9, 3, 3));
                g.draw(new Arc2D.Double(-4, 2, 13, 9, 270, 90, Arc2D.OPEN));
                break;
            case "clock":
                g.draw(new Ellipse2D.Double(-10, -10, 20, 20));
                g.draw(new Line2D.Double(0, 0, 0, -6));
                g.draw(new Line2D.Double(0, 0, 4.5, 3));
                break;
            case "sun":
                g.draw(new Ellipse2D.Double(-5, -5, 10, 10));
                for (int i = 0; i < 8; i++) {
                    double a = i * Math.PI / 4;
                    g.draw(new Line2D.Double(Math.cos(a) * 8, Math.sin(a) * 8, Math.cos(a) * 11, Math.sin(a) * 11));
                }
                break;
            case "moon": {
                Area m = new Area(new Ellipse2D.Double(-9, -9, 18, 18));
                m.subtract(new Area(new Ellipse2D.Double(-3, -13, 17, 17)));
                g.fill(m);
                break;
            }
            case "plus":
                g.draw(new Line2D.Double(-7, 0, 7, 0));
                g.draw(new Line2D.Double(0, -7, 0, 7));
                break;
            case "minus":
                g.draw(new Line2D.Double(-7, 0, 7, 0));
                break;
            case "expand":
                g.draw(new Line2D.Double(-9, -4, -9, -9)); g.draw(new Line2D.Double(-9, -9, -4, -9));
                g.draw(new Line2D.Double(9, -4, 9, -9)); g.draw(new Line2D.Double(9, -9, 4, -9));
                g.draw(new Line2D.Double(-9, 4, -9, 9)); g.draw(new Line2D.Double(-9, 9, -4, 9));
                g.draw(new Line2D.Double(9, 4, 9, 9)); g.draw(new Line2D.Double(9, 9, 4, 9));
                break;
            case "target":
                g.draw(new Ellipse2D.Double(-7, -7, 14, 14));
                g.fill(new Ellipse2D.Double(-2.5, -2.5, 5, 5));
                g.draw(new Line2D.Double(0, -11, 0, -8)); g.draw(new Line2D.Double(0, 8, 0, 11));
                g.draw(new Line2D.Double(-11, 0, -8, 0)); g.draw(new Line2D.Double(8, 0, 11, 0));
                break;
            case "swap":
                g.draw(new Line2D.Double(-8, -4, 7, -4)); g.draw(new Line2D.Double(3, -8, 7, -4)); g.draw(new Line2D.Double(3, 0, 7, -4));
                g.draw(new Line2D.Double(8, 4, -7, 4)); g.draw(new Line2D.Double(-3, 0, -7, 4)); g.draw(new Line2D.Double(-3, 8, -7, 4));
                break;
            case "close":
                g.draw(new Line2D.Double(-6, -6, 6, 6));
                g.draw(new Line2D.Double(6, -6, -6, 6));
                break;
            case "user":
                g.draw(new Ellipse2D.Double(-4.5, -10, 9, 9));
                g.draw(new Arc2D.Double(-9, 1, 18, 16, 0, 180, Arc2D.OPEN));
                break;
            case "lock":
                g.draw(new RoundRectangle2D.Double(-8, -2, 16, 12, 4, 4));
                g.draw(new Arc2D.Double(-5, -11, 10, 14, 0, 180, Arc2D.OPEN));
                g.draw(new Line2D.Double(-5, -4, -5, -2)); g.draw(new Line2D.Double(5, -4, 5, -2));
                g.fill(new Ellipse2D.Double(-1.5, 2.5, 3, 3));
                break;
            case "eye":
                g.draw(new Arc2D.Double(-11, -7, 22, 18, 20, 140, Arc2D.OPEN));
                g.draw(new Arc2D.Double(-11, -11, 22, 18, 200, 140, Arc2D.OPEN));
                g.draw(new Ellipse2D.Double(-3, -3, 6, 6));
                break;
            case "eyeoff":
                g.draw(new Arc2D.Double(-11, -7, 22, 18, 20, 140, Arc2D.OPEN));
                g.draw(new Arc2D.Double(-11, -11, 22, 18, 200, 140, Arc2D.OPEN));
                g.draw(new Line2D.Double(-9, -9, 9, 9));
                break;
            case "pin": {
                Path2D p = new Path2D.Double();
                p.moveTo(0, 11); p.curveTo(-4, 5, -8, 1, -8, -3); p.curveTo(-8, -8, -4, -11, 0, -11);
                p.curveTo(4, -11, 8, -8, 8, -3); p.curveTo(8, 1, 4, 5, 0, 11); p.closePath();
                g.draw(p);
                g.fill(new Ellipse2D.Double(-2.5, -5.5, 5, 5));
                break;
            }
            case "flag":
                g.draw(new Line2D.Double(-6, -10, -6, 11));
                Path2D f = new Path2D.Double();
                f.moveTo(-6, -10); f.lineTo(8, -6); f.lineTo(-6, -1); f.closePath();
                g.fill(f);
                break;
            case "walk":
                g.fill(new Ellipse2D.Double(-1, -12, 5, 5));
                g.draw(new Line2D.Double(1, -5, -1, 3));
                g.draw(new Line2D.Double(-1, 3, -5, 10));
                g.draw(new Line2D.Double(-1, 3, 4, 10));
                g.draw(new Line2D.Double(0, -4, -5, 0));
                g.draw(new Line2D.Double(1, -4, 6, -1));
                break;
            case "check":
                g.setStroke(new BasicStroke(2.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Double(-7, 0, -2, 5));
                g.draw(new Line2D.Double(-2, 5, 8, -6));
                break;
            case "arrow":
                g.draw(new Line2D.Double(-8, 0, 8, 0));
                g.draw(new Line2D.Double(3, -5, 8, 0));
                g.draw(new Line2D.Double(3, 5, 8, 0));
                break;
            case "chevron":
                g.draw(new Line2D.Double(-3, -6, 3, 0));
                g.draw(new Line2D.Double(3, 0, -3, 6));
                break;
            case "down":
                g.draw(new Line2D.Double(-5, -2, 0, 3));
                g.draw(new Line2D.Double(0, 3, 5, -2));
                break;
            case "logout":
                g.draw(new Line2D.Double(-2, -9, -9, -9)); g.draw(new Line2D.Double(-9, -9, -9, 9)); g.draw(new Line2D.Double(-9, 9, -2, 9));
                g.draw(new Line2D.Double(-3, 0, 9, 0)); g.draw(new Line2D.Double(5, -4, 9, 0)); g.draw(new Line2D.Double(5, 4, 9, 0));
                break;
            case "trash":
                g.draw(new Line2D.Double(-9, -6, 9, -6));
                g.draw(new RoundRectangle2D.Double(-6, -6, 12, 15, 3, 3));
                g.draw(new Line2D.Double(-3, -9, 3, -9));
                break;
            case "play": {
                Path2D p = new Path2D.Double();
                p.moveTo(-5, -8); p.lineTo(8, 0); p.lineTo(-5, 8); p.closePath();
                g.fill(p);
                break;
            }
            case "stop":
                g.fill(new RoundRectangle2D.Double(-6.5, -6.5, 13, 13, 3, 3));
                break;
            case "next":
                g.draw(new Line2D.Double(-8, 0, 6, 0));
                g.draw(new Line2D.Double(1, -5, 6, 0));
                g.draw(new Line2D.Double(1, 5, 6, 0));
                g.draw(new Line2D.Double(9, -6, 9, 6));
                break;
            case "ticket": {
                Path2D p = new Path2D.Double();
                p.moveTo(-10, -6); p.lineTo(10, -6); p.lineTo(10, -2); p.curveTo(7, -2, 7, 2, 10, 2);
                p.lineTo(10, 6); p.lineTo(-10, 6); p.lineTo(-10, 2); p.curveTo(-7, 2, -7, -2, -10, -2); p.closePath();
                g.draw(p);
                break;
            }
            case "building":
                g.draw(new RoundRectangle2D.Double(-8, -9, 16, 19, 2, 2));
                for (int i = 0; i < 3; i++) {
                    g.fill(new Rectangle2D.Double(-5, -6 + i * 5, 3, 2.5));
                    g.fill(new Rectangle2D.Double(2, -6 + i * 5, 3, 2.5));
                }
                break;
            case "route": {
                Path2D p = new Path2D.Double();
                p.moveTo(-8, 8); p.curveTo(-8, 0, 8, 2, 8, -6);
                g.draw(p);
                g.fill(new Ellipse2D.Double(-11, 5, 6, 6));
                g.fill(new Ellipse2D.Double(5, -10, 6, 6));
                break;
            }
            case "sort":
                g.draw(new Line2D.Double(-9, -6, 1, -6));
                g.draw(new Line2D.Double(-9, 0, -2, 0));
                g.draw(new Line2D.Double(-9, 6, -5, 6));
                g.draw(new Line2D.Double(6, -8, 6, 8)); g.draw(new Line2D.Double(3, 5, 6, 8)); g.draw(new Line2D.Double(9, 5, 6, 8));
                break;
            default:
                g.fill(new Ellipse2D.Double(-5, -5, 10, 10));
        }
        g.dispose();
    }

    /** Small glyph that represents a place category. */
    public static String forCategory(campusnav.ds.Category c) {
        switch (c) {
            case GATE: return "flag";
            case PARKING: return "route";
            case MEDICAL: return "plus";
            case SAFETY: return "siren";
            case PARK: return "sun";
            case SPORTS: return "target";
            case FOOD: return "clock";
            case RELIGIOUS: return "moon";
            case HOSTEL: return "user";
            case SERVICE: return "ticket";
            default: return "building";
        }
    }
}
