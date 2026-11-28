@MediaInfo(category = "Periodical")
public class Magazine extends MediaItem {
    public Magazine(Integer id, String title) {
        super(id, title);
    }

    @Override
    public String getMediaType() {
        return "Magazine";
    }
}