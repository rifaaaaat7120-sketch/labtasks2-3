@MediaInfo(category = "Printed Book")
public class Book extends MediaItem {
    public Book(Integer id, String title) {
        super(id, title);
    }

    @Override
    public String getMediaType() {
        return "Book";
    }
}