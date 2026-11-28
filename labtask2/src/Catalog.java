import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public class Catalog<T extends Borrowable> implements Serializable {
    private static final long serialVersionUID = 1L;

    private ArrayList<T> items = new ArrayList<>();
    private transient LocalDate lastChecked;

    public synchronized void addItem(T item) {
        items.add(item);
    }

    public synchronized boolean removeItem(T item) {
        return items.remove(item);
    }

    public synchronized List<T> getItems() {
        return new ArrayList<>(items);
    }

    public synchronized T findByTitle(String title) {
        for (T item : items) {
            if (item.getTitle().equalsIgnoreCase(title)) {
                return item;
            }
        }
        return null;
    }

    public synchronized List<T> filterItems(Predicate<T> condition) {
        List<T> result = new ArrayList<>();

        for (T item : items) {
            if (condition.test(item)) {
                result.add(item);
            }
        }

        return result;
    }

    public synchronized List<T> getOverdueItems() {
        lastChecked = LocalDate.now();

        return filterItems(item ->
                item.getStatus() == ItemStatus.BORROWED
                        && item.getDueDate() != null
                        && item.getDueDate().isBefore(lastChecked));
    }

    public synchronized int getItemCount() {
        return items.size();
    }
}