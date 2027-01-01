package campusnav;
import javax.swing.*;
public class Main {
    public static void main(String[] args) {
        System.setProperty("sun.java2d.opengl", "false");
        System.setProperty("awt.useSystemAAFontSettings", "on");
        SwingUtilities.invokeLater(() -> {
            App app = new App();
            app.setVisible(true);
            app.showIntro();
        });
    }
}
