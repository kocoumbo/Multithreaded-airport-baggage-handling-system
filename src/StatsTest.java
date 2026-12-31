import java.io.IOException;
import java.nio.file.Path;

public class StatsTest {
    public static void main(String[] args) throws InterruptedException, IOException {
        Statistics stats = new Statistics();
        Thread[] threads = new Thread[4];

        for (int t = 0; t < threads.length; t++) {
            threads[t] = new Thread(() -> {
                for (int i = 0; i < 1000; i++) {
                    stats.addFile(10, 184);
                }
            });
            threads[t].start();
        }
        for (Thread thread : threads) {
            thread.join();
        }

        System.out.print(stats.summary());
        stats.writeSummary(Path.of("summary.txt"));
    }
}