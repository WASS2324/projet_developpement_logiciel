package pdl.backend.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import pdl.backend.ImageDao;
import pdl.backend.entities.Comment;
import pdl.backend.entities.User;
import pdl.backend.repositories.CommentRepository;
import pdl.backend.repositories.UserRepository;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Contrôleur REST gérant les interactions sociales (likes, commentaires) sur
 * les images.
 */
@RestController
@RequestMapping("/images/{id}")
public class SocialController {

    private final ImageDao imageDao;
    private final CommentRepository commentRepository;
    private final UserRepository userRepository;

    public SocialController(ImageDao imageDao, CommentRepository commentRepository, UserRepository userRepository) {
        this.imageDao = imageDao;
        this.commentRepository = commentRepository;
        this.userRepository = userRepository;
    }

    /**
     * Récupère l'utilisateur connecté à partir des informations d'authentification.
     *
     * @param authentication Informations d'authentification de l'utilisateur
     * @return Un {@link Optional} contenant l'utilisateur s'il est trouvé, sinon
     *         vide
     */
    private Optional<User> getAuthenticatedUser(Authentication authentication) {
        if (authentication == null)
            return Optional.empty();
        return userRepository.findByUsername(authentication.getName());
    }

    /**
     * Permet à un utilisateur authentifié d'ajouter un "J'aime" à une image.
     *
     * @param id             Identifiant de l'image à aimer
     * @param authentication Informations d'authentification de l'utilisateur
     * @return 200 OK si le like a été ajouté, 401 UNAUTHORIZED si l'utilisateur
     *         n'est pas connecté
     */
    @PostMapping("/like")
    public ResponseEntity<?> likeImage(@PathVariable long id, Authentication authentication) {
        Optional<User> userOpt = getAuthenticatedUser(authentication);
        if (!userOpt.isPresent())
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

        imageDao.addLike(userOpt.get().getId(), id);
        return ResponseEntity.ok().build();
    }

    /**
     * Permet à un utilisateur authentifié de retirer son "J'aime" d'une image.
     *
     * @param id             Identifiant de l'image
     * @param authentication Informations d'authentification de l'utilisateur
     * @return 204 NO CONTENT si le like a été retiré, 401 UNAUTHORIZED si
     *         l'utilisateur n'est pas connecté
     */
    @DeleteMapping("/like")
    public ResponseEntity<?> unlikeImage(@PathVariable long id, Authentication authentication) {
        Optional<User> userOpt = getAuthenticatedUser(authentication);
        if (!userOpt.isPresent())
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

        imageDao.removeLike(userOpt.get().getId(), id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Récupère le nombre total de "J'aime" pour une image donnée.
     *
     * @param id Identifiant de l'image
     * @return Le nombre de likes de l'image
     */
    @GetMapping("/likes/count")
    public ResponseEntity<Long> getLikeCount(@PathVariable long id) {
        return ResponseEntity.ok(imageDao.getLikeCount(id));
    }

    /**
     * Ajoute un commentaire à une image par un utilisateur authentifié.
     *
     * @param id             Identifiant de l'image
     * @param body           Corps de la requête contenant le texte du commentaire
     *                       (clé "content")
     * @param authentication Informations d'authentification de l'utilisateur
     * @return 201 CREATED avec le commentaire créé, 400 BAD REQUEST si le contenu
     *         est vide, ou 401 UNAUTHORIZED si non connecté
     */

    @GetMapping("/like/state")
    public ResponseEntity<Boolean> getLikeState(@PathVariable long id, Authentication authentication) {
        Optional<User> userOpt = getAuthenticatedUser(authentication);
        if (!userOpt.isPresent())
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

        return ResponseEntity.ok(imageDao.isLiked(userOpt.get().getId(), id));
    }

    @PostMapping("/comments")
    public ResponseEntity<?> addComment(@PathVariable long id, @RequestBody Map<String, String> body,
            Authentication authentication) {
        Optional<User> userOpt = getAuthenticatedUser(authentication);
        if (!userOpt.isPresent())
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

        String content = body.get("content");
        if (content == null || content.trim().isEmpty() || content.length() > 1000) {
            return ResponseEntity.badRequest().body("Comment content cannot be empty or too long");
        }

        Comment comment = new Comment();
        comment.setImageId(id);
        comment.setUserId(userOpt.get().getId());
        comment.setContent(content);

        commentRepository.save(comment);
        return ResponseEntity.status(HttpStatus.CREATED).body(comment);
    }

    /**
     * Récupère la liste de tous les commentaires d'une image.
     *
     * @param id Identifiant de l'image
     * @return Une liste de {@link Comment} associés à l'image
     */
    @GetMapping("/comments")
    public ResponseEntity<List<Comment>> getComments(@PathVariable long id) {
        return ResponseEntity.ok(commentRepository.findByImageId(id));
    }
}
