package pdl.backend;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.Optional;

import pdl.backend.entities.Comment;
import pdl.backend.entities.User;
import pdl.backend.repositories.CommentRepository;
import pdl.backend.repositories.UserRepository;
import pdl.backend.services.UserService;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser("testUser")
@EnableAutoConfiguration(exclude = { DataSourceAutoConfiguration.class,
        DataSourceTransactionManagerAutoConfiguration.class, HibernateJpaAutoConfiguration.class })
public class SocialControllerTests {

    @MockitoBean
    private ImageDao imageDAO;
    @MockitoBean
    private Image image;
    @MockitoBean
    private UserRepository userRepository;
    @MockitoBean
    private UserService userService;
    @MockitoBean
    private PasswordEncoder passwordEncoder;
    @MockitoBean
    private CommentRepository commentRepository;

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    public void setupAuth() {
        User mockUser = new User();
        mockUser.setId(1L);
        mockUser.setUsername("testUser");
        when(userRepository.findByUsername(any())).thenReturn(Optional.of(mockUser));
        when(imageDAO.isValidImageBytes(any())).thenReturn(true);
    }

    // --- Tests commentaires ---

    @Test
    public void addCommentShouldReturnSuccess() throws Exception {
        mockMvc.perform(
                MockMvcRequestBuilders.post("/images/0/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\": \"hello\"}")
                        .with(csrf()))
                .andExpect(status().isCreated());
        verify(commentRepository).save(any(Comment.class));
    }

    @Test
    public void addEmptyCommentShouldReturnBadRequest() throws Exception {
        mockMvc.perform(
                MockMvcRequestBuilders.post("/images/0/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\": \"\"}")
                        .with(csrf()))
                .andExpect(status().isBadRequest());
        verify(commentRepository, never()).save(any(Comment.class));
    }

    @Test
    public void addCommentTooLongShouldReturnBadRequest() throws Exception {
        String tooLong = "a".repeat(1001);
        mockMvc.perform(
                MockMvcRequestBuilders.post("/images/0/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\": \"" + tooLong + "\"}")
                        .with(csrf()))
                .andExpect(status().isBadRequest());
        verify(commentRepository, never()).save(any(Comment.class));
    }

    @Test
    public void addCommentExactLimitShouldReturnSuccess() throws Exception {
        // exactement 1000 caractères — la limite doit être incluse
        String exactLimit = "a".repeat(1000);
        mockMvc.perform(
                MockMvcRequestBuilders.post("/images/0/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\": \"" + exactLimit + "\"}")
                        .with(csrf()))
                .andExpect(status().isCreated());
        verify(commentRepository).save(any(Comment.class));
    }

    @Test
    @WithAnonymousUser
    public void addCommentWhenDisconnectedShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(
                MockMvcRequestBuilders.post("/images/0/comments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\": \"hello\"}")
                        .with(csrf()))
                .andExpect(status().isUnauthorized());
        verify(commentRepository, never()).save(any(Comment.class));
    }

    @Test
    public void getCommentsShouldReturnSuccess() throws Exception {
        when(commentRepository.findByImageId(0L)).thenReturn(new ArrayList<>());

        mockMvc.perform(
                MockMvcRequestBuilders.get("/images/0/comments"))
                .andExpect(status().isOk());

        verify(commentRepository).findByImageId(0L);
    }

    // --- Tests likes ---

    @Test
    public void likeImageShouldReturnSuccess() throws Exception {
        doNothing().when(imageDAO).addLike(1L, 0L);

        mockMvc.perform(
                MockMvcRequestBuilders.post("/images/0/like")
                        .with(csrf()))
                .andExpect(status().isOk());

        verify(imageDAO).addLike(1L, 0L);
    }

    @Test
    @WithAnonymousUser
    public void likeImageWhenDisconnectedShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(
                MockMvcRequestBuilders.post("/images/0/like")
                        .with(csrf()))
                .andExpect(status().isUnauthorized());

        verify(imageDAO, never()).addLike(anyLong(), anyLong());
    }

    @Test
    public void unlikeImageShouldReturnSuccess() throws Exception {
        doNothing().when(imageDAO).removeLike(1L, 0L);

        mockMvc.perform(
                MockMvcRequestBuilders.delete("/images/0/like")
                        .with(csrf()))
                .andExpect(status().isNoContent());

        verify(imageDAO).removeLike(1L, 0L);
    }

    @Test
    @WithAnonymousUser
    public void unlikeImageWhenDisconnectedShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(
                MockMvcRequestBuilders.delete("/images/0/like")
                        .with(csrf()))
                .andExpect(status().isUnauthorized());

        verify(imageDAO, never()).removeLike(anyLong(), anyLong());
    }

    @Test
    public void getLikeCountShouldReturnSuccess() throws Exception {
        when(imageDAO.getLikeCount(0L)).thenReturn(42L);

        mockMvc.perform(
                MockMvcRequestBuilders.get("/images/0/likes/count"))
                .andExpect(status().isOk());

        verify(imageDAO).getLikeCount(0L);
    }

    @Test
    public void getLikeStateShouldReturnSuccess() throws Exception {
        when(imageDAO.isLiked(1L, 0L)).thenReturn(true);

        mockMvc.perform(
                MockMvcRequestBuilders.get("/images/0/like/state"))
                .andExpect(status().isOk());

        verify(imageDAO).isLiked(1L, 0L);
    }

    @Test
    @WithAnonymousUser
    public void getLikeStateWhenDisconnectedShouldReturnUnauthorized() throws Exception {
        mockMvc.perform(
                MockMvcRequestBuilders.get("/images/0/like/state"))
                .andExpect(status().isUnauthorized());

        verify(imageDAO, never()).isLiked(anyLong(), anyLong());
    }
}
