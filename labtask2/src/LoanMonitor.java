import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class LoanMonitor implements Runnable {
    private Catalog<MediaItem> catalog;

    // volatile makes changes to this flag visible to the monitoring thread.
    private volatile boolean running = true;

    // Runtime-only information.
    private transient LocalDateTime lastMonitorTime;

    public LoanMonitor(Catalog<MediaItem> catalog) {
        this.catalog = catalog;
    }

    @Override
    public void run() {
        while (running) {
            checkOverdueLoans();

            try {
                Thread.sleep(10000); // Check every 10 seconds.
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private void checkOverdueLoans() {
        lastMonitorTime = LocalDateTime.now();

        List<MediaItem> overdueItems = catalog.getOverdueItems();

        // Method reference used to generate notifications.
        overdueItems.forEach(this::notifyOverdue);
    }

    private void notifyOverdue(MediaItem item) {
        System.out.println("\n[OVERDUE NOTIFICATION] "
                + item.getTitle()
                + " | Due date: " + item.getDueDate()
                + " | Today: " + LocalDate.now());
    }

    public void stopMonitoring() {
        running = false;
    }
}
