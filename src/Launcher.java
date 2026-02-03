import javax.swing.JFrame;

public class Launcher {
    public static void main(String[] args) {
        JFrame f = new JFrame("psylight 2.90 1997-2026");
        psylight applet = new psylight();

        // Add the applet to the window
        f.add(applet);

        // Set window size — this replaces the <applet width="" height="">
        // You can change these values to match the original HTML dimensions.
        f.setSize(400, 100);

        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        f.setVisible(true);

        // Initialize and start the original applet lifecycle
        applet.init();
        applet.start();
    }
}