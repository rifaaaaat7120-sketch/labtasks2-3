@MediaInfo(category = "Video Disc")
public class DVD extends MediaItem {
    public DVD(Integer id, String title) {
        super(id, title);
    }

    @Override
    public String getMediaType() {
        return "DVD";
    }
}