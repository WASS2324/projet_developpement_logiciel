package pdl.backend.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import pdl.backend.entities.User;
import pdl.backend.repositories.UserRepository;

import java.util.ArrayList;

/**
 * Service personnalisé pour charger les détails d'un utilisateur lors de l'authentification Spring Security.
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    /**
     * Charge l'utilisateur à partir de son nom d'utilisateur pour l'authentification.
     *
     * @param username Le nom d'utilisateur à rechercher
     * @return Les détails de l'utilisateur ({@link UserDetails}) nécessaires à Spring Security
     * @throws UsernameNotFoundException Si l'utilisateur n'est pas trouvé en base de données
     */
    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));

        return new org.springframework.security.core.userdetails.User(
                user.getUsername(),
                user.getPasswordHash(),
                new ArrayList<>()
        );
    }
}
