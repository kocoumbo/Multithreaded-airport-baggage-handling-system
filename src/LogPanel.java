import java.awt.BorderLayout;
import javax.swing.*;

public class LogPanel extends JPanel {
    private final JTextArea area = new JTextArea(12, 45);

    public LogPanel() {
        super(new BorderLayout());
        area.setEditable(false);
        JButton clear = new JButton("Clear Log");
        clear.addActionListener(e -> area.setText(""));
        add(new JScrollPane(area), BorderLayout.CENTER);
        add(clear, BorderLayout.SOUTH);
    }

    // Safe to call from any thread
    public void log(String message) {
        SwingUtilities.invokeLater(() -> {
            area.append(message + "\n");
            area.setCaretPosition(area.getDocument().getLength());
        });
    }
}