import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class ErrorTest {
    public static void main(String[] args) throws IOException, InterruptedException {
        // Separate folder, so your real files are not touched
        Path folder = Files.createDirectories(Path.of("errortest"));
        Path processed = Files.createDirectories(folder.resolve("processed"));

        Path badLines = folder.resolve("bad_lines.txt");
        Files.write(badLines, List.of("NORMAL", "F01-B01, IST, 18.4",
                "hello", "F01-B03, ESB, heavy", "F01-B04, AYT, 7.0"));

        Path empty = folder.resolve("empty.txt");
        Files.write(empty, new byte[0]);

        Path unreadable = folder.resolve("unreadable.txt");
        Files.write(unreadable, new byte[] {(byte) 0xFF, (byte) 0xFE});

        Path missing = folder.resolve("missing.txt");   // never created

        BoundedBuffer belt = new BoundedBuffer(10, true);
        Statistics stats = new Statistics();
        for (Path file : List.of(missing, unreadable, empty, badLines)) {
            belt.put(file, false, "Test", System.out::println);
        }
        belt.finishInput();

        // Run the consumer directly in this thread
        new ConsumerTask(1, belt, processed, stats, System.out::println, bags -> { }).run();
        System.out.print(stats.summary());

        // Write error: use a FILE where a folder is expected
        FileNumbers numbers = new FileNumbers(1);
        new ProducerTask(1, numbers, new BoundedBuffer(10, true), badLines.resolveSibling("empty.txt"),
                System.out::println).run();
    }
}