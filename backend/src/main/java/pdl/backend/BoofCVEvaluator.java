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
     * Computes a 3D RGB histogram (8x8x8) of the image.
     * <p>
     * Each R/G/B component is quantized into 8 levels, then the frequency of each
     * combination is counted to produce 512 dimensions.
     *
     * @param imageData Raw image bytes (JPEG/PNG)
     * @return Normalized vector of 512 values (sum = 1), or empty array on error
     */
    public static float[] getRGBHistogram(byte[] imageData) {
        try {
            BufferedImage bimg = ImageIO.read(new ByteArrayInputStream(imageData));
            if (bimg == null) return new float[0];

            Planar<GrayU8> planar = ConvertBufferedImage.convertFromPlanar(bimg, null, true, GrayU8.class);

            int bins = 8;
            float[] hist = new float[bins * bins * bins]; // 512 bins

            for (int y = 0; y < planar.height; y++) {
                for (int x = 0; x < planar.width; x++) {
                    int r = planar.getBand(0).unsafe_get(x, y);
                    int g = planar.getBand(1).unsafe_get(x, y);
                    int b = planar.getBand(2).unsafe_get(x, y);

                    // Math.min to prevent overflow outside [0, bins-1]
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
     * Computes a 2D HSV histogram (hue/saturation) of the image.
     * <p>
     * Hue is split into 8 intervals (0..2π), saturation into 8 intervals.
     *
     * @param imageData Raw image bytes (JPEG/PNG)
     * @return Normalized vector of 64 values (sum = 1), or empty array on error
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
            float[] hist = new float[binsH * binsS]; // 64 bins

            for (int y = 0; y < hsv.height; y++) {
                for (int x = 0; x < hsv.width; x++) {
                    float h = hsv.getBand(0).unsafe_get(x, y); // Hue: 0 to 2*PI
                    float s = hsv.getBand(1).unsafe_get(x, y); // Saturation: 0 to 1

                    int bH = (int) ((h / (2 * Math.PI)) * binsH);
                    int bS = (int) (s * binsS);

                    // Clamp to valid range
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
     * Computes a gradient orientation histogram (180°).
     * <p>
     * The gradient direction is quantized into 18 bins (10° each), weighted by magnitude.
     *
     * @param imageData Raw image bytes (JPEG/PNG)
     * @return Normalized vector of 18 values (sum = 1), or empty array on error
     */
    public static float[] getGradientHistogram(byte[] imageData) {
        try {
            BufferedImage bimg = ImageIO.read(new ByteArrayInputStream(imageData));
            if (bimg == null) return new float[0];

            GrayU8 gray = ConvertBufferedImage.convertFromSingle(bimg, null, GrayU8.class);

            GrayS16 derivX = new GrayS16(gray.width, gray.height);
            GrayS16 derivY = new GrayS16(gray.width, gray.height);

            GImageDerivativeOps.gradient(DerivativeType.SOBEL, gray, derivX, derivY, boofcv.struct.border.BorderType.EXTENDED);

            int bins = 18; // 10 degrees per bin over 180°
            float[] hist = new float[bins];

            for (int y = 0; y < gray.height; y++) {
                for (int x = 0; x < gray.width; x++) {
                    int dx = derivX.unsafe_get(x, y);
                    int dy = derivY.unsafe_get(x, y);

                    // Unsigned orientation: bring to range [0, PI]
                    double angle = Math.atan2(dy, dx); // range: -PI to +PI
                    if (angle < 0) angle += Math.PI;   // range:  0   to  PI

                    double magnitude = Math.sqrt(dx * dx + dy * dy);

                    // Skip zero-magnitude pixels (atan2(0,0)=0 but contributes nothing useful)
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
     * Normalizes a histogram so that the total sum equals 1.
     *
     * @param hist Histogram to normalize
     * @return Normalized histogram (sum = 1)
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
     * Computes the histogram of a specific region (ROI) of an image.
     *
     * @param imageData  Raw image bytes
     * @param x          X coordinate of the top-left corner of the ROI
     * @param y          Y coordinate of the top-left corner of the ROI
     * @param w          Width of the ROI
     * @param h          Height of the ROI
     * @param descriptor Descriptor type: "rgb", "hsv", "gradient", or "ai"
     * @return Feature vector for the cropped region, or empty array on error
     */
    public static float[] getHistogramROI(byte[] imageData, int x, int y, int w, int h, String descriptor) {
        try {
            BufferedImage bimg = ImageIO.read(new ByteArrayInputStream(imageData));
            if (bimg == null) {
                System.out.println("Error: could not read source image.");
                return new float[0];
            }

            // Clamp coordinates to image bounds
            int realX = Math.max(0, x);
            int realY = Math.max(0, y);

            // If the starting point is outside the image, abort
            if (realX >= bimg.getWidth() || realY >= bimg.getHeight()) {
                System.out.println("Error: X/Y coordinates out of bounds.");
                return new float[0];
            }

            int realW = Math.min(w, bimg.getWidth() - realX);
            int realH = Math.min(h, bimg.getHeight() - realY);

            // If width or height is zero, abort
            if (realW <= 0 || realH <= 0) {
                System.out.println("Error: invalid width or height.");
                return new float[0];
            }

            System.out.println("Crop: x=" + realX + " y=" + realY + " w=" + realW + " h=" + realH);

            // Crop the region
            BufferedImage cropped = bimg.getSubimage(realX, realY, realW, realH);

            // Use PNG encoding (more reliable than JPEG in Java)
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            boolean success = ImageIO.write(cropped, "png", baos);
            if (!success) {
                System.out.println("Error: PNG encoder failed.");
                return new float[0];
            }
            byte[] croppedBytes = baos.toByteArray();

            return switch (descriptor.toLowerCase()) {
                case "rgb" -> getRGBHistogram(croppedBytes);
                case "hsv" -> getHSVHistogram(croppedBytes);
                case "gradient" -> getGradientHistogram(croppedBytes);
                case "ai" -> AIEvaluator.getAIVector(croppedBytes);
                default -> {
                    System.out.println("Error: unknown descriptor: " + descriptor);
                    yield new float[0];
                }
            };
        } catch (Exception e) {
            System.err.println("Exception in getHistogramROI: " + e.getMessage());
            e.printStackTrace();
            return new float[0];
        }
    }

}
