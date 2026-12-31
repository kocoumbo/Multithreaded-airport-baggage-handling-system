import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class ControllerTest {
    public static void main(String[] args) throws InterruptedException {
        Controller c = new Controller(System.out::println, System.out::println, b -> { });

        System.out.println("=== TEST 1: audit run ===");
        c.startConsumers(Config.CONSUMERS);
        c.startProducers(Config.PRODUCERS, true);
        while (!c.isAuditFinished()) {
            Thread.sleep(100);   // only the test waits like this
        }
        System.out.print(c.getStats().summary());

        System.out.println("=== TEST 2: stop on a full belt, then close ===");
        c.startProducers(Config.PRODUCERS, false);   // no consumers
        Thread.sleep(2000);
        c.stopProducers();
        Thread.sleep(500);
        System.out.println("Files left on belt: " + c.beltSize());

        CountDownLatch closed = new CountDownLatch(1);
        c.close(closed::countDown);
        System.out.println("Closed cleanly: " + closed.await(30, TimeUnit.SECONDS));
        System.out.println("Files left on belt: " + c.beltSize());
    }
}