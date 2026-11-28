import java.io.Serializable;
import java.time.LocalDate;
import java.time.Period;

public interface Borrowable extends Serializable {
    void borrow(LocalDate borrowingDate, Period loanPeriod);

    default void borrow(LocalDate borrowingDate) {
        borrow(borrowingDate, Period.ofDays(14));
    }

    void returnItem();
    Integer getId();
    ItemStatus getStatus();
    LocalDate getBorrowingDate();
    LocalDate getDueDate();
    Period getOverduePeriod();
    String getTitle();
    String getMediaType();
}