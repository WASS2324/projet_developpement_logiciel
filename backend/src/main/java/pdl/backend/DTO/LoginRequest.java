package pdl.backend.DTO;

import lombok.Data;

/**
 * Data Transfer Object (DTO) for a user login request.
 */
@Data
public class LoginRequest {
    /** The username provided at login. */
    private String username;
    /** The password provided at login. */
    private String password;
}
