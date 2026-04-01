package pdl.backend.DTO;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Objet de transfert de données (DTO) pour la requête d'inscription d'un nouvel
 * utilisateur.
 */
@Data
public class RegisterRequest {
    /** Le nom d'utilisateur souhaité. */
    @NotBlank
    @Size(min = 3, max = 20)
    private String username;
    /** L'adresse email de l'utilisateur. */
    @NotBlank
    @Email
    private String email;
    /** Le mot de passe choisi par l'utilisateur. */
    @NotBlank
    @Size(min = 8)
    private String password;
}
