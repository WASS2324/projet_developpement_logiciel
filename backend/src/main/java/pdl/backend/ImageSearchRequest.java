package pdl.backend;

import java.util.List;

/**
 * Request model for image search.
 *
 * Used to serialize/deserialize search filters sent by the frontend.
 */
public class ImageSearchRequest {
    private String name;
    private String size;
    private String format;
    private List<String> keywords;

    public ImageSearchRequest() {}

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSize() {
        return size;
    }

    public void setSize(String size) {
        this.size = size;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public List<String> getKeywords() {
        return keywords;
    }

    public void setKeywords(List<String> keywords) {
        this.keywords = keywords;
    }
}
