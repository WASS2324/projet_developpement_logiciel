package pdl.backend;

import boofcv.alg.color.ColorHsv;
import boofcv.alg.filter.derivative.DerivativeType;
import boofcv.alg.filter.derivative.GImageDerivativeOps;
import boofcv.io.image.ConvertBufferedImage;
import boofcv.struct.image.GrayF32;
import boofcv.struct.image.Planar;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;

public class BoofCVEvaluator {

    /**
     * Calcule l'histogramme RGB (3D) depuis le tableau d'octets de l'image.
     * Pour simplifier, on peut aplatir en 1D concaténé ([R, G, B]).
     */
    public static float[] getRGBHistogram(byte[] imageData) {
        try {
            BufferedImage bimg = ImageIO.read(new ByteArrayInputStream(imageData));
            if (bimg == null) return new float[0];
            
            Planar<GrayF32> planar = ConvertBufferedImage.convertFrom(bimg, true, boofcv.struct.image.ImageType.pl(3, GrayF32.class));
            
            // Un histogramme simple à 8 bins par canal
            int bins = 8;
            float[] hist = new float[bins * 3];
            
            int width = planar.width;
            int height = planar.height;
            
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    float r = planar.getBand(0).unsafe_get(x, y);
                    float g = planar.getBand(1).unsafe_get(x, y);
                    float b = planar.getBand(2).unsafe_get(x, y);
                    
                    hist[(int)(r / 256.0 * bins)]++;
                    hist[bins + (int)(g / 256.0 * bins)]++;
                    hist[bins * 2 + (int)(b / 256.0 * bins)]++;
                }
            }
            
            return normalize(hist);
        } catch (IOException e) {
            e.printStackTrace();
            return new float[0];
        }
    }

    /**
     * Calcule l'histogramme HSV (Teinte/Saturation).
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
            float[] hist = new float[binsH * binsS];
            
            for (int y = 0; y < hsv.height; y++) {
                for (int x = 0; x < hsv.width; x++) {
                    float h = hsv.getBand(0).unsafe_get(x, y); // 0 à 2*PI
                    float s = hsv.getBand(1).unsafe_get(x, y); // 0 à 1
                    
                    int bH = (int) ((h / (2 * Math.PI)) * binsH);
                    int bS = (int) (s * binsS);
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
     * Calcule l'histogramme des gradients orientés pour la luminance (niveau de gris)
     */
    public static float[] getGradientHistogram(byte[] imageData) {
        try {
            BufferedImage bimg = ImageIO.read(new ByteArrayInputStream(imageData));
            if (bimg == null) return new float[0];
            
            GrayF32 gray = ConvertBufferedImage.convertFromSingle(bimg, null, GrayF32.class);
            
            GrayF32 derivX = gray.createNew(gray.width, gray.height);
            GrayF32 derivY = gray.createNew(gray.width, gray.height);
            
            GImageDerivativeOps.gradient(DerivativeType.SOBEL, gray, derivX, derivY, null);

            int bins = 16;
            float[] hist = new float[bins];
            
            for (int y = 0; y < gray.height; y++) {
                for (int x = 0; x < gray.width; x++) {
                    float dx = derivX.unsafe_get(x, y);
                    float dy = derivY.unsafe_get(x, y);
                    
                    double angle = Math.atan2(dy, dx) + Math.PI; // 0 à 2*PI
                    double magnitude = Math.sqrt(dx * dx + dy * dy);
                    
                    int b = (int) ((angle / (2 * Math.PI)) * bins);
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
