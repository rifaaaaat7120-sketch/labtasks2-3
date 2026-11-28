import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;

public abstract class MediaItem implements Borrowable {
    private static final long serialVersionUID = 1L;

    private Integer id;
    private String title;
    private ItemStatus status;
    private LocalDate borrowingDate;
    private LocalDate dueDate;

    protected MediaItem(Integer id, String title) {
        this.id = id;
        this.title = title;
        this.status = ItemStatus.AVAILABLE;
    }

    public Integer getId() {
        return id;
    }

    @Override
    public String getTitle() {
        return title;
    }

    @Override
    public ItemStatus getStatus() {
        return status;
    }

    public LocalDate getBorrowingDate() {
        return borrowingDate;
    }

    @Override
    public LocalDate getDueDate() {
        return dueDate;
    }

    @Override
    public void borrow(LocalDate date) {
        if (status == ItemStatus.BORROWED) {
            System.out.println(title + " is already borrowed.");
            return;
        }

        borrowingDate = date;
        dueDate = date.plus(Period.ofDays(14));
        status = ItemStatus.BORROWED;
        System.out.println(title + " borrowed successfully. Due date: " + dueDate);
    }

    @Override
    public void returnItem() {
        if (status == ItemStatus.AVAILABLE) {
            System.out.println(title + " is already available.");
            return;
        }

        status = ItemStatus.AVAILABLE;
        borrowingDate = null;
        dueDate = null;
        System.out.println(title + " returned successfully.");
    }

    public abstract String getMediaType();

    public String getDetails() {
        return "ID: " + id
                + " | Title: " + title
                + " | Type: " + getMediaType()
                + " | Status: " + status;
    }

    public class Formatter {
        public String formatDates() {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");

            String borrowed = borrowingDate == null
                    ? "Not borrowed" : borrowingDate.format(formatter);
            String due = dueDate == null
                    ? "No due date" : dueDate.format(formatter);

            return "Borrowed: " + borrowed + " | Due: " + due;
        }
    }

    public static class Builder {
        private Integer id;
        private String title;

        public Builder id(Integer id) {
            this.id = id;
            return this;
        }

        public Builder title(String title) {
            this.title = title;
            return this;
        }

        public Book buildBook() {
            return new Book(id, title);
        }
    }
}