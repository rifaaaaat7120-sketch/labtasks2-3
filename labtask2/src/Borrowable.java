import java.io.Serializable;
import java.time.LocalDate;

public interface Borrowable extends Serializable {
    void borrow(LocalDate borrowingDate);
    void returnItem();
    ItemStatus getStatus();
    LocalDate getDueDate();
    String getTitle();
}