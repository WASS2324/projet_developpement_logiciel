package pdl.backend;

import boofcv.alg.color.ColorHsv;
import boofcv.alg.filter.derivative.DerivativeType;
import boofcv.alg.filter.derivative.GImageDerivativeOps;
import boofcv.io.image.ConvertBufferedImage;
import boofcv.struct.image.GrayF32;
import boofcv.struct.image.GrayS16;
import boofcv.struct.image.GrayU8;
import boofcv.struct.image.Planar;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

public class BoofCVEvaluator {

    /**
     * Calcule un histogramme RGB 3D (8x8x8) de l'image.
     * <p>
     * Chaque composante R/G/B est quantifiée en 8 niveaux, puis on compte
     * la fréquence de chaque combinaison pour obtenir 512 dimensions.
     *
     * @param imageData Données brutes de l'image (JPEG/PNG)
     * @return vecteur normalisé de 512 valeurs (somme = 1) ou tableau vide si erreur
     */
    public static float[] getRGBHistogram(byte[] imageData) {
        try {
            BufferedImage bimg = ImageIO.read(new ByteArrayInputStream(imageData));
            if (bimg == null) return new float[0];

            Planar<GrayU8> planar = ConvertBufferedImage.convertFromPlanar(bimg, null, true, GrayU8.class);

            int bins = 8;
            float[] hist = new float[bins * bins * bins]; // 512 cases

            for (int y = 0; y < planar.height; y++) {
                for (int x = 0; x < planar.width; x++) {
                    int r = planar.getBand(0).unsafe_get(x, y);
                    int g = planar.getBand(1).unsafe_get(x, y);
                    int b = planar.getBand(2).unsafe_get(x, y);

                    // CORRIGÉ : Math.min pour éviter tout débordement hors [0, bins-1]
                    int bR = Math.min((r * bins) / 256, bins - 1);
                    int bG = Math.min((g * bins) / 256, bins - 1);
                    int bB = Math.min((b * bins) / 256, bins - 1);

                    hist[bR * bins * bins + bG * bins + bB]++;
                }
            }
            return normalize(hist);
        } catch (IOException e) {
            e.printStackTrace();
            return new float[0];
        }
    }

    /**
     * Calcule un histogramme HSV 2D (teinte/saturation) de l'image.
     * <p>
     * La teinte est divisée en 8 intervalles (0..2π), la saturation en 8 intervalles.
     *
     * @param imageData Données brutes de l'image (JPEG/PNG)
     * @return vecteur normalisé de 64 valeurs (somme = 1) ou tableau vide si erreur
     */
    public static float[] getHSVHistogram(byte[] imageData) {
        try {
            BufferedImage bimg = ImageIO.read(new ByteArrayInputStream(imageData));
            if (bimg == null) return new float[0];

            Planar<GrayF32> rgb = ConvertBufferedImage.convertFrom(bimg, true, boofcv.struct.image.ImageType.pl(3, GrayF32.class));
            Planar<GrayF32> hsv = rgb.createNew(rgb.width, rgb.height);
            ColorHsv.rgbToHsv(rgb, hsv);

            int binsH = 8;
            int binsS = 8;
            float[] hist = new float[binsH * binsS]; // 64 cases

            for (int y = 0; y < hsv.height; y++) {
                for (int x = 0; x < hsv.width; x++) {
                    float h = hsv.getBand(0).unsafe_get(x, y); // Teinte : 0 à 2*PI
                    float s = hsv.getBand(1).unsafe_get(x, y); // Saturation : 0 à 1

                    int bH = (int) ((h / (2 * Math.PI)) * binsH);
                    int bS = (int) (s * binsS);

                    // Clamp (inchangé, déjà correct)
                    if (bH >= binsH) bH = binsH - 1;
                    if (bS >= binsS) bS = binsS - 1;

                    hist[bH * binsS + bS]++;
                }
            }
            return normalize(hist);
        } catch (IOException e) {
            e.printStackTrace();
            return new float[0];
        }
    }

