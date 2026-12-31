import java.nio.file.Path;

public class BeltTest {
    public static void main(String[] args) throws InterruptedException {
        BoundedBuffer belt = new BoundedBuffer(3, Config.NORMAL_FIRST);

        Thread producer = new Thread(() -> {
            try {
                for (int i = 1; i <= 8; i++) {
                    belt.put(Path.of(ManifestGenerator.fileName(i)), false,
                            "Producer 1", System.out::println);
                }
                belt.finishInput();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        Thread consumer = new Thread(() -> {
            try {
                while (belt.take("Consumer 1", System.out::println) != null) {
                    Thread.sleep(200);   // pretend to work, no lock held
                }
                System.out.println("Consumer 1 exits");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        producer.start();
        consumer.start();
        producer.join();
        consumer.join();
    }
}