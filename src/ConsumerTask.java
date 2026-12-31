import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

public class ConsumerTask implements Runnable {
    private final String name;
    private final BoundedBuffer belt;
    private final Path processed;
    private final Statistics stats;
    private final Consumer<String> log;
    private final Consumer<List<Bag>> showBags;

    public ConsumerTask(int id, BoundedBuffer belt, Path processed, Statistics stats,
                        Consumer<String> log, Consumer<List<Bag>> showBags) {
        this.name = "Consumer " + id;
        this.belt = belt;
        this.processed = processed;
        this.stats = stats;
        this.log = log;
        this.showBags = showBags;
    }

    @Override
    public void run() {
        try {
            Path file;
            while ((file = belt.take(name, log)) != null) {
                try {
                    process(file);
                } finally {
                    belt.done();   // runs even if something goes wrong
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        log.accept(name + " exits");
    }

    private void process(Path file) throws InterruptedException {
        try {
            List<String> lines = Files.readAllLines(file);
            Thread.sleep(200);   // simulated work, no lock held

            if (lines.isEmpty()
                    || !(lines.get(0).equals("PRIORITY") || lines.get(0).equals("NORMAL"))) {
                log.accept(name + " bad first line in " + file.getFileName());
            }

            List<Bag> bags = new ArrayList<>();
            long tenths = 0;
            for (int i = 1; i < lines.size(); i++) {
                Bag bag = parse(lines.get(i));
                if (bag == null) {
                    log.accept(name + " skipped bad line " + (i + 1)
                            + " in " + file.getFileName());
                } else {
                    bags.add(bag);
                    tenths += Math.round(bag.weight() * 10);
                }
            }

            Files.move(file, processed.resolve(file.getFileName()),
                    StandardCopyOption.REPLACE_EXISTING);
            stats.addFile(bags.size(), tenths);
            showBags.accept(bags);
            log.accept(name + " processed " + file.getFileName()
                    + " (" + bags.size() + " bags)");
        } catch (IOException e) {
            log.accept(name + " could not process " + file.getFileName() + ": " + e);
        }
    }

    // Returns null if the line is malformed
    private Bag parse(String line) {
        String[] parts = line.split(",");
        if (parts.length != 3 || parts[0].isBlank() || parts[1].isBlank()) {
            return null;
        }
        try {
            double weight = Double.parseDouble(parts[2].trim());
            if (!Double.isFinite(weight) || weight <= 0) {
                return null;
            }
            return new Bag(parts[0].trim(), parts[1].trim(), weight);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}