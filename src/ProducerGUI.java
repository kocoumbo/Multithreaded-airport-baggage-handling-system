import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.*;

public class ProducerGUI extends JFrame {
    public ProducerGUI(Controller controller, LogPanel log, Runnable onNewRun) {
        super("Producer - Check-in Counters");

        JSpinner count = new JSpinner(new SpinnerNumberModel(Config.PRODUCERS, 1, 20, 1));
        JRadioButton audit = new JRadioButton("Audit", true);
        JRadioButton continuous = new JRadioButton("Continuous");
        ButtonGroup modes = new ButtonGroup();   // only one can be selected
        modes.add(audit);
        modes.add(continuous);
        JButton start = new JButton("Start");
        JButton stop = new JButton("Stop");

        start.addActionListener(e -> {
            if (controller.startProducers((Integer) count.getValue(), audit.isSelected())) {
                onNewRun.run();
            }
        });
        stop.addActionListener(e -> controller.stopProducers());

        JPanel top = new JPanel(new GridLayout(0, 2, 8, 8));
        top.add(new JLabel("Producers:"));
        top.add(count);
        top.add(audit);
        top.add(continuous);
        top.add(start);
        top.add(stop);

        JProgressBar bar = new JProgressBar(0, Config.BUFFER_CAPACITY);
        bar.setStringPainted(true);

        add(top, BorderLayout.NORTH);
        add(log, BorderLayout.CENTER);
        add(bar, BorderLayout.SOUTH);

        // Refresh the bar and buttons 10 times a second
        new Timer(100, e -> {
            int size = controller.beltSize();
            bar.setValue(size);
            bar.setString("Belt: " + size + " / " + Config.BUFFER_CAPACITY);
            start.setEnabled(!controller.producersRunning());
            stop.setEnabled(controller.producersRunning());
        }).start();

        setSize(800, 600);
    }
}