import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;

import static java.lang.System.out;

public class LibraryApp {

    private static final String SNAPSHOT_FILE = "catalog_snapshot.ser";
    private static final String RECORDS_FILE = "borrowing_records.txt";

    public static void main(String[] args) {

        Catalog<MediaItem> catalog = new Catalog<>();
        CirculationManager circulationManager = new CirculationManager();
        Scanner scanner = new Scanner(System.in);

        addSampleItems(catalog);
        circulationManager.loadRecordsFromFile(RECORDS_FILE, catalog);

        LoanMonitor monitor = new LoanMonitor(catalog);
        Thread monitorThread = new Thread(monitor);
        monitorThread.setDaemon(true);
        monitorThread.start();

        boolean running = true;

        out.println("==========================================");
        out.println("  DIGITAL LIBRARY & CIRCULATION SYSTEM");
        out.println("==========================================");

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
                    displayItems(
                            "Library Items (Sorted by Natural Order - ID)",
                            circulationManager.getItemsSortedByNaturalOrder(catalog),
                            circulationManager);
                    break;

                case 2:
                    displayItems(
                            "Library Items (Sorted by Title - Comparator)",
                            circulationManager.getItemsSortedByTitle(catalog),
                            circulationManager);
                    break;

                case 3:
                    displayItems(
                            "Library Items (Sorted by Borrowing Count - Comparator)",
                            circulationManager.getItemsSortedByBorrowCount(catalog),
                            circulationManager);
                    break;

                case 4:
                    borrowItem(catalog, circulationManager, scanner);
                    break;

                case 5:
                    returnItem(catalog, circulationManager, scanner);
                    break;

                case 6:
                    searchItem(catalog, scanner);
                    break;

                case 7:
                    viewBorrowingRecordsMenu(circulationManager, scanner);
                    break;

                case 8:
                    circulationManager.printAnalyticsReport(catalog);
                    break;

                case 9:
                    displayOverdueItems(catalog);
                    break;

                case 10:
                    circulationManager.loadRecordsFromFile(RECORDS_FILE, catalog);
                    break;

                case 11:
                    saveCatalog(catalog);
                    break;

                case 12:
                    Catalog<MediaItem> loadedCatalog = loadCatalog();
                    if (loadedCatalog != null) {
                        monitor.stopMonitoring();
                        monitorThread.interrupt();

                        catalog = loadedCatalog;
                        out.println("Catalog loaded. Last checked: "
                                + catalog.getFormattedLastChecked());

                        monitor = new LoanMonitor(catalog);
                        monitorThread = new Thread(monitor);
                        monitorThread.setDaemon(true);
                        monitorThread.start();
                    }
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
        out.println("\n---------------- MENU ----------------");
        out.println("1.  Display items (Natural Order: ID)");
        out.println("2.  Display items (Sorted by Title)");
        out.println("3.  Display items (Sorted by Borrow Count)");
        out.println("4.  Borrow an item");
        out.println("5.  Return an item");
        out.println("6.  Search catalog by title");
        out.println("7.  View / search borrowing records");
        out.println("8.  Generate Library Analytics Report");
        out.println("9.  Show overdue catalog items");
        out.println("10. Reload borrowing records from file");
        out.println("11. Save catalog snapshot");
        out.println("12. Load catalog snapshot");
        out.println("0.  Exit");
        out.println("--------------------------------------");
    }

    private static void addSampleItems(Catalog<MediaItem> catalog) {
        catalog.addItem(new MediaItem.Builder()
                .id(103)
                .title("Java Tutorial DVD")
                .buildDVD());

        catalog.addItem(new MediaItem.Builder()
                .id(101)
                .title("Java Programming")
                .buildBook());

        catalog.addItem(new MediaItem.Builder()
                .id(105)
                .title("Tech Today")
                .buildMagazine());

        catalog.addItem(new MediaItem.Builder()
                .id(102)
                .title("Science Monthly")
                .buildMagazine());

        catalog.addItem(new MediaItem.Builder()
                .id(104)
                .title("Data Structures in Java")
                .buildBook());

        catalog.addItem(new MediaItem.Builder()
                .id(106)
                .title("Clean Code Documentary")
                .buildDVD());

        boolean duplicateAdded = catalog.addItem(new MediaItem.Builder()
                .id(101)
                .title("Java Programming")
                .buildBook());

        BatchLogger.log(
                "Sample catalog items initialized (Count: " + catalog.getItemCount() + ")",
                "Duplicate ID 101 rejected by HashSet: " + (!duplicateAdded)
        );
    }

    private static void displayItems(
            String heading,
            List<MediaItem> items,
            CirculationManager circulationManager) {
        out.println("\n--- " + heading + " ---");

        items.forEach(item -> printItemDetails(item, circulationManager));

        Integer boxedCount = items.size();
        int totalCount = boxedCount;
        out.println("Total items: " + totalCount);
    }

    private static void printItemDetails(MediaItem item, CirculationManager circulationManager) {
        out.println(item.getDetails()
                + " | Times Borrowed: " + circulationManager.getBorrowCount(item));

        MediaInfo info = item.getClass().getAnnotation(MediaInfo.class);
        if (info != null) {
            out.println("   Category: " + info.category());
        }

        if (item.getStatus() == ItemStatus.BORROWED) {
            MediaItem.Formatter formatter = item.new Formatter();
            out.println("   " + formatter.formatDates());
        }
    }

