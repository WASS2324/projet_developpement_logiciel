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
 * Utilities for extracting feature vectors (histograms) from images.
 *
 * These vectors are used to compare image similarity.
 */
public class ImageFeatures {

    // 3D RGB histogram: each R, G, B channel divided into 4 bins (4x4x4 = 64 dimensions)
    /**
     * Extracts a 3D RGB histogram from an image.
     *
     * @param image Source image
     * @return Normalized vector of 64 values (4x4x4 bins)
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
        
        // Normalize
        for (int i = 0; i < histogram.length; i++) {
            histogram[i] /= numPixels;
        }

        return histogram;
    }

    // 2D Hue/Saturation histogram
    /**
     * Extracts a 2D Hue/Saturation (HSV) histogram from an image.
     *
     * @param image Source image
     * @return Normalized vector of 64 values (8x8 bins)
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
                float hue = hsv.getBand(0).get(x, y); // 0 to 2*PI
                float sat = hsv.getBand(1).get(x, y); // 0 to 1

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

    // 1D gradient orientation histogram
    /**
     * Extracts a 1D gradient orientation histogram from an image.
     *
     * @param image Source image
     * @return Normalized vector of 64 values (orientations over 360°)
     */
    public static double[] extractGradientOrientationHistogram(BufferedImage image) {
        GrayU8 gray = ConvertBufferedImage.convertFromSingle(image, null, GrayU8.class);
        GrayF32 derivX = new GrayF32(gray.width, gray.height);
        GrayF32 derivY = new GrayF32(gray.width, gray.height);

        boofcv.alg.filter.derivative.GImageDerivativeOps.gradient(boofcv.alg.filter.derivative.DerivativeType.PREWITT, gray, derivX, derivY, boofcv.struct.border.BorderType.EXTENDED);

        int orientationBins = 64; // Always 64 to maintain a consistent vector size in the database
        double[] histogram = new double[orientationBins];
        int numPixels = gray.width * gray.height;

        for (int y = 0; y < gray.height; y++) {
            for (int x = 0; x < gray.width; x++) {
                float dx = derivX.get(x, y);
                float dy = derivY.get(x, y);

                // Skip negligible gradients
                if (Math.abs(dx) < 1e-4 && Math.abs(dy) < 1e-4) continue;

                // Angle in range -PI to PI
                double angle = Math.atan2(dy, dx);
                // Shift angle to range 0 to 2*PI
                if (angle < 0) angle += 2 * Math.PI;

                int bin = (int) ((angle / (2 * Math.PI)) * orientationBins);
                if (bin >= orientationBins) bin = orientationBins - 1;

                histogram[bin]++;
            }
        }

        // Normalize
        for (int i = 0; i < histogram.length; i++) {
            histogram[i] /= numPixels;
        }

        return histogram;
    }

}
