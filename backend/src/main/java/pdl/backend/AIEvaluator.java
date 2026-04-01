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
    
    // On garde le modèle en mémoire (static) pour ne pas le recharger à chaque image !
    private static ZooModel<Image, Classifications> model;
    private static Predictor<Image, Classifications> predictor;

    static {
        try {
            System.out.println("🤖 Initialisation du moteur IA (ResNet50)...");
            Criteria<Image, Classifications> criteria = Criteria.builder()
                    .optApplication(Application.CV.IMAGE_CLASSIFICATION)
                    .setTypes(Image.class, Classifications.class)
                    .build();
            
            model = criteria.loadModel();
            predictor = model.newPredictor();
            System.out.println("✅ Moteur IA prêt pour l'extraction de vecteurs !");
        } catch (Exception e) {
            System.err.println("❌ Erreur lors du chargement de l'IA : " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Prend une image brute et renvoie son vecteur IA de 1000 dimensions trié.
     */
    public static float[] getAIVector(byte[] imageData) {
        try {
            Image img = ImageFactory.getInstance().fromInputStream(new ByteArrayInputStream(imageData));
            
            Classifications result = predictor.predict(img);
            
            // 1. On récupère la liste brute (Java comprend le type grâce à 'var')
            var items = result.items();
            
            // 2. On utilise un Stream pour trier par ordre alphabétique SANS perdre le type !
            var sortedItems = items.stream()
                    .sorted((a, b) -> a.getClassName().compareTo(b.getClassName()))
                    .collect(Collectors.toList());
            
            // 3. On extrait les probabilités maintenant qu'elles sont rangées
            float[] vecteur = new float[sortedItems.size()];
            for (int i = 0; i < sortedItems.size(); i++) {
                vecteur[i] = (float) sortedItems.get(i).getProbability();
            }
            return vecteur;
        } catch (Exception e) {
            e.printStackTrace();
            return new float[0];
        }
    }
}