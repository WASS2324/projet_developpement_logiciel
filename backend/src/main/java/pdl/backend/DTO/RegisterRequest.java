package pdl.backend.DTO;

import lombok.Data;

/**
 * Objet de transfert de données (DTO) pour la requête d'inscription d'un nouvel utilisateur.
 */
@Data
public class RegisterRequest {
    /** Le nom d'utilisateur souhaité. */
    private String username;
    /** L'adresse email de l'utilisateur. */
    private String email;
    /** Le mot de passe choisi par l'utilisateur. */
    private String password;
}
