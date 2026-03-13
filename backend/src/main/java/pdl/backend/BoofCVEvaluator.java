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
     * Besoin 3.3 : Histogramme 3D RGB de l'image
     * 8 bacs (bins) par couleur = 8 * 8 * 8 = 512 dimensions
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
     * Besoin 3.2 : Histogramme 2D Teinte/Saturation (HSV)
     * 8 bacs pour la teinte * 8 bacs pour la saturation = 64 dimensions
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
     * Besoin 3.1 : Histogramme des orientations du gradient
     * Sur 180 degrés, pondéré par la norme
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

    // Transforme le tableau pour que la somme totale fasse 1 (pourcentage)
    private static float[] normalize(float[] hist) {
        float sum = 0;
        for (float v : hist) sum += v;
        if (sum == 0) return hist;
        for (int i = 0; i < hist.length; i++) {
            hist[i] /= sum;
        }
        return hist;
    }
}