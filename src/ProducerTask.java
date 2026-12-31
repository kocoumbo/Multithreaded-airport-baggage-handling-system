import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;

public class ProducerTask implements Runnable {
    private final String name;
    private final FileNumbers numbers;
    private final BoundedBuffer belt;
    private final Path incoming;
    private final Consumer<String> log;

    public ProducerTask(int id, FileNumbers numbers, BoundedBuffer belt,
                        Path incoming, Consumer<String> log) {
        this.name = "Producer " + id;
        this.numbers = numbers;
        this.belt = belt;
        this.incoming = incoming;
        this.log = log;
    }

    @Override
    public void run() {
        try {
            int number;
            while ((number = numbers.next()) != -1) {
                produce(number);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        log.accept(name + " exits");
    }

    private void produce(int number) throws InterruptedException {
        // Try the same number up to 3 times, so it is not skipped
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                Path file = ManifestGenerator.generate(number, incoming);
                boolean priority = Files.readAllLines(file).get(0).equals("PRIORITY");
                log.accept(name + " created " + file.getFileName());
                Thread.sleep(100);   // simulated work, no lock held

                if (!belt.put(file, priority, name, log)) {
                    Files.deleteIfExists(file);
                    log.accept(name + " deleted unqueued " + file.getFileName());
                }
                return;
            } catch (IOException e) {
                log.accept(name + " file error on number " + number + ": " + e);
            }
        }
        log.accept(name + " gave up on number " + number);
    }
}