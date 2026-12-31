import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.SplittableRandom;

public class ManifestGenerator {
    private static final String[] DEST = {"IST", "ESB", "ADB", "AYT", "TZX", "GZT"};

    public static String fileName(int fileNumber) {
        return String.format("manifest_%02d.txt", fileNumber);
    }

    public static Path generate(int fileNumber, Path folder) throws IOException {
        SplittableRandom rng =
                new SplittableRandom(Config.STUDENT_ID * 1000L + fileNumber);
        Path file = folder.resolve(fileName(fileNumber));

        // try-with-resources closes the file automatically
        try (BufferedWriter out = Files.newBufferedWriter(file)) {
            out.write(rng.nextInt(5) == 0 ? "PRIORITY" : "NORMAL");
            out.newLine();

            int bags = 10 + rng.nextInt(21);
            for (int bag = 1; bag <= bags; bag++) {
                String destination = DEST[rng.nextInt(6)];
                double weight = (50 + rng.nextInt(301)) / 10.0;
                out.write(String.format(Locale.US, "F%02d-B%02d, %s, %.1f",
                        fileNumber, bag, destination, weight));
                out.newLine();
            }
        }
        return file;
    }
}