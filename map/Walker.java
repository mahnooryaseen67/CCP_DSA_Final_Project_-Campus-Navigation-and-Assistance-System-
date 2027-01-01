package campusnav.map;

import campusnav.Theme;

import java.awt.*;
import java.awt.geom.*;

/** The little student who walks (or runs, in emergencies) along the route. Drawn in screen space. */
public final class Walker {

    private Walker() {}

    /**
     * @param x,y    feet position on screen
     * @param k      size factor
     * @param phase  walk cycle (radians)
     * @param moving false = idle
     * @param left   facing left
     * @param night  0..1
     * @param run    running pose
     */
    public static void paint(Graphics2D g0, double x, double y, double k, double phase, boolean moving,
                             boolean left, float night, boolean run, double time) {
        Graphics2D g = (Graphics2D) g0.create();
        g.translate(x, y);

        // light around the student at night
        if (night > 0.02) {
            float r = (float) (70 * k);
            g.setPaint(new RadialGradientPaint(new Point2D.Double(0, -6 * k), r, new float[]{0f, 1f},
                    new Color[]{new Color(255, 225, 140, (int) (95 * night)), new Color(255, 225, 140, 0)}));
            g.fill(new Ellipse2D.Double(-r, -6 * k - r, r * 2, r * 2));
        }
        // shadow
        g.setColor(new Color(0, 0, 0, 70));
        g.fill(new Ellipse2D.Double(-13 * k, -4 * k, 26 * k, 8 * k));

        g.scale(k, k);
        if (left) g.scale(-1, 1);

        double swing = moving ? Math.sin(phase) * (run ? 0.85 : 0.55) : 0;
        double bob = moving ? -Math.abs(Math.sin(phase)) * (run ? 2.4 : 1.4) : Math.sin(time * 2.2) * 0.6;
        double lean = run ? 0.18 : (moving ? 0.06 : 0);
        g.translate(0, bob);

        Color pants = new Color(0x1F2A5C), shoe = new Color(0x111111), skin = new Color(0xE7B28A);
        Color jacket = Theme.GOLD, bag = Theme.NAVY;
        BasicStroke leg = new BasicStroke(4.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
        BasicStroke arm = new BasicStroke(3.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

        double hipY = -14;
        // back leg
        drawLeg(g, hipY, -swing, pants.darker(), shoe, leg, run);
        // back arm
        g.setStroke(arm);
        g.setColor(jacket.darker());
        double sx = 1 + lean * 10, sy = -27;
        g.draw(new Line2D.Double(sx, sy, sx + Math.sin(swing) * 9, sy + Math.cos(swing) * 9));
        // backpack
        g.rotate(lean, 0, hipY);
        g.setColor(bag);
        g.fill(new RoundRectangle2D.Double(-10, -31, 7, 14, 4, 4));
        // body
        g.setColor(jacket);
        g.fill(new RoundRectangle2D.Double(-5, -32, 11, 19, 6, 6));
        g.setColor(new Color(255, 255, 255, 90));
        g.fill(new RoundRectangle2D.Double(2, -30, 2.5, 14, 2, 2));
        // head
        g.setColor(skin);
        g.fill(new Ellipse2D.Double(-5, -45, 12, 12));
        g.setColor(new Color(0x2A1C14));
        g.fill(new Arc2D.Double(-6, -46.5, 14, 11, 20, 200, Arc2D.CHORD));
        g.setColor(Color.BLACK);
        g.fill(new Ellipse2D.Double(3.2, -40.5, 1.8, 1.8));
        g.rotate(-lean, 0, hipY);
        // front leg + arm
        drawLeg(g, hipY, swing, pants, shoe, leg, run);
        g.setStroke(arm);
        g.setColor(jacket);
        g.draw(new Line2D.Double(sx, sy, sx - Math.sin(swing) * 9, sy + Math.cos(swing) * 9));
        g.setColor(skin);
        g.fill(new Ellipse2D.Double(sx - Math.sin(swing) * 10 - 1.8, sy + Math.cos(swing) * 10 - 1.8, 3.6, 3.6));
        g.dispose();
    }

    private static void drawLeg(Graphics2D g, double hipY, double a, Color pants, Color shoe, BasicStroke st, boolean run) {
        double len = 14;
        double kneeBend = run ? Math.max(0, -a) * 0.9 : Math.max(0, -a) * 0.5;
        double kx = Math.sin(a) * len * 0.5, ky = hipY + Math.cos(a) * len * 0.5;
        double fx = kx + Math.sin(a - kneeBend) * len * 0.5, fy = ky + Math.cos(a - kneeBend) * len * 0.5;
        g.setStroke(st);
        g.setColor(pants);
        g.draw(new Line2D.Double(0, hipY, kx, ky));
        g.draw(new Line2D.Double(kx, ky, fx, fy));
        g.setColor(shoe);
        g.fill(new RoundRectangle2D.Double(fx - 2, fy - 2, 7, 4, 3, 3));
    }
}