    private static void borrowItem(
            Catalog<MediaItem> catalog,
            CirculationManager circulationManager,
            Scanner scanner) {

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

        out.print("Enter borrower name: ");
        String borrowerName = scanner.nextLine().trim();
        if (borrowerName.isEmpty()) {
            borrowerName = "Guest";
        }

        out.print("Enter borrow date (dd-MM-yyyy) or press Enter for today: ");
        String dateInput = scanner.nextLine().trim();
        LocalDate borrowDate = LocalDate.now();

        if (!dateInput.isEmpty()) {
            try {
                DateTimeFormatter parser = DateTimeFormatter.ofPattern("dd-MM-yyyy");
                borrowDate = LocalDate.parse(dateInput, parser);
            } catch (Exception e) {
                out.println("Invalid date format. Using today's date.");
            }
        }

        Period loanPeriod;
        if (item instanceof Book) {
            loanPeriod = Period.ofDays(14);
            out.println("Book borrowing rule applied: 14-day loan period.");
        } else if (item instanceof Magazine) {
            loanPeriod = Period.ofDays(7);
            out.println("Magazine borrowing rule applied: 7-day loan period.");
        } else if (item instanceof DVD) {
            loanPeriod = Period.ofDays(3);
            out.println("DVD borrowing rule applied: 3-day loan period.");
        } else {
            loanPeriod = Period.ofDays(14);
        }

        item.borrow(borrowDate, loanPeriod);

        String recordId = circulationManager.generateNextRecordId();
        LoanRecord newRecord = new LoanRecord(
                recordId,
                item.getId(),
                item.getTitle(),
                item.getMediaType(),
                borrowerName,
                item.getBorrowingDate(),
                item.getDueDate(),
                false
        );
        circulationManager.addRecord(newRecord, item);
        out.println("Loan record created: " + recordId);

        MediaItem.Formatter formatter = item.new Formatter();
        out.println(formatter.formatDates());
    }

    private static void returnItem(
            Catalog<MediaItem> catalog,
            CirculationManager circulationManager,
            Scanner scanner) {

        out.print("Enter item title to return: ");
        String title = scanner.nextLine().trim();

        MediaItem item = catalog.findByTitle(title);

        if (item == null) {
            out.println("Item not found.");
            return;
        }

        item.returnItem();
        circulationManager.markItemReturned(item.getId());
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
                out.println("   Matched media type: Book (14-day loan)");
            } else if (item instanceof Magazine) {
                out.println("   Matched media type: Magazine (7-day loan)");
            } else if (item instanceof DVD) {
                out.println("   Matched media type: DVD (3-day loan)");
            }
        }
    }

    private static void viewBorrowingRecordsMenu(
            CirculationManager circulationManager,
            Scanner scanner) {

        out.println("\n--- Borrowing Records ---");
        out.println("1. All borrowing records");
        out.println("2. Currently active loans");
        out.println("3. Overdue loans");
        out.println("4. Search by borrower name");
        out.print("Select option: ");

        if (!scanner.hasNextInt()) {
            out.println("Invalid input.");
            scanner.nextLine();
            return;
        }

        int subChoice = scanner.nextInt();
        scanner.nextLine();

        List<LoanRecord> result;

        switch (subChoice) {
            case 1:
                result = circulationManager.getAllRecords();
                break;
            case 2:
                result = circulationManager.getActiveLoans();
                break;
            case 3:
                result = circulationManager.getOverdueLoans();
                break;
            case 4:
                out.print("Enter borrower name keyword: ");
                String keyword = scanner.nextLine().trim();
                result = circulationManager.searchByBorrower(keyword);
                break;
            default:
                out.println("Invalid option.");
                return;
        }

        if (result.isEmpty()) {
            out.println("No matching borrowing records found.");
        } else {
            result.forEach(LibraryApp::printLoanRecord);
        }
    }

    private static void printLoanRecord(LoanRecord record) {
        out.println(" - " + record);
    }

    private static void displayOverdueItems(Catalog<MediaItem> catalog) {
        List<MediaItem> overdueItems = catalog.getOverdueItems();

        out.println("\n--- Overdue Catalog Items (Checked: "
                + catalog.getFormattedLastChecked() + ") ---");

        if (overdueItems.isEmpty()) {
            out.println("No overdue items.");
        } else {
            overdueItems.forEach(LibraryApp::printOverdueItem);
        }
    }

    private static void printOverdueItem(MediaItem item) {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");
        Period overdue = item.getOverduePeriod();
        out.println(item.getTitle()
                + " | Due date: " + item.getDueDate().format(formatter)
                + " | Overdue: " + overdue.getYears() + "y "
                + overdue.getMonths() + "m " + overdue.getDays() + "d");
    }

    private static void saveCatalog(Catalog<MediaItem> catalog) {
        try (ObjectOutputStream output =
                     new ObjectOutputStream(new FileOutputStream(SNAPSHOT_FILE))) {
            output.writeObject(catalog);
            out.println("Catalog snapshot saved successfully.");
        } catch (Exception e) {
            out.println("Error saving catalog: " + e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private static Catalog<MediaItem> loadCatalog() {
        try (ObjectInputStream input =
                     new ObjectInputStream(new FileInputStream(SNAPSHOT_FILE))) {
            return (Catalog<MediaItem>) input.readObject();
        } catch (Exception e) {
            out.println("Could not load snapshot: " + e.getMessage());
            return null;
        }
    }
}