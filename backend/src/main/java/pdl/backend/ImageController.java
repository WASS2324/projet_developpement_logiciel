package pdl.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.core.Authentication;
import lombok.extern.slf4j.Slf4j;
import pdl.backend.entities.User;
import pdl.backend.repositories.UserRepository;
import java.util.Optional;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Main REST controller handling CRUD operations and processing on images.
 */
@RestController
@Slf4j
public class ImageController {

  @Autowired
  private ObjectMapper mapper;

  private final ImageDao imageDao;
  private final UserRepository userRepository;

  @Autowired
  public ImageController(ImageDao imageDao, UserRepository userRepository) {
    this.imageDao = imageDao;
    this.userRepository = userRepository;
  }

  /**
   * Returns the binary data of an image.
   * <p>
   * The path variable uses a regex so only numeric IDs are accepted.
   *
   * @param id Image identifier
   * @return ResponseEntity containing the binary stream (image/jpeg or image/png),
   *         or 404 if the image does not exist
   */
  @RequestMapping(value = "/images/{id:[0-9]+}", method = RequestMethod.GET, produces = { MediaType.IMAGE_JPEG_VALUE,
      MediaType.IMAGE_PNG_VALUE })
  public ResponseEntity<?> getImage(@PathVariable long id) {
    return imageDao.retrieve(id)
        .map(image -> ResponseEntity
            .ok()
            .contentType(image.getName().toLowerCase().endsWith(".png") ? MediaType.IMAGE_PNG
                : MediaType.IMAGE_JPEG)
            .body(image.getData()))
        .orElseGet(() -> ResponseEntity.notFound().build());
  }

