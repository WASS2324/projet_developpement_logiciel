package pdl.backend;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import pdl.backend.entities.User;
import pdl.backend.repositories.UserRepository;
import pdl.backend.repositories.CommentRepository;
import pdl.backend.services.UserService;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.jdbc.DataSourceTransactionManagerAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;

@SpringBootTest
@AutoConfigureMockMvc
@WithMockUser("testUser")
@EnableAutoConfiguration(exclude = { DataSourceAutoConfiguration.class,
		DataSourceTransactionManagerAutoConfiguration.class, HibernateJpaAutoConfiguration.class })
public class ImageControllerTests {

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

	@Test
	public void getImageShouldReturnSuccess() throws Exception {
		when(imageDAO.retrieve(0)).thenReturn(Optional.ofNullable(image));
		when(image.getName()).thenReturn("test.jpeg");
		when(image.getData()).thenReturn(new byte[]{1, 2, 3});
		this.mockMvc.perform(get("/images/0")).andExpect(status().isOk());
		verify(imageDAO).retrieve(0);
	}

	@Test
	public void getImageShouldReturnNotFound() throws Exception {
		when(imageDAO.retrieve(999)).thenReturn(Optional.empty());
		this.mockMvc.perform(get("/images/999")).andExpect(status().isNotFound());
		verify(imageDAO).retrieve(999);
	}

	@Test
	public void addImageShouldReturnSuccessJpeg() throws Exception {
		MockMultipartFile file = new MockMultipartFile(
				"file",
				"test.jpeg",
				"image/jpeg",
				"dummy".getBytes());

		doNothing().when(imageDAO).create(any(Image.class));

		mockMvc.perform(
				MockMvcRequestBuilders.multipart("/images").file(file).with(csrf()))
				.andExpect(status().isCreated());

		verify(imageDAO).create(any(Image.class));
	}

	@Test
	public void addImageShouldReturnSuccessPng() throws Exception {
		MockMultipartFile file = new MockMultipartFile(
				"file",
				"test.png",
				"image/png",
				"dummy".getBytes());

		doNothing().when(imageDAO).create(any(Image.class));

		mockMvc.perform(
				MockMvcRequestBuilders.multipart("/images").file(file).with(csrf()))
				.andExpect(status().isCreated());

		verify(imageDAO, atLeastOnce()).create(any(Image.class));
	}

	@Test
	public void addImageShouldReturnUnsupportedMediaType() throws Exception {
		MockMultipartFile file = new MockMultipartFile(
				"file",
				"test.txt",
				"text/plain",
				"dummy".getBytes());

		mockMvc.perform(
				MockMvcRequestBuilders.multipart("/images").file(file).with(csrf()))
				.andExpect(status().isUnsupportedMediaType());

		verify(imageDAO, never()).create(any(Image.class));
	}

	@Test
	public void deleteImagesShouldReturnMethodNotAllowed() throws Exception {
		mockMvc.perform(delete("/images").with(csrf()))
				.andExpect(status().isMethodNotAllowed());
	}

	@Test
	public void deleteImageShouldReturnNotFound() throws Exception {
		when(imageDAO.retrieve(999L)).thenReturn(Optional.empty());

		mockMvc.perform(delete("/images/999").with(csrf()))
				.andExpect(status().isNotFound());

		verify(imageDAO).retrieve(999L);
		verify(imageDAO, never()).delete(any(Image.class));
	}

	@Test
	public void deleteImageShouldReturnSuccess() throws Exception {
		when(imageDAO.retrieve(0L)).thenReturn(Optional.ofNullable(image));
		when(image.getUserId()).thenReturn(1L); // Le créateur de l'image est le testUser (id=1L)
		doNothing().when(imageDAO).delete(image);

		mockMvc.perform(delete("/images/0").with(csrf()))
				.andExpect(status().isNoContent());

		verify(imageDAO).retrieve(0L);
		verify(imageDAO).delete(image);
	}

	@Test
	public void getImageListShouldReturnSuccess() throws Exception {
		when(imageDAO.retrieveAll()).thenReturn(new ArrayList<>());

		mockMvc.perform(get("/images"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));

		verify(imageDAO).retrieveAll();
	}

