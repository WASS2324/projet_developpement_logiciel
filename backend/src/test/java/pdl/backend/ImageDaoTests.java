package pdl.backend;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.PreparedStatementCreator;
import org.springframework.jdbc.support.KeyHolder;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;

import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doAnswer;

public class ImageDaoTests {

    private String originalImageDir;

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private ImageDao imageDao;

    @BeforeEach
    public void setup() {
        originalImageDir = ImageDao.IMAGE_DIR;
        MockitoAnnotations.openMocks(this);
        // Mock the JdbcTemplate behavior so it doesn't crash during afterPropertiesSet
        when(jdbcTemplate.query(anyString(), any(RowMapper.class))).thenReturn(List.of());
        
        java.util.concurrent.atomic.AtomicLong idCounter = new java.util.concurrent.atomic.AtomicLong(1);
        doAnswer(invocation -> {
            KeyHolder keyHolder = invocation.getArgument(1);
            keyHolder.getKeyList().add(java.util.Map.of("id", idCounter.getAndIncrement()));
            return 1;
        }).when(jdbcTemplate).update(any(PreparedStatementCreator.class), any(KeyHolder.class));
    }

    @AfterEach
    public void teardown() {
        ImageDao.IMAGE_DIR = originalImageDir;
    }

    @Test
    public void testFolderDoesNotExistThrowsException() {
        // Given an invalid folder
        ImageDao.IMAGE_DIR = "un_dossier_qui_nexiste_pas_12345/";
        
        // When we call afterPropertiesSet
        RuntimeException exception = assertThrows(RuntimeException.class, () -> {
            imageDao.afterPropertiesSet();
        });
        
        // Then an explicit exception is thrown
        assertTrue(exception.getMessage().contains("Le dossier images n'existe pas"));
    }

    /**
     * Creates real image bytes for the given format ("png" or "jpeg") so that
     * BoofCVEvaluator can successfully read them and compute descriptors.
     */
    private byte[] createImageBytes(String format) throws Exception {
        BufferedImage img = new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB);
        img.setRGB(0, 0, Color.RED.getRGB());
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(img, format, baos);
        return baos.toByteArray();
    }

    @Test
    public void testOnlyValidImagesAreIndexed(@TempDir Path tempDir) throws Exception {
        // Given a temporary folder with mixed file types
        ImageDao.IMAGE_DIR = tempDir.toString() + "/";

        // Create valid images using real image bytes so BoofCVEvaluator can parse them
        Files.write(tempDir.resolve("valid2.png"), createImageBytes("png"));
        Files.write(tempDir.resolve("valid3.jpeg"), createImageBytes("jpeg"));

        // Create invalid files
        Files.write(tempDir.resolve("invalid1.txt"), "This is a text file".getBytes());
        Files.write(tempDir.resolve("invalid2.pdf"), "Fake PDF".getBytes());
        Files.write(tempDir.resolve("test.JPG"), createImageBytes("jpeg"));
        
        // Execute initialization
        imageDao.afterPropertiesSet();
        
        // Retrieve the populated cache
        List<Image> retrieved = imageDao.retrieveAll();
        
        // Verify that only valid images are in the map (3 lowercase + 1 uppercase = 4)
        assertEquals(2, retrieved.size(), "Il ne devrait y avoir que 2 images indexées");
        
        // Assert invalid files are not in the list
        boolean hasTxt = retrieved.stream().anyMatch(img -> img.getName().endsWith(".txt"));
        boolean hasPdf = retrieved.stream().anyMatch(img -> img.getName().endsWith(".pdf"));
        
        assertFalse(hasTxt, "Les fichiers texte (.txt) ne doivent pas être indexés");
        assertFalse(hasPdf, "Les fichiers PDF (.pdf) ne doivent pas être indexés");
    }
}
