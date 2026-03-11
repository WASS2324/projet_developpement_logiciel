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
            
            // On utilise Planar<GrayU8> comme vu dans ton cours pour manipuler les pixels [0-255]
            Planar<GrayU8> planar = ConvertBufferedImage.convertFromPlanar(bimg, null, true, GrayU8.class);
            
            int bins = 8;
            float[] hist = new float[bins * bins * bins]; // Tableau de 512 cases
            
            for (int y = 0; y < planar.height; y++) {
                for (int x = 0; x < planar.width; x++) {
                    int r = planar.getBand(0).unsafe_get(x, y);
                    int g = planar.getBand(1).unsafe_get(x, y);
                    int b = planar.getBand(2).unsafe_get(x, y);
                    
                    // Trouver dans quel "bac" (de 0 à 7) tombe chaque couleur
                    int bR = (r * bins) / 256;
                    int bG = (g * bins) / 256;
                    int bB = (b * bins) / 256;
                    
                    // Calcul de l'index 3D aplati en 1D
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
            
            // BoofCV a besoin de F32 (Float) pour faire la conversion RGB -> HSV précisément
            Planar<GrayF32> rgb = ConvertBufferedImage.convertFrom(bimg, true, boofcv.struct.image.ImageType.pl(3, GrayF32.class));
            Planar<GrayF32> hsv = rgb.createNew(rgb.width, rgb.height);
            ColorHsv.rgbToHsv(rgb, hsv);
            
            int binsH = 8;
            int binsS = 8;
            float[] hist = new float[binsH * binsS]; // Tableau de 64 cases
            
            for (int y = 0; y < hsv.height; y++) {
                for (int x = 0; x < hsv.width; x++) {
                    float h = hsv.getBand(0).unsafe_get(x, y); // Teinte entre 0 et 2*PI
                    float s = hsv.getBand(1).unsafe_get(x, y); // Saturation entre 0 et 1
                    
                    int bH = (int) ((h / (2 * Math.PI)) * binsH);
                    int bS = (int) (s * binsS);
                    
                    if (bH >= binsH) bH = binsH - 1;
                    if (bS >= binsS) bS = binsS - 1;
                    
                    // Index 2D aplati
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
     * Sur 180 degrés, pondéré par la norme (Comme vu en TP !)
     */
    public static float[] getGradientHistogram(byte[] imageData) {
        try {
            BufferedImage bimg = ImageIO.read(new ByteArrayInputStream(imageData));
            if (bimg == null) return new float[0];
            
            // Convertir en image noir et blanc (GrayU8)
            GrayU8 gray = ConvertBufferedImage.convertFromSingle(bimg, null, GrayU8.class);
            
            // Utiliser GrayS16 pour les dérivées (car un gradient peut être négatif !) - vu en cours
            GrayS16 derivX = new GrayS16(gray.width, gray.height);
            GrayS16 derivY = new GrayS16(gray.width, gray.height);
            
            // Calcul du filtre de Sobel
            GImageDerivativeOps.gradient(DerivativeType.SOBEL, gray, derivX, derivY, boofcv.struct.border.BorderType.EXTENDED);

            int bins = 18; // 18 bacs (soit 10 degrés par bac pour faire 180)
            float[] hist = new float[bins]; // Tableau de 18 cases
            
            for (int y = 0; y < gray.height; y++) {
                for (int x = 0; x < gray.width; x++) {
                    int dx = derivX.unsafe_get(x, y);
                    int dy = derivY.unsafe_get(x, y);
                    
                    // Calcul de l'orientation entre -PI et PI
                    double angle = Math.atan2(dy, dx);
                    
                    // Ramener l'angle entre 0 et PI (180 degrés) comme demandé en cours
                    if (angle < 0) {
                        angle += Math.PI;
                    }
                    
                    // Calcul de la norme du gradient (la force du contour)
                    double magnitude = Math.sqrt(dx * dx + dy * dy);
                    
                    int b = (int) ((angle / Math.PI) * bins);
                    if (b >= bins) b = bins - 1;
                    
                    // PONDÉRATION : On ajoute la norme, pas juste "1" !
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