package pdl.backend.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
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
     * @param request Objet contenant le nom d'utilisateur, l'email et le mot de passe
     * @return 201 CREATED si l'inscription est un succès, 409 CONFLICT si l'utilisateur ou l'email existe déjà.
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody RegisterRequest request) {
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
     * @return 200 OK en cas de succès, 401 UNAUTHORIZED si les identifiants sont invalides.
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword())
            );
            SecurityContextHolder.getContext().setAuthentication(authentication);
            return ResponseEntity.ok("Login successful");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid username or password");
        }
    }

    /**
     * Déconnecte l'utilisateur actuel et invalide sa session.
     * Cette méthode utilise les outils de Spring Security pour nettoyer
     * le contexte de sécurité en cours et invalider explicitement la session HTTP.
     *
     * @return 200 OK avec un message de succès confirmant la déconnexion.
     */
    @PostMapping("/logout")
    public ResponseEntity<?> logout() {
        // Nettoie l'authentification active dans le contexte
        SecurityContextHolder.clearContext();
        
        // Supprime le contexte de session (invalide l'accès)
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes != null) {
            attributes.removeAttribute("SPRING_SECURITY_CONTEXT", RequestAttributes.SCOPE_SESSION);
        }
        
        return ResponseEntity.ok("Déconnexion réussie");
    }

    /**
     * Vérifie si le client appelant possède une session Spring Security active.
     * Interrogé par le frontend pour maintenir la synchronisation de l'état
     * d'authentification avec la réalité du serveur, sans dépendre du cache local.
     *
     * @return 200 OK avec un objet JSON indiquant l'état, ex: {"authenticated": true}.
     */
    @GetMapping("/status")
    public ResponseEntity<?> getStatus() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean authenticated = auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser");
        return ResponseEntity.ok(java.util.Collections.singletonMap("authenticated", authenticated));
    }
}
