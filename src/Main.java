import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.*;
import javax.swing.plaf.FontUIResource;

public class Main {
    private static ConsumerGUI consumerGUI;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(Main::createWindows);
    }

    private static final int FONT_SIZE = 28;   // bigger number = bigger text

    private static void enlargeFonts() {
        for (Object key : UIManager.getLookAndFeelDefaults().keySet().toArray()) {
            if (key.toString().endsWith(".font")) {
                Font old = UIManager.getFont(key);
                if (old != null) {
                    UIManager.put(key, new FontUIResource(old.deriveFont((float) FONT_SIZE)));
                }
            }
        }
    }

    private static void createWindows() {
        enlargeFonts();   // must run before any component is created
        LogPanel producerLog = new LogPanel();
        LogPanel consumerLog = new LogPanel();
        Controller controller = new Controller(producerLog::log, consumerLog::log,
                bags -> consumerGUI.addBags(bags));

        consumerGUI = new ConsumerGUI(controller, consumerLog);
        ProducerGUI producerGUI =
                new ProducerGUI(controller, producerLog, consumerGUI::clearTable);

        String started = "System started by Student " + Config.STUDENT_NAME
                + " (ID: " + Config.STUDENT_ID + ")";
        producerLog.log(started);
        consumerLog.log(started);

        WindowAdapter closer = new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                controller.close(() -> System.exit(0));
            }
        };
        for (JFrame frame : new JFrame[] {producerGUI, consumerGUI}) {
            frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            frame.addWindowListener(closer);
        }
        // Each window takes half of the screen
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getMaximumWindowBounds();
        int half = screen.width / 2;
        producerGUI.setBounds(screen.x, screen.y, half, screen.height);
        consumerGUI.setBounds(screen.x + half, screen.y, half, screen.height);
        producerGUI.setVisible(true);
        consumerGUI.setVisible(true);
    }
}