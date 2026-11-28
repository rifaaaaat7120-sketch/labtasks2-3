import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static java.lang.System.out;

public class CirculationManager {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd-MM-yyyy");

    private final ArrayList<LoanRecord> records = new ArrayList<>();
    private final HashSet<LoanRecord> uniqueRecords = new HashSet<>();
    private final HashMap<MediaItem, Integer> borrowCounts = new HashMap<>();

    public void loadRecordsFromFile(String filePath, Catalog<MediaItem> catalog) {
        int loadedCount = 0;
        int duplicateCount = 0;
        int invalidCount = 0;

        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            boolean isFirstLine = true;

            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty()) {
                    continue;
                }

                if (isFirstLine && trimmed.toLowerCase().startsWith("recordid,")) {
                    isFirstLine = false;
                    continue;
                }
                isFirstLine = false;

                String[] parts = trimmed.split(",");
                if (parts.length < 8) {
                    invalidCount++;
                    continue;
                }

                try {
                    String recordId = parts[0].trim();
                    Integer itemId = Integer.parseInt(parts[1].trim());
                    String itemTitle = parts[2].trim();
                    String mediaType = parts[3].trim();
                    String borrowerName = parts[4].trim();
                    LocalDate borrowingDate = LocalDate.parse(parts[5].trim(), DATE_FORMATTER);
                    LocalDate dueDate = LocalDate.parse(parts[6].trim(), DATE_FORMATTER);
                    boolean returned = Boolean.parseBoolean(parts[7].trim());

                    LoanRecord record = new LoanRecord(
                            recordId, itemId, itemTitle, mediaType,
                            borrowerName, borrowingDate, dueDate, returned);

                    if (!uniqueRecords.add(record)) {
                        duplicateCount++;
                        continue;
                    }

                    records.add(record);
                    loadedCount++;

                    MediaItem item = catalog.findById(itemId);
                    if (item == null) {
                        item = createMediaItem(itemId, itemTitle, mediaType);
                        catalog.addItem(item);
                    }

                    incrementBorrowCount(item);

                    if (!returned && item.getStatus() == ItemStatus.AVAILABLE) {
                        item.syncActiveLoan(borrowingDate, dueDate);
                    }

                } catch (NumberFormatException | DateTimeParseException e) {
                    invalidCount++;
                }
            }

            BatchLogger.log(
                    "File loaded: " + filePath,
                    "Records loaded: " + loadedCount,
                    "Duplicates skipped (HashSet): " + duplicateCount,
                    "Invalid lines skipped: " + invalidCount
            );

        } catch (IOException e) {
            out.println("Could not read borrowing records file (" + filePath + "): " + e.getMessage());
        }
    }

    private MediaItem createMediaItem(Integer id, String title, String mediaType) {
        MediaItem.Builder builder = new MediaItem.Builder().id(id).title(title);
        if (mediaType.equalsIgnoreCase("Magazine")) {
            return builder.buildMagazine();
        } else if (mediaType.equalsIgnoreCase("DVD")) {
            return builder.buildDVD();
        }
        return builder.buildBook();
    }

    public boolean addRecord(LoanRecord record, MediaItem item) {
        if (!uniqueRecords.add(record)) {
            return false;
        }
        records.add(record);
        if (item != null) {
            incrementBorrowCount(item);
        }
        return true;
    }

    public String generateNextRecordId() {
        int nextNum = records.size() + 1;
        String candidate = String.format("LR%03d", nextNum);
        while (recordIdExists(candidate)) {
            nextNum++;
            candidate = String.format("LR%03d", nextNum);
        }
        return candidate;
    }

    private boolean recordIdExists(String recordId) {
        return records.stream()
                .anyMatch(r -> r.getRecordId().equalsIgnoreCase(recordId));
    }

    public void markItemReturned(Integer itemId) {
        records.stream()
                .filter(r -> r.getItemId().equals(itemId) && r.isActive())
                .reduce((first, second) -> second)
                .ifPresent(LoanRecord::markReturned);
    }

    private void incrementBorrowCount(MediaItem item) {
        borrowCounts.put(item, borrowCounts.getOrDefault(item, 0) + 1);
    }

    public int getBorrowCount(MediaItem item) {
        return borrowCounts.getOrDefault(item, 0);
    }

    public List<LoanRecord> getAllRecords() {
        return new ArrayList<>(records);
    }

    public List<LoanRecord> getActiveLoans() {
        return records.stream()
                .filter(LoanRecord::isActive)
                .sorted(Comparator.comparing(LoanRecord::getDueDate))
                .collect(Collectors.toList());
    }

    public List<LoanRecord> getOverdueLoans() {
        return records.stream()
                .filter(LoanRecord::isOverdue)
                .sorted(Comparator.comparing(LoanRecord::getDueDate))
                .collect(Collectors.toList());
    }

    public List<LoanRecord> searchByBorrower(String keyword) {
        String lower = keyword.toLowerCase();
        return records.stream()
                .filter(record -> record.getBorrowerName().toLowerCase().contains(lower))
                .sorted(Comparator.comparing(LoanRecord::getBorrowingDate).reversed())
                .collect(Collectors.toList());
    }

    public List<String> getDistinctBorrowedTitles() {
        return records.stream()
                .map(LoanRecord::getItemTitle)
                .distinct()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.toList());
    }

    public List<MediaItem> getItemsSortedByNaturalOrder(Catalog<MediaItem> catalog) {
        List<MediaItem> list = catalog.getItems();
        Collections.sort(list);
        return list;
    }

    public List<MediaItem> getItemsSortedByTitle(Catalog<MediaItem> catalog) {
        return catalog.getItems().stream()
                .sorted(Comparator.comparing(MediaItem::getTitle, String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    public List<MediaItem> getItemsSortedByBorrowCount(Catalog<MediaItem> catalog) {
        Comparator<MediaItem> byBorrowCountDesc = Comparator
                .comparingInt((MediaItem item) -> getBorrowCount(item))
                .reversed()
                .thenComparing(MediaItem::getTitle, String.CASE_INSENSITIVE_ORDER);

        return catalog.getItems().stream()
                .sorted(byBorrowCountDesc)
                .collect(Collectors.toList());
    }

    public Map<String, List<LoanRecord>> groupRecordsByMediaType() {
        return records.stream()
                .collect(Collectors.groupingBy(LoanRecord::getMediaType));
    }

    public void printAnalyticsReport(Catalog<MediaItem> catalog) {
        out.println("\n========================================");
        out.println("       LIBRARY ANALYTICS REPORT");
        out.println("========================================");

        long totalRecords = records.size();
        long activeCount = records.stream().filter(LoanRecord::isActive).count();
        long overdueCount = records.stream().filter(LoanRecord::isOverdue).count();
        long returnedCount = totalRecords - activeCount;

        out.println("1. Total Borrowing Records : " + totalRecords);
        out.println("2. Currently Active Loans  : " + activeCount);
        out.println("   Overdue Loans           : " + overdueCount);
        out.println("   Returned Loans          : " + returnedCount);

        out.println("\n3. Most Frequently Borrowed Media:");
        if (borrowCounts.isEmpty()) {
            out.println("   No borrowing history available.");
        } else {
            int maxCount = borrowCounts.values().stream()
                    .max(Integer::compareTo)
                    .orElse(0);

            borrowCounts.entrySet().stream()
                    .filter(entry -> entry.getValue() == maxCount)
                    .map(entry -> "   - " + entry.getKey().getTitle()
                            + " (" + entry.getKey().getMediaType() + ")"
                            + " -> Borrowed " + entry.getValue() + " time(s)")
                    .sorted()
                    .forEach(out::println);
        }

        out.println("\n4. Borrowing Records Grouped by Media Type:");
        Map<String, List<LoanRecord>> grouped = groupRecordsByMediaType();
        if (grouped.isEmpty()) {
            out.println("   No records to group.");
        } else {
            grouped.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .forEach(entry -> {
                        out.println("   [" + entry.getKey() + "] Total: " + entry.getValue().size());
                        entry.getValue().stream()
                                .map(r -> "      * " + r.toString())
                                .forEach(out::println);
                    });
        }

        List<String> distinctTitles = getDistinctBorrowedTitles();
        out.println("\n5. Distinct Borrowed Titles (Sorted via Stream):");
        if (distinctTitles.isEmpty()) {
            out.println("   None");
        } else {
            distinctTitles.forEach(title -> out.println("   - " + title));
        }

        out.println("========================================");
    }
}