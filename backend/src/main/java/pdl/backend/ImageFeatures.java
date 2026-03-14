package pdl.backend;

import boofcv.alg.color.ColorHsv;
import boofcv.io.image.ConvertBufferedImage;
import boofcv.struct.image.GrayU8;
import boofcv.struct.image.Planar;
import boofcv.struct.image.GrayF32;
import boofcv.alg.filter.derivative.GImageDerivativeOps;

import java.awt.image.BufferedImage;
import java.util.Arrays;

/**
 * Utilitaires d'extraction de caractéristiques (histogrammes) à partir d'images.
 *
 * Ces vecteurs servent à comparer la similarité entre images.
 */
public class ImageFeatures {

    // Besoin 3.3 : Histogramme 3D RGB
    // On divise par exemple chaque canal R, G, B en 4 bins (4x4x4 = 64 dimensions)
    /**
     * Extrait un histogramme RGB (3 dimensions) depuis une image.
     *
     * @param image Image source
     * @return vecteur normalisé de 64 valeurs (4x4x4 bins)
     */
    public static double[] extractRGBHistogram(BufferedImage image) {
        Planar<GrayU8> rgb = ConvertBufferedImage.convertFromPlanar(image, null, true, GrayU8.class);
        
        int binsPerChannel = 4;
        double[] histogram = new double[binsPerChannel * binsPerChannel * binsPerChannel];
        int numPixels = rgb.width * rgb.height;
        
        for (int y = 0; y < rgb.height; y++) {
            for (int x = 0; x < rgb.width; x++) {
                int r = rgb.getBand(0).get(x, y);
                int g = rgb.getBand(1).get(x, y);
                int b = rgb.getBand(2).get(x, y);
                
                int rBin = (r * binsPerChannel) / 256;
                int gBin = (g * binsPerChannel) / 256;
                int bBin = (b * binsPerChannel) / 256;
                
                int index = rBin + gBin * binsPerChannel + bBin * binsPerChannel * binsPerChannel;
                histogram[index]++;
            }
        }
        
        // Normalisation
        for (int i = 0; i < histogram.length; i++) {
            histogram[i] /= numPixels;
        }
        
        return histogram;
    }

    // Besoin 3.2 : Histogramme 2D Teinte/Saturation
    /**
     * Extrait un histogramme 2D Teinte/Saturation (HSV) depuis une image.
     *
     * @param image Image source
     * @return vecteur normalisé de 64 valeurs (8x8 bins)
     */
    public static double[] extractHS2DHistogram(BufferedImage image) {
        Planar<GrayF32> rgb = ConvertBufferedImage.convertFromPlanar(image, null, true, GrayF32.class);
        Planar<GrayF32> hsv = rgb.createSameShape();
        ColorHsv.rgbToHsv(rgb, hsv);

        int hueBins = 8;
        int satBins = 8;
        double[] histogram = new double[hueBins * satBins]; // 64 dimensions
        int numPixels = rgb.width * rgb.height;

        for (int y = 0; y < hsv.height; y++) {
            for (int x = 0; x < hsv.width; x++) {
                float hue = hsv.getBand(0).get(x, y); // de 0 à 2*PI
                float sat = hsv.getBand(1).get(x, y); // de 0 à 1

                int hBin = (int) ((hue / (2 * Math.PI)) * hueBins);
                if (hBin >= hueBins) hBin = hueBins - 1;

                int sBin = (int) (sat * satBins);
                if (sBin >= satBins) sBin = satBins - 1;

                histogram[hBin * satBins + sBin]++;
            }
        }
        
        for (int i = 0; i < histogram.length; i++) {
            histogram[i] /= numPixels;
        }

        return histogram;
    }

    // Besoin 3.1 : Histogramme 1D Orientations du gradient
    /**
     * Extrait un histogramme d'orientation de gradient (1D) depuis une image.
     *
     * @param image Image source
     * @return vecteur normalisé de 64 valeurs (orientation sur 360°)
     */
    public static double[] extractGradientOrientationHistogram(BufferedImage image) {
        GrayU8 gray = ConvertBufferedImage.convertFromSingle(image, null, GrayU8.class);
        GrayF32 derivX = new GrayF32(gray.width, gray.height);
        GrayF32 derivY = new GrayF32(gray.width, gray.height);

        boofcv.alg.filter.derivative.GImageDerivativeOps.gradient(boofcv.alg.filter.derivative.DerivativeType.PREWITT, gray, derivX, derivY, boofcv.struct.border.BorderType.EXTENDED);

        int orientationBins = 64; // Toujours 64 pour garder la même taille dans la BDD
        double[] histogram = new double[orientationBins];
        int numPixels = gray.width * gray.height;

        for (int y = 0; y < gray.height; y++) {
            for (int x = 0; x < gray.width; x++) {
                float dx = derivX.get(x, y);
                float dy = derivY.get(x, y);

                // Ignore les gradients trop faibles
                if (Math.abs(dx) < 1e-4 && Math.abs(dy) < 1e-4) continue;

                // angle de -PI à PI
                double angle = Math.atan2(dy, dx);
                // On met l'angle de 0 à 2*PI
                if (angle < 0) angle += 2 * Math.PI;

                int bin = (int) ((angle / (2 * Math.PI)) * orientationBins);
                if (bin >= orientationBins) bin = orientationBins - 1;

                histogram[bin]++;
            }
        }

        // Normalisation
        for (int i = 0; i < histogram.length; i++) {
            histogram[i] /= numPixels;
        }

        return histogram;
    }

}
