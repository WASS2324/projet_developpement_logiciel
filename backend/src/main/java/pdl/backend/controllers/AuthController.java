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
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import pdl.backend.DTO.LoginRequest;
import pdl.backend.DTO.RegisterRequest;
import pdl.backend.services.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import java.util.Collections;
import java.util.Map;
import pdl.backend.entities.User;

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
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest, HttpServletRequest request,
            HttpServletResponse response) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword()));
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(authentication);
            SecurityContextHolder.setContext(context);

            HttpSessionSecurityContextRepository repo = new HttpSessionSecurityContextRepository();
            repo.saveContext(context, request, response); // on envoie le token à Spring
                                                          // Security
            // on envoie le token au frontend
            return ResponseEntity.ok("Login successful");
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("Invalid username or password");
        }
    }

    /**
     * Vérifie si le client appelant possède une session Spring Security active.
     * Interrogé par le frontend pour maintenir la synchronisation de l'état
     * d'authentification avec la réalité du serveur, sans dépendre du cache local.
     *
     * @return 200 OK avec un objet JSON indiquant l'état, ex: {"authenticated":
     *         true}.
     */
    @GetMapping("/status")
    public ResponseEntity<?> getStatus() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean authenticated = auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser");
        return ResponseEntity.ok(Collections.singletonMap("authenticated", authenticated));
    }

    @GetMapping("/profile")
    public ResponseEntity<?> getProfile() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean authenticated = auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser");

        if (!authenticated) {
            return ResponseEntity.ok(Map.of("authenticated", false));
        }

        String username = auth.getName();
        try {
            return userService.getUserByUsername(username)
                    .map(user -> ResponseEntity.ok(Map.of(
                            "authenticated", true,
                            "username", user.getUsername(),
                            "email", user.getEmail())))
                    .orElse(ResponseEntity.status(HttpStatus.NOT_FOUND).build());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .body(Map.of("error", "Database connection issue", "authenticated", true));
        }
    }
}
