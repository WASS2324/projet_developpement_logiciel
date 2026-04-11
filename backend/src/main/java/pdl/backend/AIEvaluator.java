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

public class AIEvaluator {

    // Model is kept in memory (static) to avoid reloading it for every image
    private static ZooModel<Image, Classifications> model;
    private static Predictor<Image, Classifications> predictor;

    static {
        try {
            System.out.println("Initializing AI engine (ResNet50)...");
            Criteria<Image, Classifications> criteria = Criteria.builder()
                    .optApplication(Application.CV.IMAGE_CLASSIFICATION)
                    .setTypes(Image.class, Classifications.class)
                    .build();

            model = criteria.loadModel();
            predictor = model.newPredictor();
            System.out.println("AI engine ready for vector extraction.");
        } catch (Exception e) {
            System.err.println("Error loading AI model: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Takes raw image bytes and returns a sorted 1000-dimension AI feature vector.
     */
    public static float[] getAIVector(byte[] imageData) {
        try {
            Image img = ImageFactory.getInstance().fromInputStream(new ByteArrayInputStream(imageData));

            Classifications result = predictor.predict(img);

            // 1. Retrieve the raw item list
            var items = result.items();

            // 2. Sort alphabetically using a Stream without losing the generic type
            var sortedItems = items.stream()
                    .sorted((a, b) -> a.getClassName().compareTo(b.getClassName()))
                    .collect(Collectors.toList());

            // 3. Extract probabilities now that items are sorted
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