	@Test
	public void addingKeywordByOwnerShouldReturnSuccess() throws Exception {
		when(imageDAO.retrieve(0L)).thenReturn(Optional.ofNullable(image));
		when(image.getUserId()).thenReturn(1L); // Le créateur de l'image est le testUser (id=1L)
		doNothing().when(imageDAO).addKeyword(0L, "nature");

		mockMvc.perform(
				MockMvcRequestBuilders.put("/images/0/keywords")
						.param("tag", "nature")
						.with(csrf()))
				.andExpect(status().isNoContent());

		verify(imageDAO).addKeyword(0L, "nature");
		verify(imageDAO).retrieve(0L);
	}

	@Test
	public void addingKeywordByNotOwnerShouldReturnForbidden() throws Exception {
		when(imageDAO.retrieve(0L)).thenReturn(Optional.ofNullable(image));
		when(image.getUserId()).thenReturn(2L); // L'image appartient à ID=2, alors que testUser est ID=1

		mockMvc.perform(
				MockMvcRequestBuilders.put("/images/0/keywords")
						.param("tag", "nature")
						.with(csrf()))
				.andExpect(status().isForbidden());

		verify(imageDAO, never()).addKeyword(anyLong(), anyString());
		verify(imageDAO).retrieve(0L);
	}

	@Test
	public void addingKeywordToNonExistentImageShouldReturnNotFound() throws Exception {
		when(imageDAO.retrieve(999L)).thenReturn(Optional.empty());

		mockMvc.perform(
				MockMvcRequestBuilders.put("/images/999/keywords")
						.param("tag", "nature")
						.with(csrf()))
				.andExpect(status().isNotFound());

		verify(imageDAO).retrieve(999L);
		verify(imageDAO, never()).addKeyword(anyLong(), anyString());
	}

	// --- Tests suppression de keyword ---

	@Test
	public void removingKeywordByOwnerShouldReturnSuccess() throws Exception {
		when(imageDAO.retrieve(0L)).thenReturn(Optional.ofNullable(image));
		when(image.getUserId()).thenReturn(1L);
		when(image.getKeywords()).thenReturn(new ArrayList<>(List.of("nature")));
		doNothing().when(imageDAO).removeKeyword(0L, "nature");

		mockMvc.perform(
				MockMvcRequestBuilders.delete("/images/0/keywords")
						.param("tag", "nature")
						.with(csrf()))
				.andExpect(status().isNoContent());

		verify(imageDAO).removeKeyword(0L, "nature");
		verify(imageDAO).retrieve(0L);
	}

	@Test
	public void removingKeywordByNotOwnerShouldReturnForbidden() throws Exception {
		when(imageDAO.retrieve(0L)).thenReturn(Optional.ofNullable(image));
		when(image.getUserId()).thenReturn(2L); // L'image appartient à ID=2, testUser est ID=1

		mockMvc.perform(
				MockMvcRequestBuilders.delete("/images/0/keywords")
						.param("tag", "nature")
						.with(csrf()))
				.andExpect(status().isForbidden());

		verify(imageDAO, never()).removeKeyword(anyLong(), anyString());
	}

	@Test
	public void removingNonExistentKeywordShouldReturnBadRequest() throws Exception {
		when(imageDAO.retrieve(0L)).thenReturn(Optional.ofNullable(image));
		when(image.getUserId()).thenReturn(1L);
		when(image.getKeywords()).thenReturn(new ArrayList<>()); // liste vide — le keyword n'existe pas

		mockMvc.perform(
				MockMvcRequestBuilders.delete("/images/0/keywords")
						.param("tag", "nature")
						.with(csrf()))
				.andExpect(status().isBadRequest());

		verify(imageDAO, never()).removeKeyword(anyLong(), anyString());
	}

	@Test
	public void removingKeywordFromNonExistentImageShouldReturnNotFound() throws Exception {
		when(imageDAO.retrieve(999L)).thenReturn(Optional.empty());

		mockMvc.perform(
				MockMvcRequestBuilders.delete("/images/999/keywords")
						.param("tag", "nature")
						.with(csrf()))
				.andExpect(status().isNotFound());

		verify(imageDAO).retrieve(999L);
		verify(imageDAO, never()).removeKeyword(anyLong(), anyString());
	}
}
