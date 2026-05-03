package pdl.backend;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.PreparedStatement;
import java.util.*;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import com.pgvector.PGvector;
import lombok.extern.slf4j.Slf4j;

/**
 * Data Access Object (DAO) for image management.
 * <p>
 * Handles persistence in the database (PostgreSQL) and file storage on disk.
 * Also maintains an in-memory cache (HashMap) to speed up reads.
 */
@Repository
@Slf4j
public class ImageDao implements Dao<Image>, InitializingBean {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // In-memory cache (HashMap)
    private final Map<Long, Image> images = new HashMap<>();

    // Storage directory for image files (relative to the server launch directory)
    public static String IMAGE_DIR = "images/";

    /**
     * Called by Spring after bean construction.
     * <p>
     * This method:
     * - creates required tables (`images`, `image_keywords`) and attempts to enable
     *   the pgvector extension,
     * - loads images already present on disk into the in-memory cache,
     * - automatically indexes new files found in the images directory.
     *
     * @throws Exception if an error occurs during initialization
     */
    @Override
    public void afterPropertiesSet() throws Exception {

        // ==========================================================================================
        // STEP 1 — Ensure the database tables exist, create them if needed
        // ==========================================================================================
        // INFO: BoofCV vs pgvector
        // - BoofCV: the "math engine". Reads image pixels and extracts feature vectors.
        // - pgvector: the "storage engine". A PostgreSQL extension that stores large
        //   vectors and performs ultra-fast nearest-neighbor searches (similarity search).
        // Both work together.
        try {
            jdbcTemplate.execute("CREATE EXTENSION IF NOT EXISTS vector");
        } catch (Exception e) {
            log.warn("Could not create 'vector' extension (requires admin privileges). Vector-related errors may occur if not already installed.");
        }

        jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS images (" +
                        "id bigserial PRIMARY KEY, " +
                        "name character varying(255), " +
                        "type character varying(50), " +
                        "size bigint, " +
                        "width int, " +
                        "height int, " +
                        "rgb_desc vector(512), " +
                        "hsv_desc vector(64), " +
                        "grad_desc vector(18), " +
                        "ai_desc vector(1000), " +
                        "user_id bigint REFERENCES users(id) ON DELETE CASCADE" +
                        ")"
        );

        // Ensure ai_desc column exists even if table was created in an older version
        try {
            jdbcTemplate.execute("ALTER TABLE images ADD COLUMN IF NOT EXISTS ai_desc vector(1000)");
        } catch (Exception e) {
            log.warn("Note: could not add ai_desc column (it may already exist or privileges are insufficient).");
        }

        jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS image_keywords (image_id bigint REFERENCES images(id) ON DELETE CASCADE, keyword character varying(255), PRIMARY KEY(image_id, keyword))");
        jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS user_favorites (user_id bigint REFERENCES users(id) ON DELETE CASCADE, image_id bigint REFERENCES images(id) ON DELETE CASCADE, PRIMARY KEY (user_id, image_id))");
        jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS comments (id bigserial PRIMARY KEY, image_id bigint REFERENCES images(id) ON DELETE CASCADE, user_id bigint REFERENCES users(id) ON DELETE CASCADE, content text NOT NULL, created_at timestamp DEFAULT CURRENT_TIMESTAMP)");

        // ==========================================================================================
        // STEP 2 — Verify the image storage directory exists
        // ==========================================================================================
        Path dirPath = Paths.get(IMAGE_DIR);
        if (!Files.exists(dirPath) || !Files.isDirectory(dirPath)) {
            throw new RuntimeException(
                    "Image directory does not exist at expected location: " + dirPath.toAbsolutePath());
        }

        // ==========================================================================================
        // STEP 3 — Rebuild the in-memory HashMap from the database
        // ==========================================================================================
        String sql = "SELECT * FROM images";

        List<Image> dbImages = jdbcTemplate.query(sql, (rs, rowNum) -> {
            long id = rs.getLong("id");
            String name = rs.getString("name");
            byte[] data = new byte[0];
            int width = rs.getInt("width");
            int height = rs.getInt("height");
            Long userId = rs.getObject("user_id", Long.class);

            // Read the binary file from disk for each database entry
            try {
                Path path = Paths.get(IMAGE_DIR + name);
                if (Files.exists(path)) {
                    data = Files.readAllBytes(path);
                }
            } catch (IOException e) {
                log.error("Error reading image file: {}", name, e);
            }

            Image img = new Image(name, data);

            // Restore the existing ID from the database (avoid re-generating it)
            try {
                Field idField = Image.class.getDeclaredField("id");
                Field wField = Image.class.getDeclaredField("width");
                Field hField = Image.class.getDeclaredField("height");
                idField.setAccessible(true);
                wField.setAccessible(true);
                hField.setAccessible(true);
                idField.set(img, id);
                wField.set(img, width);
                hField.set(img, height);
                img.setUserId(userId);
            } catch (Exception e) {
                log.error("Error accessing image fields (id/width/height)", e);
            }
            return img;
        });

        // Load keywords from image_keywords and attach them to each image in the list
        jdbcTemplate.query("SELECT image_id, keyword FROM image_keywords", (rs) -> {
            long imgId = rs.getLong("image_id");
            String keyword = rs.getString("keyword");
            for (Image img : dbImages) {
                if (img.getId() == imgId) {
                    img.getKeywords().add(keyword);
                    break;
                }
            }
        });

        // Populate the final cache (indexed by ID)
        images.clear();
        for (Image img : dbImages) {
            images.put(img.getId(), img);
        }

        // STEP 4 — Automatically index image files present in the directory
        try (java.util.stream.Stream<Path> stream = Files.list(dirPath)) {
            stream.filter(file -> !Files.isDirectory(file))
                    .forEach(file -> {
                        String filename = file.getFileName().toString();

                        // Skip files already indexed in the database
                        boolean alreadyIndexed = images.values().stream()
                                .anyMatch(img -> img.getName().equals(filename));

                        if (!alreadyIndexed) {
                            String lowerName = filename.toLowerCase();
                            if (lowerName.endsWith(".jpeg") || lowerName.endsWith(".png")) {
                                try {
                                    byte[] data = Files.readAllBytes(file);
                                    Image newImg = new Image(filename, data);

                                    // Insert into the database and cache only (file already on disk)
                                    indexExistingFile(newImg);
                                    log.info("Auto-indexed image: {} (new ID: {})", filename, newImg.getId());
                                } catch (IOException e) {
                                    log.error("Error during auto-indexing of file: {}", filename, e);
                                }
                            }
                        }
                    });
        } catch (IOException e) {
            log.error("Error listing files for indexing", e);
        }
    }

