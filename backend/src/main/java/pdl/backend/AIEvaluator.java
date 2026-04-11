package pdl.backend;

import ai.djl.Application;
import ai.djl.inference.Predictor;
import ai.djl.modality.Classifications;
import ai.djl.modality.cv.Image;
import ai.djl.modality.cv.ImageFactory;
import ai.djl.repository.zoo.Criteria;
import ai.djl.repository.zoo.ZooModel;

import java.io.ByteArrayInputStream;
import java.util.stream.Collectors;
import java.util.List;

/**
 * Utility class responsible for extracting semantic image features
 * using a pre-trained Deep Learning model (ResNet50 by default via DJL).
 */
public class AIEvaluator {
    
    // Using static variables to ensure the heavy model is loaded only once in memory
    private static ZooModel<Image, Classifications> model;
    private static Predictor<Image, Classifications> predictor;

    /*
     * Static initialization block.
     * Automatically configures and downloads the image classification model 
     * from the Model Zoo when the Spring Boot server starts.
     */
    static {
        try {
            System.out.println(" Initializing AI Engine (ResNet50)...");
            Criteria<Image, Classifications> criteria = Criteria.builder()
                    .optApplication(Application.CV.IMAGE_CLASSIFICATION)
                    .setTypes(Image.class, Classifications.class)
                    .build();

            model = criteria.loadModel();
            predictor = model.newPredictor();
            System.out.println(" AI Engine ready for vector extraction!");
        } catch (Exception e) {
            System.err.println(" Error loading AI: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Analyzes a raw image and extracts a semantic probability vector.
     * The dimensions of the vector are sorted alphabetically by object class 
     * to guarantee constant semantic alignment for database comparison.
     *
     * @param imageData The byte array representing the image file.
     * @return A float array representing the feature vector (1000 dimensions), 
     * or an empty array in case of analysis error.
     */
    public static float[] getAIVector(byte[] imageData) {
        try {
            // Convert binary stream to an Image object usable by DJL
            Image img = ImageFactory.getInstance().fromInputStream(new ByteArrayInputStream(imageData));
            
            // Model inference on the image
            Classifications result = predictor.predict(img);
            
            // 1. Explicit retrieval of the predictions list
            List<Classifications.Classification> items = result.items();

            // 2. Strict alphabetical sorting of classes to ensure semantic alignment of dimensions
            // (e.g., index 0 will always be the same class for all processed images)
            List<Classifications.Classification> sortedItems = items.stream()
                    .sorted((a, b) -> a.getClassName().compareTo(b.getClassName()))
                    .collect(Collectors.toList());
            
            // 3. Conversion of the object list into a primitive array of probabilities
            float[] vector = new float[sortedItems.size()];
            for (int i = 0; i < sortedItems.size(); i++) {
                vector[i] = (float) sortedItems.get(i).getProbability();
            }
            return vector;
            
        } catch (Exception e) {
            e.printStackTrace();
            return new float[0];
        }
    }
}