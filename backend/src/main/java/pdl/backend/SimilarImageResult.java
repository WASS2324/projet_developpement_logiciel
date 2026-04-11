package pdl.backend;

/**
 * Result of a similar image search.
 *
 * Contains the image ID and the similarity distance/score.
 */
public class SimilarImageResult {
    private long id;
    private double score;

    /**
     * @param id    ID of the image
     * @param score Similarity score (lower = closer match)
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
