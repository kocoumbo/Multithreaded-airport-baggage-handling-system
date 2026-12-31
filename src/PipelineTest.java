import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class PipelineTest {
    public static void main(String[] args) throws IOException, InterruptedException {
        Path incoming = Files.createDirectories(Path.of("incoming"));
        Path processed = Files.createDirectories(Path.of("processed"));

        BoundedBuffer belt = new BoundedBuffer(Config.BUFFER_CAPACITY, Config.NORMAL_FIRST);
        FileNumbers numbers = new FileNumbers(Config.AUDIT_FILES);
        Statistics stats = new Statistics();

        ExecutorService producers = Executors.newFixedThreadPool(Config.PRODUCERS);
        ExecutorService consumers = Executors.newFixedThreadPool(Config.CONSUMERS);

        for (int i = 1; i <= Config.CONSUMERS; i++) {
            consumers.execute(new ConsumerTask(i, belt, processed, stats,
                    System.out::println, bags -> { }));
        }
        for (int i = 1; i <= Config.PRODUCERS; i++) {
            producers.execute(new ProducerTask(i, numbers, belt, incoming,
                    System.out::println));
        }

        producers.shutdown();
        producers.awaitTermination(1, TimeUnit.MINUTES);
        belt.finishInput();   // consumers empty the belt, then exit
        consumers.shutdown();
        consumers.awaitTermination(1, TimeUnit.MINUTES);

        System.out.print(stats.summary());
        stats.writeSummary(Path.of("summary.txt"));
        System.out.println("Verify code: " + stats.verifyCode());
    }
}