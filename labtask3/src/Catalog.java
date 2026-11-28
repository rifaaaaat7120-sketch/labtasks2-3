import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class Catalog<T extends Borrowable> implements Serializable {
    private static final long serialVersionUID = 1L;

    private ArrayList<T> items = new ArrayList<>();
    private HashSet<T> uniqueItems = new HashSet<>();
    private HashMap<Integer, T> itemById = new HashMap<>();
    private transient LocalDateTime lastChecked;

    public synchronized boolean addItem(T item) {
        if (item == null || !uniqueItems.add(item)) {
            return false;
        }
        items.add(item);
        itemById.put(item.getId(), item);
        return true;
    }

    public synchronized boolean removeItem(T item) {
        if (uniqueItems.remove(item)) {
            itemById.remove(item.getId());
            return items.remove(item);
        }
        return false;
    }

    public synchronized List<T> getItems() {
        return new ArrayList<>(items);
    }

    public synchronized T findById(Integer id) {
        return itemById.get(id);
    }

    public synchronized T findByTitle(String title) {
        return items.stream()
                .filter(item -> item.getTitle().equalsIgnoreCase(title))
                .findFirst()
                .orElse(null);
    }

    public synchronized List<T> filterItems(Predicate<T> condition) {
        return items.stream()
                .filter(condition)
                .collect(Collectors.toList());
    }

    public synchronized List<T> getOverdueItems() {
        LocalDate today = LocalDate.now();
        lastChecked = LocalDateTime.now();

        return filterItems(item ->
                item.getStatus() == ItemStatus.BORROWED
                        && item.getDueDate() != null
                        && item.getDueDate().isBefore(today));
    }

    public synchronized String getFormattedLastChecked() {
        if (lastChecked == null) {
            return "Not checked yet";
        }
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
        return lastChecked.format(formatter);
    }

    public synchronized int getItemCount() {
        return items.size();
    }
}