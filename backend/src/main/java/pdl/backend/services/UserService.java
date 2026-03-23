package pdl.backend.services;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import pdl.backend.entities.User;
import pdl.backend.repositories.UserRepository;

import java.util.List;
import java.util.Optional;

/**
 * Service gérant la logique métier liée aux utilisateurs (inscription, recherche).
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Inscrit un nouvel utilisateur en vérifiant que le nom d'utilisateur et l'email ne sont pas déjà pris,
     * et en hachant le mot de passe avant la sauvegarde.
     *
     * @param username Le nom d'utilisateur souhaité
     * @param email L'adresse email de l'utilisateur
     * @param password Le mot de passe en clair (sera haché en base)
     * @return L'entité {@link User} nouvellement sauvegardée
     * @throws RuntimeException Si le nom d'utilisateur ou l'email est déjà utilisé
     */
    public User registerUser(String username, String email, String password) {
        if (userRepository.existsByUsername(username)) {
            throw new RuntimeException("Nom d'utilisateur déjà pris");
        }
        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("Email déjà utilisé");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));

        return userRepository.save(user);
    }

    /**
     * Récupère la liste de tous les utilisateurs inscrits.
     *
     * @return Une liste contenant tous les objets {@link User}
     */
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    /**
     * Recherche un utilisateur par son identifiant unique.
     *
     * @param id L'identifiant de l'utilisateur
     * @return Un {@link Optional} contenant l'utilisateur s'il existe, sinon vide
     */
    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    /**
     * Recherche un utilisateur par son nom d'utilisateur.
     *
     * @param username Le nom d'utilisateur exact
     * @return Un {@link Optional} contenant l'utilisateur correspondant, sinon vide
     */
    public Optional<User> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }
}
