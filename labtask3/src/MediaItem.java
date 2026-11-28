import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public abstract class MediaItem implements Borrowable, Comparable<MediaItem> {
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

    @Override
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

    @Override
    public LocalDate getBorrowingDate() {
        return borrowingDate;
    }

    @Override
    public LocalDate getDueDate() {
        return dueDate;
    }

    @Override
    public Period getOverduePeriod() {
        if (status == ItemStatus.BORROWED && dueDate != null && dueDate.isBefore(LocalDate.now())) {
            return Period.between(dueDate, LocalDate.now());
        }
        return Period.ZERO;
    }

    @Override
    public void borrow(LocalDate date, Period loanPeriod) {
        if (status == ItemStatus.BORROWED) {
            System.out.println(title + " is already borrowed.");
            return;
        }

        borrowingDate = date;
        dueDate = date.plus(loanPeriod);
        status = ItemStatus.BORROWED;
        System.out.println(title + " borrowed successfully.");
    }

    public void syncActiveLoan(LocalDate borrowingDate, LocalDate dueDate) {
        this.borrowingDate = borrowingDate;
        this.dueDate = dueDate;
        this.status = ItemStatus.BORROWED;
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

    @Override
    public abstract String getMediaType();

    public String getDetails() {
        int rawId = id;
        return "ID: " + rawId
                + " | Title: " + title
                + " | Type: " + getMediaType()
                + " | Status: " + status;
    }

    @Override
    public int compareTo(MediaItem other) {
        if (other == null) {
            return 1;
        }
        int idCompare = Integer.compare(this.id, other.id);
        if (idCompare != 0) {
            return idCompare;
        }
        return this.title.compareToIgnoreCase(other.title);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof MediaItem)) {
            return false;
        }
        MediaItem other = (MediaItem) obj;
        return Objects.equals(this.id, other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return getDetails();
    }

    public class Formatter {
        public String formatDates() {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy");

            String borrowed = borrowingDate == null
                    ? "Not borrowed" : borrowingDate.format(formatter);
            String due = dueDate == null
                    ? "No due date" : dueDate.format(formatter);

            String result = "Borrowed: " + borrowed + " | Due: " + due;

            Period overdue = getOverduePeriod();
            if (!overdue.isZero()) {
                result += " | Overdue: " + formatPeriod(overdue);
            }

            return result;
        }

        private String formatPeriod(Period period) {
            StringBuilder sb = new StringBuilder();
            if (period.getYears() > 0) {
                sb.append(period.getYears()).append("y ");
            }
            if (period.getMonths() > 0) {
                sb.append(period.getMonths()).append("m ");
            }
            sb.append(period.getDays()).append("d");
            return sb.toString().trim();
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

        public Magazine buildMagazine() {
            return new Magazine(id, title);
        }

        public DVD buildDVD() {
            return new DVD(id, title);
        }
    }
}