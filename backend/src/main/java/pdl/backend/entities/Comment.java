package pdl.backend.entities;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * JPA entity representing a comment left by a user on an image.
 */
@Entity
@Table(name = "comments")
@Data
public class Comment {

    /** Auto-generated unique identifier for the comment. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** ID of the image on which the comment was posted. */
    @Column(name = "image_id")
    private Long imageId;

    /** ID of the user who wrote the comment. */
    @Column(name = "user_id")
    private Long userId;

    /** Text content of the comment. */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /** Creation date and time of the comment. */
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    /** Relationship to the user who wrote the comment. */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", insertable = false, updatable = false)
    private User user;
}
