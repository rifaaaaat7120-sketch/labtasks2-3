public class BatchLogger {
    public static void log(String... messages) {
        System.out.println("\n--- Batch Log ---");
        for (String message : messages) {
            System.out.println(message);
        }
        System.out.println("-----------------");
    }
}