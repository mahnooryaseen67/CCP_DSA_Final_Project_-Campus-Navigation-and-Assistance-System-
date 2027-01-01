package campusnav.ui;

import campusnav.Anim;
import campusnav.Icons;
import campusnav.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;

/** Text input with a floating label, icon and an underline that grows from the centre on focus. */
public class GlassField extends JPanel {

    public final JTextField field;
    private final String label, icon;
    private final boolean password;
    private boolean reveal, error;
    private final Anim focus = new Anim(0, 12), lift = new Anim(0, 14), err = new Anim(0, 10);

    public GlassField(String label, String icon, boolean password) {
        super(null);
        this.label = label;
        this.icon = icon;
        this.password = password;
        setOpaque(false);
        field = password ? new JPasswordField() : new JTextField();
        field.setOpaque(false);
        field.setBorder(BorderFactory.createEmptyBorder());
        field.setFont(Theme.font(Font.PLAIN, 15f));
        field.setCaretColor(Theme.GOLD);
        field.setSelectionColor(Theme.alpha(Theme.GOLD, 120));
        if (password) ((JPasswordField) field).setEchoChar('\u2022');
        add(field);
        field.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { setError(false); }
        });
        MouseAdapter m = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) {
                if (password && e.getX() > getWidth() - 44) {
                    reveal = !reveal;
                    ((JPasswordField) field).setEchoChar(reveal ? (char) 0 : '\u2022');
                }
                field.requestFocusInWindow();
            }
        };
        addMouseListener(m);
        setCursor(Cursor.getPredefinedCursor(Cursor.TEXT_CURSOR));
    }

    public String getText() {
        return password ? new String(((JPasswordField) field).getPassword()) : field.getText();
    }

    public void setText(String s) { field.setText(s); }

    public void setError(boolean e) { error = e; }

    @Override
    public void doLayout() {
        int right = password ? 46 : 14;
        field.setBounds(46, 22, getWidth() - 46 - right, 28);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.hq(g);
        int w = getWidth(), h = getHeight();
        boolean f = field.isFocusOwner();
        focus.to(f ? 1 : 0);
        lift.to(f || !getText().isEmpty() ? 1 : 0);
        err.to(error ? 1 : 0);
        float fv = focus.get(), lv = lift.get(), ev = err.get();

        Color txt = Theme.text();
        if (!field.getForeground().equals(txt)) field.setForeground(txt);

        RoundRectangle2D bg = new RoundRectangle2D.Double(0, 0, w, h, 16, 16);
        g.setColor(Theme.dn(new Color(20, 32, 90, (int) (10 + 10 * fv)), new Color(255, 255, 255, (int) (10 + 10 * fv))));
        g.fill(bg);

        Color accent = Theme.lerp(Theme.GOLD, Theme.RED, ev);
        Icons.paint(g, icon, 24, h / 2.0, 20, Theme.lerp(Theme.subtext(), accent, Math.max(fv, ev)));

        // floating label
        float size = 15f - 4f * lv;
        g.setFont(Theme.font(lv > 0.5f ? Font.BOLD : Font.PLAIN, size));
        double ly = (h / 2.0 + 5) - lv * 15;
        g.setColor(Theme.lerp(Theme.subtext(), accent, Math.max(fv * lv, ev)));
        g.drawString(label, 46, (float) ly);

        // underline
        g.setStroke(new BasicStroke(1.2f));
        g.setColor(Theme.hairline());
        g.draw(new Line2D.Double(14, h - 1.5, w - 14, h - 1.5));
        double half = (w - 28) / 2.0 * Math.max(fv, ev);
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(accent);
        if (half > 0.5) g.draw(new Line2D.Double(w / 2.0 - half, h - 1.5, w / 2.0 + half, h - 1.5));

        if (password) Icons.paint(g, reveal ? "eyeoff" : "eye", w - 24, h / 2.0, 18, Theme.subtext());
        g.dispose();
    }
}
