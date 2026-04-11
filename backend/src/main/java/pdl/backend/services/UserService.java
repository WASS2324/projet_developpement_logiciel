package pdl.backend.services;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import pdl.backend.entities.User;
import pdl.backend.repositories.UserRepository;

import java.util.List;
import java.util.Optional;

/**
 * Service managing business logic related to users (registration, lookup).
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
     * Registers a new user by verifying that the username and email are not already taken,
     * and hashing the password before saving.
     *
     * @param username The desired username
     * @param email    The user's email address
     * @param password The plaintext password (will be hashed before storage)
     * @return The newly saved {@link User} entity
     * @throws RuntimeException If the username or email is already in use
     */
    public User registerUser(String username, String email, String password) {
        if (userRepository.existsByUsername(username)) {
            throw new RuntimeException("Username already taken");
        }
        if (userRepository.existsByEmail(email)) {
            throw new RuntimeException("Email already in use");
        }

        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));

        return userRepository.save(user);
    }

    /**
     * Returns a list of all registered users.
     *
     * @return A list containing all {@link User} objects
     */
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    /**
     * Finds a user by their unique identifier.
     *
     * @param id The user's ID
     * @return An {@link Optional} containing the user if found, otherwise empty
     */
    public Optional<User> getUserById(Long id) {
        return userRepository.findById(id);
    }

    /**
     * Finds a user by their username.
     *
     * @param username The exact username to search for
     * @return An {@link Optional} containing the matching user, otherwise empty
     */
    public Optional<User> getUserByUsername(String username) {
        return userRepository.findByUsername(username);
    }
}
