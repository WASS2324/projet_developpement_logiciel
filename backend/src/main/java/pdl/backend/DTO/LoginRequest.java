package pdl.backend.DTO;

import lombok.Data;

/**
 * Objet de transfert de données (DTO) pour la requête de connexion d'un utilisateur.
 */
@Data
public class LoginRequest {
    /** Le nom d'utilisateur fourni lors de la connexion. */
    private String username;
    /** Le mot de passe fourni lors de la connexion. */
    private String password;
}