    /**
     * Calcule un histogramme des orientations de gradient (180°).
     * <p>
     * La direction du gradient est quantifiée en 18 bins (10° chacun), pondéré par la norme.
     *
     * @param imageData Données brutes de l'image (JPEG/PNG)
     * @return vecteur normalisé de 18 valeurs (somme = 1) ou tableau vide si erreur
     */
    public static float[] getGradientHistogram(byte[] imageData) {
        try {
            BufferedImage bimg = ImageIO.read(new ByteArrayInputStream(imageData));
            if (bimg == null) return new float[0];

            GrayU8 gray = ConvertBufferedImage.convertFromSingle(bimg, null, GrayU8.class);

            GrayS16 derivX = new GrayS16(gray.width, gray.height);
            GrayS16 derivY = new GrayS16(gray.width, gray.height);

            GImageDerivativeOps.gradient(DerivativeType.SOBEL, gray, derivX, derivY, boofcv.struct.border.BorderType.EXTENDED);

            int bins = 18; // 10 degrés par bac sur 180°
            float[] hist = new float[bins];

            for (int y = 0; y < gray.height; y++) {
                for (int x = 0; x < gray.width; x++) {
                    int dx = derivX.unsafe_get(x, y);
                    int dy = derivY.unsafe_get(x, y);

                    // Orientation non signée : ramener entre 0 et PI
                    double angle = Math.atan2(dy, dx); // entre -PI et +PI
                    if (angle < 0) angle += Math.PI;   // entre  0   et  PI

                    double magnitude = Math.sqrt(dx * dx + dy * dy);

                    // CORRIGÉ : si magnitude == 0, on skip (atan2(0,0) = 0 mais inutile de polluer le bin 0)
                    if (magnitude == 0) continue;

                    int b = (int) ((angle / Math.PI) * bins);
                    if (b >= bins) b = bins - 1;

                    hist[b] += magnitude;
                }
            }
            return normalize(hist);
        } catch (IOException e) {
            e.printStackTrace();
            return new float[0];
        }
    }

    /**
     * Normalise un histogramme pour que la somme totale vaille 1.
     *
     * @param hist Histogramme à normaliser
     * @return histogramme normalisé (somme = 1)
     */
    private static float[] normalize(float[] hist) {
        float sum = 0;
        for (float v : hist) sum += v;
        if (sum == 0) return hist;
        for (int i = 0; i < hist.length; i++) {
            hist[i] /= sum;
        }
        return hist;
    }

    /**
     * Calcule l'histogramme d'une zone précise (ROI) d'une image.
     */
    public static float[] getHistogramROI(byte[] imageData, int x, int y, int w, int h, String descriptor) {
        try {
            BufferedImage bimg = ImageIO.read(new ByteArrayInputStream(imageData));
            if (bimg == null) {
                System.out.println("Erreur : Impossible de lire l'image source.");
                return new float[0];
            }

            // Sécurité : On s'assure que le rectangle est valide
            int realX = Math.max(0, x);
            int realY = Math.max(0, y);
            
            // Si le point de départ est hors image, on arrête
            if (realX >= bimg.getWidth() || realY >= bimg.getHeight()) {
                System.out.println("Erreur : Coordonnées X/Y hors limites.");
                return new float[0];
            }

            int realW = Math.min(w, bimg.getWidth() - realX);
            int realH = Math.min(h, bimg.getHeight() - realY);

            // Si la largeur ou hauteur est nulle, on arrête
            if (realW <= 0 || realH <= 0) {
                System.out.println("Erreur : Largeur ou hauteur invalide.");
                return new float[0];
            }

            System.out.println("Découpage : x=" + realX + " y=" + realY + " w=" + realW + " h=" + realH);

            // Découpage
            BufferedImage cropped = bimg.getSubimage(realX, realY, realW, realH);
            
            // Utilisation du PNG (plus fiable que JPG en Java)
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            boolean success = ImageIO.write(cropped, "png", baos);
            if (!success) {
                System.out.println("Erreur : L'encodeur PNG a échoué.");
                return new float[0];
            }
            byte[] croppedBytes = baos.toByteArray();

            return switch (descriptor.toLowerCase()) {
                case "rgb" -> getRGBHistogram(croppedBytes);
                case "hsv" -> getHSVHistogram(croppedBytes);
                case "gradient" -> getGradientHistogram(croppedBytes);
                case "ai" -> AIEvaluator.getAIVector(croppedBytes);
                default -> {
                    System.out.println("Erreur : Descripteur inconnu : " + descriptor);
                    yield new float[0];
                }
            };
        } catch (Exception e) {
            System.err.println("Exception dans getHistogramROI : " + e.getMessage());
            e.printStackTrace();
            return new float[0];
        }
    }



}