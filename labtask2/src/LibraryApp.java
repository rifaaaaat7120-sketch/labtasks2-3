import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;

import static java.lang.System.out;

public class LibraryApp {

    private static final String FILE_NAME = "catalog_snapshot.ser";

    public static void main(String[] args) {

        Catalog<MediaItem> catalog = new Catalog<>();
        Scanner scanner = new Scanner(System.in);

        addSampleItems(catalog);

        LoanMonitor monitor = new LoanMonitor(catalog);
        Thread monitorThread = new Thread(monitor);
        monitorThread.setDaemon(true);
        monitorThread.start();

        boolean running = true;

        out.println("==================================");
        out.println("     DIGITAL LIBRARY SYSTEM");
        out.println("==================================");

        while (running) {

            showMenu();
            out.print("Enter your choice: ");

            if (!scanner.hasNextInt()) {
                out.println("Please enter a valid number.");
                scanner.nextLine();
                continue;
            }

            int choice = scanner.nextInt();
            scanner.nextLine();

            switch (choice) {

                case 1:
                    displayItems(catalog);
                    break;

                case 2:
                    borrowItem(catalog, scanner);
                    break;

                case 3:
                    returnItem(catalog, scanner);
                    break;

                case 4:
                    searchItem(catalog, scanner);
                    break;

                case 5:
                    displayOverdueItems(catalog);
                    break;

                case 6:
                    saveCatalog(catalog);
                    break;

                case 7:
                    Catalog<MediaItem> loadedCatalog = loadCatalog();
                    if (loadedCatalog != null) {
                        monitor.stopMonitoring();
                        monitorThread.interrupt();

                        catalog = loadedCatalog;

                        monitor = new LoanMonitor(catalog);
                        monitorThread = new Thread(monitor);
                        monitorThread.setDaemon(true);
                        monitorThread.start();

                        out.println("Catalog loaded.");
                    }
                    break;

                case 8:
                    Integer boxedCount = catalog.getItemCount();
                    int totalCount = boxedCount;
                    out.println("Total items: " + totalCount);
                    break;

                case 0:
                    running = false;
                    break;

                default:
                    out.println("Invalid choice.");
            }
        }

        monitor.stopMonitoring();
        monitorThread.interrupt();

        out.println("Library application closed.");

        scanner.close();
    }

    private static void showMenu() {
        out.println("\n----------- MENU -----------");
        out.println("1. Display all items");
        out.println("2. Borrow an item");
        out.println("3. Return an item");
        out.println("4. Search item by title");
        out.println("5. Show overdue items");
        out.println("6. Save catalog snapshot");
        out.println("7. Load catalog snapshot");
        out.println("8. Show total item count");
        out.println("0. Exit");
        out.println("----------------------------");
    }

    private static void addSampleItems(Catalog<MediaItem> catalog) {
        catalog.addItem(new MediaItem.Builder()
                .id(101)
                .title("Java Programming")
                .buildBook());

        catalog.addItem(new Magazine(102, "Science Monthly"));
        catalog.addItem(new DVD(103, "Java Tutorial DVD"));

        BatchLogger.log(
                "Sample Book added",
                "Sample Magazine added",
                "Sample DVD added"
        );
    }

    private static void displayItems(Catalog<MediaItem> catalog) {
        out.println("\n--- Library Items ---");

        catalog.getItems().forEach(item -> {
            out.println(item.getDetails());

            MediaInfo info = item.getClass().getAnnotation(MediaInfo.class);
            if (info != null) {
                out.println("Annotation category: " + info.category());
            }
        });

        Integer boxedCount = catalog.getItemCount();
        int totalCount = boxedCount;
        out.println("Total items: " + totalCount);
    }

    private static void borrowItem(Catalog<MediaItem> catalog, Scanner scanner) {
        out.print("Enter item title to borrow: ");
        String title = scanner.nextLine().trim();

        MediaItem item = catalog.findByTitle(title);

        if (item == null) {
            out.println("Item not found.");
            return;
        }

        if (item.getStatus() == ItemStatus.BORROWED) {
            out.println(item.getTitle() + " is already borrowed.");
            return;
        }

        out.print("Enter borrow date (yyyy-MM-dd) or press Enter for today: ");
        String dateInput = scanner.nextLine().trim();
        LocalDate borrowDate = LocalDate.now();

        if (!dateInput.isEmpty()) {
            try {
                borrowDate = LocalDate.parse(dateInput);
            } catch (Exception e) {
                out.println("Invalid date format. Using today's date.");
            }
        }

        item.borrow(borrowDate);

        if (item instanceof Book) {
            out.println("Book borrowing rules applied.");
        } else if (item instanceof Magazine) {
            out.println("Magazine borrowing rules applied.");
        } else if (item instanceof DVD) {
            out.println("DVD borrowing rules applied.");
        }

        MediaItem.Formatter formatter = item.new Formatter();
        out.println(formatter.formatDates());
    }

    private static void returnItem(Catalog<MediaItem> catalog, Scanner scanner) {
        out.print("Enter item title to return: ");
        String title = scanner.nextLine().trim();

        MediaItem item = catalog.findByTitle(title);

        if (item == null) {
            out.println("Item not found.");
            return;
        }

        item.returnItem();
    }

    private static void searchItem(Catalog<MediaItem> catalog, Scanner scanner) {
        out.print("Enter title keyword: ");
        String keyword = scanner.nextLine().trim().toLowerCase();

        List<MediaItem> results = catalog.filterItems(
                item -> item.getTitle().toLowerCase().contains(keyword)
        );

        if (results.isEmpty()) {
            out.println("No matching items found.");
            return;
        }

        for (MediaItem item : results) {
            out.println(item.getDetails());

            if (item instanceof Book) {
                out.println("Matched category: Book");
            } else if (item instanceof Magazine) {
                out.println("Matched category: Magazine");
            } else if (item instanceof DVD) {
                out.println("Matched category: DVD");
            }
        }
    }

    private static void displayOverdueItems(Catalog<MediaItem> catalog) {
        List<MediaItem> overdueItems = catalog.getOverdueItems();

        out.println("\n--- Overdue Items ---");

        if (overdueItems.isEmpty()) {
            out.println("No overdue items.");
        } else {
            overdueItems.forEach(LibraryApp::printOverdueItem);
        }
    }

    private static void printOverdueItem(MediaItem item) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");

        out.println(item.getTitle()
                + " | Due date: "
                + item.getDueDate().format(formatter));
    }

    private static void saveCatalog(Catalog<MediaItem> catalog) {
        try (ObjectOutputStream output =
                     new ObjectOutputStream(new FileOutputStream(FILE_NAME))) {

            output.writeObject(catalog);
            out.println("Catalog snapshot saved successfully.");

        } catch (Exception e) {
            out.println("Error saving catalog: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private static Catalog<MediaItem> loadCatalog() {
        try (ObjectInputStream input =
                     new ObjectInputStream(new FileInputStream(FILE_NAME))) {

            return (Catalog<MediaItem>) input.readObject();

        } catch (Exception e) {
            out.println("Could not load snapshot: " + e.getMessage());
            return null;
        }
    }
}