package pdl.backend;

public class Image {
  private static Long count = Long.valueOf(0);
  private Long id;
  private String name;
  private byte[] data;
  private java.util.List<String> keywords = new java.util.ArrayList<>();

  public Image(final String name, final byte[] data) {
    id = count++;
    this.name = name;
    this.data = data;
  }

  public long getId() {
    return id;
  }

  public String getName() {
    return name;
  }

  public void setName(final String name) {
    this.name = name;
  }
  
  public byte[] getData() {
    return data;
  }

  public void setData(final byte[] data) {
    this.data = data;
  }

  public java.util.List<String> getKeywords() {
    return keywords;
  }

  public void setKeywords(java.util.List<String> keywords) {
    this.keywords = keywords;
  }
}
