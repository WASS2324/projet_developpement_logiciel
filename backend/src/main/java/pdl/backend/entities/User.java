package pdl.backend.entities;

import jakarta.persistence.*;
import lombok.Data;

/**
 * Entité JPA représentant un utilisateur inscrit dans le système.
 */
@Entity
@Table(name = "users")
@Data
public class User {
    /** Identifiant unique de l'utilisateur. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Nom d'utilisateur, doit être unique dans le système. */
    @Column(unique = true, nullable = false)
    private String username;

    /** Adresse email de l'utilisateur, doit être unique. */
    @Column(unique = true, nullable = false)
    private String email;

    /** Mot de passe haché de l'utilisateur pour des raisons de sécurité. */
    @Column(nullable = false)
    @com.fasterxml.jackson.annotation.JsonIgnore // on rajoute cette ligne pour indiquer au framework de ne pas envoyer
                                                 // le mdp dans les reponses json
    private String passwordHash;
}
