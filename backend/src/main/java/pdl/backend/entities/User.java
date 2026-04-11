package pdl.backend.entities;

import jakarta.persistence.*;
import lombok.Data;

/**
 * JPA entity representing a registered user in the system.
 */
@Entity
@Table(name = "users")
@Data
public class User {
    /** Unique identifier for the user. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Username, must be unique in the system. */
    @Column(unique = true, nullable = false)
    private String username;

    /** User's email address, must be unique. */
    @Column(unique = true, nullable = false)
    private String email;

    /** Hashed password for security — excluded from JSON responses. */
    @Column(nullable = false)
    @com.fasterxml.jackson.annotation.JsonIgnore
    private String passwordHash;
}
