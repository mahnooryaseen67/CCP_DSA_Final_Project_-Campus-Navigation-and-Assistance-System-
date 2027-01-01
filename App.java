package campusnav;

import campusnav.screens.IntroScreen;
import campusnav.screens.LoginScreen;
import campusnav.screens.NavigatorScreen;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

/** Main window. Holds one screen at a time and animates between screens (zoom-through fade). */
public class App extends JFrame {

    private final Stage stage = new Stage();

    public App() {
        super("Campus Navigation & Assistance System \u2014 HITMS");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImage(Theme.logo());
        setContentPane(stage);
        Rectangle scr = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setSize(Math.min(1440, scr.width), Math.min(880, scr.height));
        setMinimumSize(new Dimension(1100, 680));
        setLocationRelativeTo(null);
    }

    public void showIntro() { stage.setScreen(new IntroScreen(this)); }
    public void showLogin() { stage.setScreen(new LoginScreen(this)); }
    public void showNavigator(String user) { stage.setScreen(new NavigatorScreen(this, user)); }

    /** Container that paints the transition snapshot above the new screen. */
    private static class Stage extends JPanel {
        private JComponent current;
        private BufferedImage snap;
        private long snapStart;
        private final Timer timer;

        Stage() {
            super(null);
            setBackground(Theme.INK);
            setOpaque(true);
            timer = new Timer(16, e -> {
                repaint();
                if (snap == null) ((Timer) e.getSource()).stop();
            });
        }

        void setScreen(JComponent next) {
            int w = getWidth(), h = getHeight();
            if (current != null && w > 0 && h > 0) {
                snap = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g = snap.createGraphics();
                g.setColor(Theme.INK);
                g.fillRect(0, 0, w, h);
                current.paint(g);
                g.dispose();
                snapStart = System.nanoTime();
                remove(current);
            }
            current = next;
            next.setOpaque(false);
            add(next);
            next.setBounds(0, 0, w, h);
            revalidate();
            repaint();
            timer.start();
        }

        @Override
        public void doLayout() {
            for (Component c : getComponents()) c.setBounds(0, 0, getWidth(), getHeight());
        }

        @Override
        protected void paintChildren(Graphics g0) {
            super.paintChildren(g0);
            if (snap == null) return;
            float p = (System.nanoTime() - snapStart) / 1e9f / 0.65f;
            if (p >= 1f) { snap = null; return; }
            Graphics2D g = (Graphics2D) g0.create();
            Theme.hq(g);
            float e = Theme.easeInOutCubic(p);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 1f - e));
            double s = 1 + 0.12 * e;
            AffineTransform at = new AffineTransform();
            at.translate(getWidth() / 2.0, getHeight() / 2.0);
            at.scale(s, s);
            at.translate(-getWidth() / 2.0, -getHeight() / 2.0);
            g.drawImage(snap, at, null);
            g.dispose();
        }
    }
}
