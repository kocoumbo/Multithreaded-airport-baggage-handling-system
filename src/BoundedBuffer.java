import java.nio.file.Path;
import java.util.LinkedList;
import java.util.function.Consumer;

public class BoundedBuffer {
    private final LinkedList<Path> priorityFiles = new LinkedList<>();
    private final LinkedList<Path> normalFiles = new LinkedList<>();
    private final int capacity;
    private final boolean normalFirst;

    private boolean stopProducers = false;
    private boolean stopConsumers = false;
    private boolean noMoreFiles = false;
    private int inProcess = 0;   // taken by a consumer, not finished yet

    public BoundedBuffer(int capacity, boolean normalFirst) {
        this.capacity = capacity;
        this.normalFirst = normalFirst;
    }

    public synchronized int size() {
        return priorityFiles.size() + normalFiles.size();
    }

    // Returns false if the producer was told to stop while the belt was full
    public synchronized boolean put(Path file, boolean priority, String who,
                                    Consumer<String> log) throws InterruptedException {
        while (size() == capacity) {
            if (stopProducers) {
                return false;
            }
            log.accept(who + " waiting: belt full (" + size() + "/" + capacity + ")");
            wait();
        }
        if (priority) {
            priorityFiles.add(file);
        } else {
            normalFiles.add(file);
        }
        log.accept(who + " added " + file.getFileName()
                + " (" + size() + "/" + capacity + ")");
        notifyAll();
        return true;
    }

    // Returns null when the consumer should exit
    public synchronized Path take(String who, Consumer<String> log)
            throws InterruptedException {
        while (!stopConsumers && size() == 0 && !noMoreFiles) {
            log.accept(who + " waiting: belt empty");
            wait();
        }
        if (stopConsumers || size() == 0) {
            return null;
        }
        LinkedList<Path> first = normalFirst ? normalFiles : priorityFiles;
        LinkedList<Path> second = normalFirst ? priorityFiles : normalFiles;
        Path file = first.isEmpty() ? second.removeFirst() : first.removeFirst();
        log.accept(who + " took " + file.getFileName()
                + " (" + size() + "/" + capacity + ")");
        inProcess++;
        notifyAll();
        return file;
    }

    public synchronized void done() {
        inProcess--;
    }

    public synchronized boolean isIdle() {
        return size() == 0 && inProcess == 0;
    }

    public synchronized void reopen() {
        noMoreFiles = false;
    }

    public synchronized void stopProducers() {
        stopProducers = true;
        notifyAll();
    }

    public synchronized void stopConsumers() {
        stopConsumers = true;
        notifyAll();
    }

    // Called when all producers have finished
    public synchronized void finishInput() {
        noMoreFiles = true;
        notifyAll();
    }

    public synchronized void allowConsumers() {
        stopConsumers = false;
    }

    // Called when a new run begins
    public synchronized void reset() {
        priorityFiles.clear();
        normalFiles.clear();
        stopProducers = false;
        noMoreFiles = false;
        notifyAll();
    }
}