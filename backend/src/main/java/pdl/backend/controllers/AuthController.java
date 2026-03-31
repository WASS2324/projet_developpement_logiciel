package pdl.backend.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import pdl.backend.DTO.LoginRequest;
import pdl.backend.DTO.RegisterRequest;
import pdl.backend.services.UserService;

/**
 * Contrôleur REST gérant l'authentification et l'inscription des utilisateurs.
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final UserService userService;
    private final AuthenticationManager authenticationManager;

    public AuthController(UserService userService, AuthenticationManager authenticationManager) {
        this.userService = userService;
        this.authenticationManager = authenticationManager;
    }

    /**
     * Inscrit un nouvel utilisateur dans le système.
     *
     * @param request Objet contenant le nom d'utilisateur, l'email et le mot de
     *                passe
     * @return 201 CREATED si l'inscription est un succès, 409 CONFLICT si
     *         l'utilisateur ou l'email existe déjà.
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) {
        try {
            userService.registerUser(request.getUsername(), request.getEmail(), request.getPassword());
            return ResponseEntity.status(HttpStatus.CREATED).build();
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(e.getMessage());
        }
    }

    /**
     * Authentifie un utilisateur et initialise son contexte de sécurité.
     *
     * @param loginRequest Objet contenant le nom d'utilisateur et le mot de passe
     * @return 200 OK en cas de succès, 401 UNAUTHORIZED si les identifiants sont
     *         invalides.
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword()));
            SecurityContextHolder.getContext().setAuthentication(authentication); // on envoie le token à Spring
                                                                                  // Security
            // on envoie le token au frontend
            return ResponseEntity.ok("Login successful");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid username or password");
        }
    }

    /**
     * Déconnecte l'utilisateur.
     * 
     * @return 200 OK en cas de succès.
     */
    @PostMapping("/logout")
    public ResponseEntity<String> logout() { // cette méthode est inutile car le logout est géré par Spring Security
        // tout va se faire sur le frontend et SecurityContextHolder.clearContext();
        // dans le fichier SecurityConfig.java
        return ResponseEntity.ok("Logout successful");

    }
}