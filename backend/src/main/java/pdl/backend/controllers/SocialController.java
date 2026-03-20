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

    private Optional<User> getAuthenticatedUser(Authentication authentication) {
        if (authentication == null) return Optional.empty();
        return userRepository.findByUsername(authentication.getName());
    }

    @PostMapping("/like")
    public ResponseEntity<?> likeImage(@PathVariable long id, Authentication authentication) {
        Optional<User> userOpt = getAuthenticatedUser(authentication);
        if (!userOpt.isPresent()) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        
        imageDao.addLike(userOpt.get().getId(), id);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/like")
    public ResponseEntity<?> unlikeImage(@PathVariable long id, Authentication authentication) {
        Optional<User> userOpt = getAuthenticatedUser(authentication);
        if (!userOpt.isPresent()) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        
        imageDao.removeLike(userOpt.get().getId(), id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/likes/count")
    public ResponseEntity<Long> getLikeCount(@PathVariable long id) {
        return ResponseEntity.ok(imageDao.getLikeCount(id));
    }

    @PostMapping("/comments")
    public ResponseEntity<?> addComment(@PathVariable long id, @RequestBody Map<String, String> body, Authentication authentication) {
        Optional<User> userOpt = getAuthenticatedUser(authentication);
        if (!userOpt.isPresent()) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        
        String content = body.get("content");
        if (content == null || content.trim().isEmpty()) {
            return ResponseEntity.badRequest().body("Comment content cannot be empty");
        }

        Comment comment = new Comment();
        comment.setImageId(id);
        comment.setUserId(userOpt.get().getId());
        comment.setContent(content);
        
        commentRepository.save(comment);
        return ResponseEntity.status(HttpStatus.CREATED).body(comment);
    }

    @GetMapping("/comments")
    public ResponseEntity<List<Comment>> getComments(@PathVariable long id) {
        return ResponseEntity.ok(commentRepository.findByImageId(id));
    }
}
