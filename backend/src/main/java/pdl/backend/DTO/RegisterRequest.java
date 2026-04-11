package pdl.backend.DTO;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Data Transfer Object (DTO) for a new user registration request.
 */
@Data
public class RegisterRequest {
    /** The desired username. */
    @NotBlank
    @Size(min = 3, max = 20)
    private String username;
    /** The user's email address. */
    @NotBlank
    @Email
    private String email;
    /** The password chosen by the user. */
    @NotBlank
    @Size(min = 8)
    private String password;
}
