import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public class Controller {
    private final Path incoming = Path.of("incoming");
    private final Path processed = Path.of("processed");
    private final Path summaryFile = Path.of("summary.txt");

    private final BoundedBuffer belt =
            new BoundedBuffer(Config.BUFFER_CAPACITY, Config.NORMAL_FIRST);
    private final Statistics stats = new Statistics();

    private final Consumer<String> producerLog;
    private final Consumer<String> consumerLog;
    private final Consumer<List<Bag>> showBags;

    private FileNumbers numbers;
    private int activeProducers = 0;
    private int activeConsumers = 0;
    private boolean audit = false;
    private boolean auditFinished = false;
    private Runnable onClosed;          // not null while closing

    public Controller(Consumer<String> producerLog, Consumer<String> consumerLog,
                      Consumer<List<Bag>> showBags) {
        this.producerLog = producerLog;
        this.consumerLog = consumerLog;
        this.showBags = showBags;
    }

    // Returns true if producers were started
    public synchronized boolean startProducers(int count, boolean auditMode) {
        if (onClosed != null || activeProducers > 0 || count < 1) {
            return false;
        }
        if (!belt.isIdle()) {
            producerLog.accept("Previous run not finished: let consumers empty the belt");
            return false;
        }
        try {
            clearFolder(incoming);
            clearFolder(processed);
            Files.deleteIfExists(summaryFile);
        } catch (IOException e) {
            producerLog.accept("Could not clear folders: " + e);
            return false;
        }
        belt.reset();
        stats.reset();
        audit = auditMode;
        auditFinished = false;
        numbers = new FileNumbers(auditMode ? Config.AUDIT_FILES : Integer.MAX_VALUE - 1);

        ExecutorService pool = Executors.newFixedThreadPool(count);
        for (int i = 1; i <= count; i++) {
            ProducerTask task = new ProducerTask(i, numbers, belt, incoming, producerLog);
            activeProducers++;
            pool.execute(() -> {
                task.run();
                producerExited();
            });
        }
        pool.shutdown();   // no new jobs; threads end when the jobs end
        return true;
    }

    public synchronized boolean startConsumers(int count) {
        if (activeConsumers > 0 || count < 1) {
            return false;
        }
        try {
            Files.createDirectories(processed);
        } catch (IOException e) {
            consumerLog.accept("Could not create folder: " + e);
            return false;
        }
        belt.allowConsumers();
        if (activeProducers == 0 && belt.isIdle() && onClosed == null) {
            belt.reopen();   // wait for the next run
        }
        ExecutorService pool = Executors.newFixedThreadPool(count);
        for (int i = 1; i <= count; i++) {
            ConsumerTask task = new ConsumerTask(i, belt, processed, stats,
                    consumerLog, showBags);
            activeConsumers++;
            pool.execute(() -> {
                task.run();
                consumerExited();
            });
        }
        pool.shutdown();
        return true;
    }

    public synchronized void stopProducers() {
        if (activeProducers > 0) {
            numbers.stop();
            belt.stopProducers();
        }
    }

    public synchronized void stopConsumers() {
        belt.stopConsumers();
    }

    // Never blocks: action runs when every thread has finished
    public synchronized void close(Runnable action) {
        if (onClosed != null) {
            return;
        }
        onClosed = action;
        stopProducers();
        continueClosing();
    }

    private synchronized void producerExited() {
        activeProducers--;
        if (activeProducers == 0 && audit && numbers.completed()) {
            belt.finishInput();   // consumers empty the belt, then exit
        }
        continueClosing();
    }

    private synchronized void consumerExited() {
        activeConsumers--;
        if (activeConsumers == 0 && activeProducers == 0 && audit && !auditFinished
                && numbers != null && numbers.completed() && belt.isIdle()) {
            finishAudit();
        }
        continueClosing();
    }

    private void finishAudit() {
        try {
            stats.writeSummary(summaryFile);
            auditFinished = true;
            consumerLog.accept("Audit finished, summary.txt written");
        } catch (IOException e) {
            consumerLog.accept("Could not write summary.txt: " + e);
        }
    }

    private void continueClosing() {
        if (onClosed == null || activeProducers > 0) {
            return;
        }
        belt.finishInput();
        if (activeConsumers > 0) {
            return;
        }
        if (belt.size() > 0 && startConsumers(Config.CONSUMERS)) {
            return;
        }
        onClosed.run();
    }

    private void clearFolder(Path folder) throws IOException {
        Files.createDirectories(folder);
        try (DirectoryStream<Path> files = Files.newDirectoryStream(folder)) {
            for (Path file : files) {
                Files.delete(file);
            }
        }
    }

    public synchronized boolean producersRunning() { return activeProducers > 0; }
    public synchronized boolean consumersRunning() { return activeConsumers > 0; }
    public Statistics getStats() { return stats; }
    public int beltSize() { return belt.size(); }
    public synchronized boolean isAuditFinished() { return auditFinished; }
}