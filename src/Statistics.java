import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

public class Statistics {
    private int filesProcessed = 0;
    private int totalBags = 0;
    private long totalTenths = 0;   // weight in tenths of a kg (18.4 kg = 184)

    // Called once for every processed file
    public synchronized void addFile(int bags, long weightTenths) {
        filesProcessed++;
        totalBags += bags;
        totalTenths += weightTenths;
    }

    public synchronized void reset() {
        filesProcessed = 0;
        totalBags = 0;
        totalTenths = 0;
    }

    public synchronized int getFilesProcessed() {
        return filesProcessed;
    }

    public synchronized int verifyCode() {
        return (Config.digitSum() * Config.BUFFER_CAPACITY + totalBags) % 1000;
    }

    public synchronized String summary() {
        return String.format(Locale.US,
                "Files processed: %d%nTotal bags: %d%nTotal weight: %.1f kg%n",
                filesProcessed, totalBags, totalTenths / 10.0);
    }

    public void writeSummary(Path file) throws IOException {
        String statistic = "Personalized statistic (verification code): " + verifyCode();
        String student = String.format("Student ID: %d%n", Config.STUDENT_ID);
        Files.write(file, List.of(student + summary() + statistic));
    }
}