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
 * REST controller managing social interactions (likes, comments) on images.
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
     * Retrieves the authenticated user from the authentication information.
     *
     * @param authentication User authentication information
     * @return An {@link Optional} containing the user if found, otherwise empty
     */
    private Optional<User> getAuthenticatedUser(Authentication authentication) {
        if (authentication == null)
            return Optional.empty();
        return userRepository.findByUsername(authentication.getName());
    }

    /**
     * Allows an authenticated user to add a like to an image.
     *
     * @param id             ID of the image to like
     * @param authentication User authentication information
     * @return 200 OK if the like was added, 401 UNAUTHORIZED if the user is not authenticated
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
     * Allows an authenticated user to remove their like from an image.
     *
     * @param id             ID of the image
     * @param authentication User authentication information
     * @return 204 NO CONTENT if the like was removed, 401 UNAUTHORIZED if the user is not authenticated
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
     * Returns the total number of likes for a given image.
     *
     * @param id ID of the image
     * @return The like count for the image
     */
    @GetMapping("/likes/count")
    public ResponseEntity<Long> getLikeCount(@PathVariable long id) {
        return ResponseEntity.ok(imageDao.getLikeCount(id));
    }

    /**
     * Adds a comment to an image by an authenticated user.
     *
     * @param id             ID of the image
     * @param body           Request body containing the comment text (key "content")
     * @param authentication User authentication information
     * @return 201 CREATED with the created comment, 400 BAD REQUEST if the content
     *         is empty, or 401 UNAUTHORIZED if not authenticated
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
     * Returns the list of all comments for an image.
     *
     * @param id ID of the image
     * @return A list of {@link Comment} objects associated with the image
     */
    @GetMapping("/comments")
    public ResponseEntity<List<Comment>> getComments(@PathVariable long id) {
        return ResponseEntity.ok(commentRepository.findByImageId(id));
    }
}
