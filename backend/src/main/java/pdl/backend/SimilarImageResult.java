package pdl.backend;

/**
 * Résultat d'une recherche d'image similaire.
 *
 * Contient l'ID de l'image et la distance/score de similarité.
 */
public class SimilarImageResult {
    private long id;
    private double score;

    /**
     * @param id Identifiant de l'image
     * @param score Score de similarité (plus bas = plus proche)
     */
    public SimilarImageResult(long id, double score) {
        this.id = id;
        this.score = score;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public double getScore() {
        return score;
    }

    public void setScore(double score) {
        this.score = score;
    }
}
