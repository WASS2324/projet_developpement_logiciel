package pdl.backend; 

import ai.djl.Application;
import ai.djl.inference.Predictor;
import ai.djl.modality.Classifications;
import ai.djl.modality.cv.Image;
import ai.djl.modality.cv.ImageFactory;
import ai.djl.repository.zoo.Criteria;
import ai.djl.repository.zoo.ZooModel;
import ai.djl.training.util.ProgressBar;

import java.nio.file.Path;
import java.nio.file.Paths;

public class TestLocalIA {
    public static void main(String[] args) {
        System.out.println("🤖 Démarrage de l'extracteur de vecteurs...");
        // Chemin vers ton image
        Path imagePath = Paths.get("images/img_test.jpeg"); 

        try {
            Image img = ImageFactory.getInstance().fromFile(imagePath);

            Criteria<Image, Classifications> criteria = Criteria.builder()
                    .optApplication(Application.CV.IMAGE_CLASSIFICATION)
                    .setTypes(Image.class, Classifications.class)
                    .optProgress(new ProgressBar())
                    .build();

            try (ZooModel<Image, Classifications> model = criteria.loadModel();
                 Predictor<Image, Classifications> predictor = model.newPredictor()) {
                 
                System.out.println("🧠 Modèle chargé ! Extraction du vecteur en cours...");
                
                Classifications result = predictor.predict(img);
                
                // L'astuce magique de Java 21 : "var" !
                var items = result.items(); 
                
                double[] vecteur = new double[items.size()];
                for (int i = 0; i < items.size(); i++) {
                    vecteur[i] = items.get(i).getProbability();
                }
                
                System.out.println("✅ Succès ! Taille du vecteur : " + vecteur.length + " dimensions.");
                System.out.println("Voici les 5 premiers nombres du vecteur :");
                for (int i = 0; i < 5; i++) {
                    System.out.print(vecteur[i] + " | ");
                }
                System.out.println("...");
            }
        } catch (Exception e) {
            System.out.println("❌ Erreur : " + e.getMessage());
            e.printStackTrace();
        }
    }
}