    /**
     * Creates a new image:
     * - saves the binary file to the storage directory,
     * - computes features (dimensions, feature vectors),
     * - inserts the corresponding row into the database,
     * - updates the in-memory cache.
     *
     * @param img Image to create
     */
    @Override
    public void create(final Image img) {
        if (!isValidImageBytes(img.getData())) {
            throw new IllegalArgumentException(
                    "Invalid image data. Unsupported file format: " + img.getName());
        }

        // Save the binary file to disk before inserting into the database
        try (FileOutputStream fos = new FileOutputStream(getSafePath(img.getName()).toFile())) {
            fos.write(img.getData());
        } catch (IOException e) {
            log.error("Error writing file to disk: {}", img.getName(), e);
        }

        // Reuse the indexing method to avoid duplication
        indexExistingFile(img);
    }

    private void indexExistingFile(Image img) {
        int width = 0;
        int height = 0;

        // Extract image dimensions
        try {
            BufferedImage bimg = ImageIO.read(new ByteArrayInputStream(img.getData()));
            if (bimg != null) {
                width = bimg.getWidth();
                height = bimg.getHeight();
            }
        } catch (IOException e) {
            log.error("Error reading image dimensions (ImageIO): {}", img.getName(), e);
        }

        // Extract feature descriptors using BoofCV
        float[] rgb = BoofCVEvaluator.getRGBHistogram(img.getData());
        float[] hsv = BoofCVEvaluator.getHSVHistogram(img.getData());
        float[] grad = BoofCVEvaluator.getGradientHistogram(img.getData());
        float[] aiDesc = AIEvaluator.getAIVector(img.getData());

        if (rgb.length == 0 || hsv.length == 0 || grad.length == 0) {
            log.warn("File skipped — not a readable image: {}", img.getName());
            return;
        }

        String sql = "INSERT INTO images (name, type, size, width, height, rgb_desc, hsv_desc, grad_desc, ai_desc, user_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        // Final variables for the JDBC thread
        final int w = width;
        final int h = height;

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});
            ps.setString(1, img.getName());
            String contentType = img.getName().toLowerCase().endsWith(".png") ? "image/png" : "image/jpeg";
            ps.setString(2, contentType);
            ps.setLong(3, img.getData().length);
            ps.setInt(4, w);
            ps.setInt(5, h);
            ps.setObject(6, new PGvector(rgb));
            ps.setObject(7, new PGvector(hsv));
            ps.setObject(8, new PGvector(grad));
            ps.setObject(9, new PGvector(aiDesc));
            ps.setObject(10, img.getUserId());
            return ps;
        }, keyHolder);

        // Retrieve the auto-generated ID from the database
        Number key = keyHolder.getKey();
        long newId = (key != null) ? key.longValue() : -1;

        // Update the Java object with the new ID via reflection
        try {
            Field idField = Image.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(img, newId);
        } catch (Exception e) {
            log.error("Error assigning ID to image object", e);
        }

        // Add to cache for immediate access
        images.put(img.getId(), img);
    }

    /**
     * Retrieves an image by its ID from the in-memory cache.
     *
     * @param id Image identifier
     * @return Optional containing the image if found, empty otherwise
     */
    @Override
    public Optional<Image> retrieve(final long id) {
        return Optional.ofNullable(images.get(id));
    }

    /**
     * Retrieves all images present in the in-memory cache.
     *
     * @return list of all images
     */
    @Override
    public List<Image> retrieveAll() {
        return new ArrayList<>(images.values());
    }

    /**
     * Deletes an image:
     * - removes the row from the database,
     * - deletes the file from disk,
     * - removes the entry from the in-memory cache.
     *
     * @param img Image to delete
     */
    @Override
    public void delete(final Image img) {
        // Delete from database
        jdbcTemplate.update("DELETE FROM images WHERE id = ?", img.getId());

        // Delete file from disk
        try {
            Files.deleteIfExists(Paths.get(IMAGE_DIR + img.getName()));
        } catch (IOException e) {
            log.error("Error deleting image file: {}", img.getName(), e);
        }

        // Remove from cache
        images.remove(img.getId());
    }

    /**
     * Updates an image (not implemented in this version).
     *
     * @param img    Updated image
     * @param params Update parameters (unused)
     */
    @Override
    public void update(final Image img, final String[] params) {
        // Not implemented
    }

    /**
     * Adds a keyword to an image in the database and in the cache.
     *
     * @param id      Image identifier
     * @param keyword Keyword to add
     */
    public void addKeyword(long id, String keyword) {
        Image img = images.get(id);
        if (img != null && !img.getKeywords().contains(keyword)) {
            jdbcTemplate.update("INSERT INTO image_keywords (image_id, keyword) VALUES (?, ?)", id, keyword);
            img.getKeywords().add(keyword);
        }
    }

    /**
     * Removes a keyword from an image.
     *
     * @param id      Image identifier
     * @param keyword Keyword to remove
     */
    public void removeKeyword(long id, String keyword) {
        Image img = images.get(id);
        if (img != null && img.getKeywords().contains(keyword)) {
            jdbcTemplate.update("DELETE FROM image_keywords WHERE image_id = ? AND keyword = ?", id, keyword);
            img.getKeywords().remove(keyword);
        }
    }

    /**
     * Retrieves all distinct keywords stored in the database.
     *
     * @return List of keywords
     */
    public List<String> getAllKeywords() {
        return jdbcTemplate.queryForList("SELECT DISTINCT keyword FROM image_keywords ORDER BY keyword", String.class);
    }

    /**
     * In-memory search based on provided criteria (name, format, keywords, size).
     *
     * @param name     Filter on filename (contains)
     * @param size     Filter on width or height (exact match)
     * @param format   Filter on extension/type (e.g. "png")
     * @param keywords List of keywords that must all be present
     * @return list of images matching the criteria
     */
    public List<Image> search(String name, String size, String format, List<String> keywords) {
        return images.values().stream().filter(img -> {
            if (name != null && !name.isEmpty() && !img.getName().toLowerCase().contains(name.toLowerCase())) {
                return false;
            }
            if (format != null && !format.isEmpty() && !img.getName().toLowerCase().endsWith(format.toLowerCase())) {
                return false;
            }
            if (keywords != null && !keywords.isEmpty()) {
                if (!img.getKeywords().containsAll(keywords)) {
                    return false;
                }
            }
            if (size != null && !size.isEmpty()) {
                // Direct attribute lookup from cache (very fast)
                String w = String.valueOf(img.getWidth());
                String h = String.valueOf(img.getHeight());
                if (!size.equals(w) && !size.equals(h)) {
                    return false;
                }
            }
            return true;
        }).collect(Collectors.toList());
    }

    /**
     * Finds the images most similar to the given image using a feature descriptor vector.
     *
     * @param id             Reference image identifier
     * @param limit          Maximum number of results to return
     * @param descriptorType "rgb", "hsv", "gradient", or "ai"
     * @return List of maps [id, distance] sorted by proximity
     */
    public List<Map<String, Object>> getSimilarImages(long id, int limit, String descriptorType) {
        String column;
        // Cosine distance (<=>) for AI vectors, Euclidean (<->) for color histograms
        String operator = descriptorType.equalsIgnoreCase("ai") ? "<=>" : "<->";

        switch (descriptorType.toLowerCase()) {
            case "rgb": column = "rgb_desc"; break;
            case "hsv": column = "hsv_desc"; break;
            case "gradient": column = "grad_desc"; break;
            case "ai": column = "ai_desc"; break;
            default: throw new IllegalArgumentException("Unknown descriptor type");
        }

        // L'opérateur <-> de pgvector calcule la distance mathématique la plus courte
        String sql = "SELECT id, " + column + " " + operator + " (SELECT " + column + " FROM images WHERE id = ?) AS distance " +
                "FROM images WHERE id != ? " +
                "ORDER BY distance ASC LIMIT ?";

        return jdbcTemplate.queryForList(sql, id, id, limit);
    }

    /**
     * Finds the images closest to a given vector (used for ROI search).
     *
     * @param vector         Feature vector to compare against
     * @param limit          Maximum number of results to return
     * @param descriptorType "rgb", "hsv", "gradient", or "ai"
     * @return List of maps [id, distance] sorted by proximity
     */
    public List<Map<String, Object>> getSimilarImagesByVector(float[] vector, int limit, String descriptorType) {
        String column = switch (descriptorType.toLowerCase()) {
            case "rgb" -> "rgb_desc";
            case "hsv" -> "hsv_desc";
            case "gradient" -> "grad_desc";
            case "ai" -> "ai_desc";
            default -> throw new IllegalArgumentException("Unknown descriptor type");
        };

        // Same distance logic for ROI-based search
        String operator = descriptorType.equalsIgnoreCase("ai") ? "<=>" : "<->";

        String sql = "SELECT id, " + column + " " + operator + " ? AS distance FROM images ORDER BY distance ASC LIMIT ?";

        return jdbcTemplate.queryForList(sql, new PGvector(vector), limit);
    }

    public void addLike(long userId, long imageId) {
        jdbcTemplate.update("INSERT INTO user_favorites (user_id, image_id) VALUES (?, ?) ON CONFLICT DO NOTHING",
                userId, imageId);
    }

    public void removeLike(long userId, long imageId) {
        jdbcTemplate.update("DELETE FROM user_favorites WHERE user_id = ? AND image_id = ?", userId, imageId);
    }

    public boolean isLiked(long userId, long imageId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM user_favorites WHERE user_id = ? AND image_id = ?", Integer.class, userId,
                imageId);
        return count != null && count > 0;
    }

    public long getLikeCount(long imageId) {
        Long count = jdbcTemplate.queryForObject("SELECT count(*) FROM user_favorites WHERE image_id = ?", Long.class,
                imageId);
        return count != null ? count : 0;
    }

    /**
     * Retrieves the list of images liked by a given user.
     *
     * @param userId User identifier
     * @return List of Image objects
     */
    public List<Image> getLikedImages(long userId) {
        String sql = "SELECT image_id FROM user_favorites WHERE user_id = ?";
        List<Long> likedIds = jdbcTemplate.queryForList(sql, Long.class, userId);
        return likedIds.stream()
                .map(images::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
    }

    public boolean isValidImageBytes(byte[] data) {
        if (data == null || data.length < 4) {
            // First security barrier: no data or too little (JPEG and PNG are at least 4 bytes)
            return false;
        }

        // JPEG magic bytes: FF D8 FF
        if (data[0] == (byte) 0xFF && data[1] == (byte) 0xD8 && data[2] == (byte) 0xFF) {
            return true;
        }
        // PNG magic bytes: 89 50 4E 47
        if (data[0] == (byte) 0x89 && data[1] == (byte) 0x50 && data[2] == (byte) 0x4E && data[3] == (byte) 0x47) {
            return true;
        }
        return false;
    }

    private java.nio.file.Path getSafePath(String filename) {
        // Normalize the path to prevent directory traversal attacks
        java.nio.file.Path base = java.nio.file.Paths.get(IMAGE_DIR).toAbsolutePath().normalize();
        java.nio.file.Path resolved = base.resolve(filename).normalize();
        if (!resolved.startsWith(base)) {
            throw new SecurityException("Attempt to access path outside allowed directory: " + filename);
        }
        return resolved;
    }
}
