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
 * Classe utilitaire chargée de l'extraction de caractéristiques sémantiques d'images
 * en utilisant un modèle de Deep Learning pré-entraîné (par défaut ResNet50 via DJL).
 */
public class AIEvaluator {
    
    // Utilisation de variables statiques pour garantir que le modèle lourd 
    private static ZooModel<Image, Classifications> model;
    private static Predictor<Image, Classifications> predictor;

    /*
     * Bloc d'initialisation statique.
     * Configure et télécharge automatiquement le modèle de classification d'images 
     * depuis le Model Zoo au lancement du serveur Spring Boot.
     */
    static {
        try {
            System.out.println(" Initialisation du moteur IA (ResNet50)...");
            Criteria<Image, Classifications> criteria = Criteria.builder()
                    .optApplication(Application.CV.IMAGE_CLASSIFICATION)
                    .setTypes(Image.class, Classifications.class)
                    .build();
            
            model = criteria.loadModel();
            predictor = model.newPredictor();
            System.out.println(" Moteur IA prêt pour l'extraction de vecteurs !");
        } catch (Exception e) {
            System.err.println(" Erreur lors du chargement de l'IA : " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Analyse une image brute et extrait un vecteur de probabilités sémantiques.
     * Les dimensions du vecteur sont triées alphabétiquement par classe d'objet 
     * afin de garantir un alignement sémantique constant pour la comparaison en base de données.
     *
     * @param imageData Le tableau d'octets (byte[]) représentant le fichier image.
     * @return Un tableau de float représentant le vecteur de caractéristiques (1000 dimensions), 
     * ou un tableau vide en cas d'erreur d'analyse.
     */
    public static float[] getAIVector(byte[] imageData) {
        try {
            // Conversion du flux binaire en objet Image manipulable par DJL
            Image img = ImageFactory.getInstance().fromInputStream(new ByteArrayInputStream(imageData));
            
            // Inférence du modèle sur l'image
            Classifications result = predictor.predict(img);
            
            // 1. Récupération explicite de la liste des prédictions
            List<Classifications.Classification> items = result.items();

            // 2. Tri alphabétique strict des classes pour assurer l'alignement sémantique des dimensions
            // (ex: l'index 0 sera toujours la même classe pour toutes les images traitées)
            List<Classifications.Classification> sortedItems = items.stream()
                    .sorted((a, b) -> a.getClassName().compareTo(b.getClassName()))
                    .collect(Collectors.toList());
            
            // 3. Conversion de la liste d'objets en un tableau primitif de probabilités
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