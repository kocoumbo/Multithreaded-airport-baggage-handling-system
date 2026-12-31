import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class ConsumerGUI extends JFrame {
    private final DefaultTableModel table = new DefaultTableModel(
            new String[] {"Bag ID", "Destination", "Weight (kg)"}, 0);

    public ConsumerGUI(Controller controller, LogPanel log) {
        super("Consumer - Sorting Stations");

        JSpinner count = new JSpinner(new SpinnerNumberModel(Config.CONSUMERS, 1, 20, 1));
        JButton start = new JButton("Start");
        JButton stop = new JButton("Stop");
        JButton verify = new JButton("Verify");
        JTextArea statsArea = new JTextArea(3, 30);
        statsArea.setEditable(false);

        start.addActionListener(e -> controller.startConsumers((Integer) count.getValue()));
        stop.addActionListener(e -> controller.stopConsumers());
        verify.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "Verification code: " + controller.getStats().verifyCode()));

        JPanel top = new JPanel(new GridLayout(0, 2, 8, 8));
        top.add(new JLabel("Consumers:"));
        top.add(count);
        top.add(start);
        top.add(stop);
        top.add(verify);

        JPanel middle = new JPanel(new GridLayout(2, 1));
        JTable bagTable = new JTable(table);
        bagTable.setRowHeight(40);   // room for the bigger text
        middle.add(new JScrollPane(bagTable));
        middle.add(log);

        add(top, BorderLayout.NORTH);
        add(middle, BorderLayout.CENTER);
        add(statsArea, BorderLayout.SOUTH);

        new Timer(100, e -> {
            statsArea.setText(controller.getStats().summary());
            start.setEnabled(!controller.consumersRunning());
            stop.setEnabled(controller.consumersRunning());
            verify.setEnabled(controller.isAuditFinished());
        }).start();

        setSize(800, 700);
    }

    // Safe to call from any thread
    public void addBags(List<Bag> bags) {
        SwingUtilities.invokeLater(() -> {
            for (Bag bag : bags) {
                table.addRow(new Object[] {bag.id(), bag.destination(), bag.weight()});
            }
        });
    }

    public void clearTable() {
        // queued, so it stays in order with addBags
        SwingUtilities.invokeLater(() -> table.setRowCount(0));
    }
}