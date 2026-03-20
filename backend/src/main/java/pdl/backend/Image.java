package pdl.backend;

/**
 * Modèle représentant une image stockée dans l'application.
 *
 * Contient les données binaires (octets), les métadonnées (dimensions, nom),
 * et les mots-clés associés.
 */
public class Image {
  private static Long count = Long.valueOf(0);
  private Long id;
  private String name;
  private byte[] data;
  private java.util.List<String> keywords = new java.util.ArrayList<>();
  private int width;
  private int height;
  private Long userId;

  /**
   * Crée une nouvelle instance d'image.
   *
   * @param name Nom du fichier image
   * @param data Données binaires de l'image
   */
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

  public void setData(byte[] data) {
    this.data = data;
  }

  public java.util.List<String> getKeywords() {
    return keywords;
  }

  public void setKeywords(java.util.List<String> keywords) {
    this.keywords = keywords;
  }

  public int getWidth() {
    return width;
  }

  public void setWidth(int width) {
    this.width = width;
  }

  public int getHeight() {
    return height;
  }

  public void setHeight(int height) {
    this.height = height;
  }

  public Long getUserId() {
    return userId;
  }

  public void setUserId(Long userId) {
    this.userId = userId;
  }

  // --- Histogrammes (Besoin 3) ---
  private float[] rgbHistogram;
  private float[] hsvHistogram;
  private float[] gradientHistogram;

  public float[] getRgbHistogram() { return rgbHistogram; }
  public void setRgbHistogram(float[] rgbHistogram) { this.rgbHistogram = rgbHistogram; }

  public float[] getHsvHistogram() { return hsvHistogram; }
  public void setHsvHistogram(float[] hsvHistogram) { this.hsvHistogram = hsvHistogram; }

  public float[] getGradientHistogram() { return gradientHistogram; }
  public void setGradientHistogram(float[] gradientHistogram) { this.gradientHistogram = gradientHistogram; }
}
