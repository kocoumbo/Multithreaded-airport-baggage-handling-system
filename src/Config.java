public class Config {

    public static final long STUDENT_ID = 22011957L;
    public static final String STUDENT_NAME = "MARDOCHEE KABANGU";

    public static final int LAST_DIGIT = (int) (STUDENT_ID % 10);
    public static final int BUFFER_CAPACITY = 5 + (LAST_DIGIT % 6);
    public static final int PRODUCERS = 4 - (LAST_DIGIT % 3);
    public static final int CONSUMERS = 6 - PRODUCERS;
    public static final boolean NORMAL_FIRST = (LAST_DIGIT % 2 == 1);
    public static final int AUDIT_FILES = 50;

    public static int digitSum() {
        long n = STUDENT_ID;
        int sum = 0;
        while (n > 0) {
            sum += n % 10;   // take the last digit
            n /= 10;         // remove the last digit
        }
        return sum;
    }
}