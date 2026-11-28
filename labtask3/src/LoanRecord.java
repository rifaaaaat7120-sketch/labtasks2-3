import java.io.Serializable;
import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

public class LoanRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    private String recordId;
    private Integer itemId;
    private String itemTitle;
    private String mediaType;
    private String borrowerName;
    private LocalDate borrowingDate;
    private LocalDate dueDate;
    private boolean returned;

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ofPattern("dd-MM-yyyy");

    public LoanRecord(
            String recordId,
            Integer itemId,
            String itemTitle,
            String mediaType,
            String borrowerName,
            LocalDate borrowingDate,
            LocalDate dueDate,
            boolean returned) {
        this.recordId = recordId;
        this.itemId = itemId;
        this.itemTitle = itemTitle;
        this.mediaType = mediaType;
        this.borrowerName = borrowerName;
        this.borrowingDate = borrowingDate;
        this.dueDate = dueDate;
        this.returned = returned;
    }

    public String getRecordId() {
        return recordId;
    }

    public Integer getItemId() {
        return itemId;
    }

    public String getItemTitle() {
        return itemTitle;
    }

    public String getMediaType() {
        return mediaType;
    }

    public String getBorrowerName() {
        return borrowerName;
    }

    public LocalDate getBorrowingDate() {
        return borrowingDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public boolean isReturned() {
        return returned;
    }

    public boolean isActive() {
        return !returned;
    }

    public boolean isOverdue() {
        return !returned && dueDate != null && dueDate.isBefore(LocalDate.now());
    }

    public Period getOverduePeriod() {
        if (isOverdue()) {
            return Period.between(dueDate, LocalDate.now());
        }
        return Period.ZERO;
    }

    public void markReturned() {
        this.returned = true;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof LoanRecord)) {
            return false;
        }
        LoanRecord other = (LoanRecord) obj;
        return Objects.equals(this.recordId, other.recordId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(recordId);
    }

    @Override
    public String toString() {
        String state = returned ? "RETURNED" : (isOverdue() ? "OVERDUE" : "ACTIVE");
        return recordId
                + " | Item #" + itemId + " (" + itemTitle + " - " + mediaType + ")"
                + " | Borrower: " + borrowerName
                + " | Borrowed: " + borrowingDate.format(DATE_FORMATTER)
                + " | Due: " + dueDate.format(DATE_FORMATTER)
                + " | Status: " + state;
    }
}