  /**
   * Deletes an image (database + disk file).
   *
   * @param id             Image identifier to delete
   * @param authentication Current authentication context
   * @return 204 if deleted, 404 if not found, 403 if the user does not own the image
   */
  @RequestMapping(value = "/images/{id}", method = RequestMethod.DELETE)
  public ResponseEntity<?> deleteImage(@PathVariable long id, Authentication authentication) {
    if (authentication == null)
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

    Optional<User> userOpt = userRepository.findByUsername(authentication.getName());
    if (!userOpt.isPresent())
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    User user = userOpt.get();

    return imageDao.retrieve(id)
        .map(image -> {
          if (image.getUserId() == null || !image.getUserId().equals(user.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
          }
          imageDao.delete(image);
          return ResponseEntity.noContent().build();
        })
        .orElseGet(() -> ResponseEntity.notFound().build());
  }

  /**
   * Uploads an image (JPEG/PNG) via a multipart form.
   *
   * @param file               File sent by the client
   * @param redirectAttributes Unused (required by Spring Multipart)
   * @param authentication     Current authentication context
   * @return 201 if created, 415 if media type is unsupported, 500 on internal error
   */
  @RequestMapping(value = "/images", method = RequestMethod.POST)
  public ResponseEntity<?> addImage(@RequestParam MultipartFile file,
      RedirectAttributes redirectAttributes, Authentication authentication) {
    if (authentication == null || !authentication.isAuthenticated()) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    if (!MediaType.IMAGE_JPEG_VALUE.equals(file.getContentType())
        && !MediaType.IMAGE_PNG_VALUE.equals(file.getContentType())) {
      return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).build();
    }

    try {
      Optional<User> userOpt = userRepository.findByUsername(authentication.getName());
      if (!userOpt.isPresent())
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
      User user = userOpt.get();

      // Extract the original filename
      String originalName = file.getOriginalFilename();
      if (originalName == null || originalName.isBlank()) {
        return ResponseEntity.badRequest().body("Invalid filename");
      }
      // Strip any path component, keep only the final filename
      String safeName = java.nio.file.Paths.get(originalName).getFileName().toString();

      // Binary validation via magic bytes
      if (!imageDao.isValidImageBytes(file.getBytes())) {
        log.warn("Upload attempt with invalid file by {}", user.getUsername());
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
            .body("Invalid file signature (magic bytes check failed)");
      }

      Image img = new Image(safeName, file.getBytes());
      img.setUserId(user.getId());

      log.info("Uploading image {} ({} bytes) by {}", safeName, img.getData().length, user.getUsername());
      imageDao.create(img);
      return ResponseEntity.status(HttpStatus.CREATED).build();
    } catch (Exception e) {
      log.error("Error during image upload", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  /**
   * Returns the list of all images with their keywords.
   *
   * @return JSON list of {id, name, keywords[]}
   */
  @RequestMapping(value = "/images", method = RequestMethod.GET, produces = "application/json; charset=UTF-8")
  @ResponseBody
  public ArrayNode getImageList() {
    ArrayNode nodes = mapper.createArrayNode();

    imageDao.retrieveAll().forEach(img -> {
      com.fasterxml.jackson.databind.node.ObjectNode obj = nodes.addObject();
      obj.put("id", img.getId());
      obj.put("name", img.getName());
      obj.put("userId", img.getUserId());

      ArrayNode keywordsNode = mapper.createArrayNode();
      img.getKeywords().forEach(keywordsNode::add);
      obj.set("keywords", keywordsNode);
    });

    return nodes;
  }

  /**
   * Returns the list of images belonging to the authenticated user.
   * <p>
   * Returns 401 UNAUTHORIZED if the user is not authenticated.
   * Returns 200 OK with a JSON array of the user's images.
   *
   * @param authentication Current authentication context
   * @return JSON list of {id, name, keywords[]}
   */
  @RequestMapping(value = "/images/mine", method = RequestMethod.GET, produces = "application/json; charset=UTF-8")
  @ResponseBody
  public ResponseEntity<?> getUserImages(Authentication authentication) {
    if (authentication == null || !authentication.isAuthenticated()) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    Optional<User> userOpt = userRepository.findByUsername(authentication.getName());
    if (!userOpt.isPresent()) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
    User user = userOpt.get();

    ArrayNode nodes = mapper.createArrayNode();
    imageDao.retrieveAll().stream()
        .filter(img -> img.getUserId() != null && img.getUserId().equals(user.getId()))
        .forEach(img -> {
          com.fasterxml.jackson.databind.node.ObjectNode obj = nodes.addObject();
          obj.put("id", img.getId());
          obj.put("name", img.getName());
          obj.put("userId", img.getUserId());

          ArrayNode keywordsNode = mapper.createArrayNode();
          img.getKeywords().forEach(keywordsNode::add);
          obj.set("keywords", keywordsNode);
        });

    return ResponseEntity.ok(nodes);
  }

  /**
   * Returns the list of images liked by the authenticated user.
   *
   * @param authentication Current authentication context
   * @return JSON list of {id, name, keywords[]}
   */
  @RequestMapping(value = "/images/favorites", method = RequestMethod.GET, produces = "application/json; charset=UTF-8")
  @ResponseBody
  public ResponseEntity<?> getLikedImages(Authentication authentication) {
    if (authentication == null || !authentication.isAuthenticated()) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    Optional<User> userOpt = userRepository.findByUsername(authentication.getName());
    if (!userOpt.isPresent()) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
    User user = userOpt.get();

    ArrayNode nodes = mapper.createArrayNode();
    imageDao.getLikedImages(user.getId()).forEach(img -> {
      com.fasterxml.jackson.databind.node.ObjectNode obj = nodes.addObject();
      obj.put("id", img.getId());
      obj.put("name", img.getName());

      ArrayNode keywordsNode = mapper.createArrayNode();
      img.getKeywords().forEach(keywordsNode::add);
      obj.set("keywords", keywordsNode);
    });

    return ResponseEntity.ok(nodes);
  }

  /**
   * Returns metadata (dimensions, keywords, etc.) for a given image.
   *
   * @param id Image identifier
   * @return JSON describing the image, or 404 if not found
   */
  @RequestMapping(value = "/images/{id}/metadata", method = RequestMethod.GET, produces = "application/json; charset=UTF-8")
  public ResponseEntity<?> getImageMetadata(@PathVariable long id) {
    return imageDao.retrieve(id).map(img -> {
      try {
        BufferedImage bimg = ImageIO.read(new ByteArrayInputStream(img.getData()));
        String size = (bimg != null) ? bimg.getWidth() + "*" + bimg.getHeight() : img.getData().length + " bytes";

        com.fasterxml.jackson.databind.node.ObjectNode metadata = mapper.createObjectNode();
        metadata.put("Name", img.getName());
        metadata.put("Type", MediaType.IMAGE_JPEG_VALUE);
        metadata.put("Size", size);

        ArrayNode keywordsNode = metadata.putArray("Keywords");
        img.getKeywords().forEach(keywordsNode::add);

        return ResponseEntity.ok(metadata);
      } catch (Exception e) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
      }
    }).orElseGet(() -> ResponseEntity.notFound().build());
  }

  /**
   * Adds a keyword to an existing image.
   *
   * @param id             Image identifier
   * @param tag            Keyword to add
   * @param authentication Current authentication context
   * @return 204 if the keyword was added, 404 if the image does not exist,
   *         403 if the user does not own the image
   */
  @RequestMapping(value = "/images/{id}/keywords", method = RequestMethod.PUT)
  public ResponseEntity<?> addKeyword(@PathVariable long id, @RequestParam("tag") String tag,
      Authentication authentication) {
    if (authentication == null)
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

    Optional<User> userOpt = userRepository.findByUsername(authentication.getName());
    if (!userOpt.isPresent())
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    User user = userOpt.get();

    Optional<Image> imgOpt = imageDao.retrieve(id);
    if (!imgOpt.isPresent()) {
      return ResponseEntity.notFound().build();
    }
    Image img = imgOpt.get();

    if (img.getUserId() == null || !img.getUserId().equals(user.getId())) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    imageDao.addKeyword(id, tag);
    return ResponseEntity.noContent().build();
  }

  /**
   * Removes a keyword associated with an image.
   *
   * @param id             Image identifier
   * @param tag            Keyword to remove
   * @param authentication Current authentication context
   * @return 204 if removed, 400 if the keyword does not exist, 404 if the image does not exist,
   *         403 if the user does not own the image
   */
  @RequestMapping(value = "/images/{id}/keywords", method = RequestMethod.DELETE)
  public ResponseEntity<?> removeKeyword(@PathVariable long id, @RequestParam("tag") String tag,
      Authentication authentication) {
    if (authentication == null)
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();

    Optional<User> userOpt = userRepository.findByUsername(authentication.getName());
    if (!userOpt.isPresent())
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    User user = userOpt.get();

    return imageDao.retrieve(id).map(img -> {
      if (img.getUserId() == null || !img.getUserId().equals(user.getId())) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
      }
      if (!img.getKeywords().contains(tag)) {
        return ResponseEntity.badRequest().build();
      }
      imageDao.removeKeyword(id, tag);
      return ResponseEntity.noContent().build();
    }).orElseGet(() -> ResponseEntity.notFound().build());
  }

  /**
   * Returns all distinct keywords stored in the database.
   *
   * @return list of keywords
   */
  @RequestMapping(value = "/images/keywords", method = RequestMethod.GET, produces = "application/json; charset=UTF-8")
  @ResponseBody
  public List<String> getAllKeywords() {
    return imageDao.getAllKeywords();
  }

  /**
   * Searches images by ID, name, and/or keyword according to the provided options.
   *
   * @param body Map containing:
   *             - query: search string
   *             - searchId: boolean (search by ID)
   *             - searchName: boolean (search by name)
   *             - searchKeyword: boolean (search by keyword)
   * @return List of image IDs matching the criteria
   */
  @RequestMapping(value = "/images/search", method = RequestMethod.POST, consumes = "application/json", produces = "application/json; charset=UTF-8")
  public ResponseEntity<?> searchImages(@RequestBody Map<String, Object> body) {
    String query = body.getOrDefault("query", "").toString().trim();
    boolean searchId = Boolean.TRUE.equals(body.get("searchId"));
    boolean searchName = Boolean.TRUE.equals(body.get("searchName"));
    boolean searchKeyword = Boolean.TRUE.equals(body.get("searchKeyword"));

    // If the query is empty, return all images
    if (query.isEmpty()) {
      ArrayNode nodes = mapper.createArrayNode();
      imageDao.retrieveAll().forEach(img -> nodes.add(img.getId()));
      return ResponseEntity.ok(nodes);
    }

    // Filter images according to the selected criteria
    List<Image> allImages = imageDao.retrieveAll();
    List<Long> matchedIds = allImages.stream().filter(img -> {
      // Search by ID
      if (searchId) {
        try {
          long queryId = Long.parseLong(query);
          if (img.getId() == queryId)
            return true;
        } catch (NumberFormatException ignored) {
        }
      }
      // Search by name
      if (searchName && img.getName() != null &&
          img.getName().toLowerCase().contains(query.toLowerCase())) {
        return true;
      }
      // Search by keyword
      if (searchKeyword && img.getKeywords() != null) {
        return img.getKeywords().stream()
            .anyMatch(kw -> kw.toLowerCase().contains(query.toLowerCase()));
      }
      return false;
    }).map(Image::getId).collect(Collectors.toList());

    ArrayNode nodes = mapper.createArrayNode();
    matchedIds.forEach(nodes::add);
    return ResponseEntity.ok(nodes);
  }

  /**
   * Returns the images most similar to a given image, using feature vectors
   * stored in PostgreSQL via pgvector.
   *
   * @param id         Reference image identifier
   * @param number     Maximum number of results to return
   * @param descriptor Descriptor type to use (rgb, hsv, gradient, ai)
   * @return JSON list of {id, score} sorted by similarity (lower score = closer)
   */
  @RequestMapping(value = "/images/{id}/similar", method = RequestMethod.GET, produces = "application/json; charset=UTF-8")
  public ResponseEntity<?> getSimilarImages(
      @PathVariable long id,
      @RequestParam(name = "number", defaultValue = "5") int number,
      @RequestParam(name = "descriptor") String descriptor) {

    if (!imageDao.retrieve(id).isPresent()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    String descLower = descriptor.toLowerCase();
    if (!descLower.equals("rgb") && !descLower.equals("hsv") && !descLower.equals("gradient") && !descLower.equals("ai")) {
      return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
    }

    try {
      java.util.List<java.util.Map<String, Object>> similarImages = imageDao.getSimilarImages(id, number, descriptor);

      ArrayNode nodes = mapper.createArrayNode();
      for (java.util.Map<String, Object> row : similarImages) {
        com.fasterxml.jackson.databind.node.ObjectNode obj = nodes.addObject();
        obj.put("id", ((Number) row.get("id")).longValue());
        obj.put("score", ((Number) row.get("distance")).doubleValue());
      }

      return ResponseEntity.ok(nodes);

    } catch (Exception e) {
      log.error("Error during similar image search", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  /**
   * Returns the images most similar to a specific region (ROI) of a reference image,
   * using the stored feature vectors.
   *
   * @param id         Reference image identifier
   * @param x          X coordinate of the top-left corner of the region of interest
   * @param y          Y coordinate of the top-left corner of the region of interest
   * @param w          Width of the region of interest
   * @param h          Height of the region of interest
   * @param number     Maximum number of results to return
   * @param descriptor Descriptor type to use (rgb, hsv, gradient, ai)
   * @return JSON list of {id, score} sorted by similarity, or 400 BAD REQUEST on error
   */
  @RequestMapping(value = "/images/{id}/similar-roi", method = RequestMethod.GET, produces = "application/json; charset=UTF-8")
  public ResponseEntity<?> getSimilarImagesROI(
      @PathVariable long id,
      @RequestParam int x,
      @RequestParam int y,
      @RequestParam int w,
      @RequestParam int h,
      @RequestParam(name = "number", defaultValue = "5") int number,
      @RequestParam(name = "descriptor") String descriptor) {

    // 1. Verify that the source image exists
    Optional<Image> imgOpt = imageDao.retrieve(id);
    if (!imgOpt.isPresent())
      return ResponseEntity.notFound().build();

    try {
      // 2. Compute the feature vector for the selected region (ROI) only
      float[] roiVector = BoofCVEvaluator.getHistogramROI(imgOpt.get().getData(), x, y, w, h, descriptor);

      if (roiVector.length == 0)
        return ResponseEntity.badRequest().body("Error during crop or invalid descriptor");

      // 3. Ask the DAO to find images closest to this vector
      List<Map<String, Object>> similarImages = imageDao.getSimilarImagesByVector(roiVector, number, descriptor);

      ArrayNode nodes = mapper.createArrayNode();
      for (Map<String, Object> row : similarImages) {
        com.fasterxml.jackson.databind.node.ObjectNode obj = nodes.addObject();
        obj.put("id", ((Number) row.get("id")).longValue());
        obj.put("score", ((Number) row.get("distance")).doubleValue());
      }
      return ResponseEntity.ok(nodes);

    } catch (Exception e) {
      log.error("Error during ROI similar image search", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

}
