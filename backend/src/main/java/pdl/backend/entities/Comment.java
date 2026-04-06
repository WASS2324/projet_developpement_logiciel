package pdl.backend.entities;

import jakarta.persistence.*;
import lombok.Data;
import java.time.LocalDateTime;

/**
 * Entité JPA représentant un commentaire laissé par un utilisateur sur une
 * image.
 */
@Entity
@Table(name = "comments")
@Data
public class Comment {

    /** Identifiant unique du commentaire généré automatiquement. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant de l'image sur laquelle le commentaire a été posté. */
    @Column(name = "image_id")
    private Long imageId;

    /** Identifiant de l'utilisateur ayant rédigé le commentaire. */
    @Column(name = "user_id")
    private Long userId;

    /** Contenu textuel du commentaire. */
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    /** Date et heure de création du commentaire. */
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    /** Relation avec l'utilisateur ayant rédigé le commentaire. */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "user_id", insertable = false, updatable = false)
    private User user;
}
