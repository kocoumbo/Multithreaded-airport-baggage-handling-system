public class FileNumbers {
    private int nextNumber = 1;
    private final int limit;          // 50 in audit mode
    private boolean stopped = false;

    public FileNumbers(int limit) {
        this.limit = limit;
    }

    // Returns -1 when there is no more work
    public synchronized int next() {
        if (stopped || nextNumber > limit) {
            return -1;
        }
        return nextNumber++;
    }

    // True only if every number was handed out and nobody pressed Stop
    public synchronized boolean completed() {
        return !stopped && nextNumber > limit;
    }

    public synchronized void stop() {
        stopped = true;
    }
}