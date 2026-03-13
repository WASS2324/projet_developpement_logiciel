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

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
public class ImageController {

  @Autowired
  private ObjectMapper mapper;

  private final ImageDao imageDao;

  public ImageController(ImageDao imageDao) {
    this.imageDao = imageDao;
  }

  @RequestMapping(value = "/images/{id}", method = RequestMethod.GET, produces = { MediaType.IMAGE_JPEG_VALUE,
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

  @RequestMapping(value = "/images/{id}", method = RequestMethod.DELETE)
  public ResponseEntity<?> deleteImage(@PathVariable long id) {
    return imageDao.retrieve(id)
        .map(image -> {
          imageDao.delete(image);
          return ResponseEntity.noContent().build();
        })
        .orElseGet(() -> ResponseEntity.notFound().build());
  }

  @RequestMapping(value = "/images", method = RequestMethod.POST)
  public ResponseEntity<?> addImage(@RequestParam MultipartFile file,
      RedirectAttributes redirectAttributes) {
    if (!MediaType.IMAGE_JPEG_VALUE.equals(file.getContentType())
        && !MediaType.IMAGE_PNG_VALUE.equals(file.getContentType())) {
      return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).build();
    }

    try {
      Image img = new Image(file.getOriginalFilename(), file.getBytes());
      System.out.println("Uploaded image data length: " + img.getData().length);
      imageDao.create(img);
      return ResponseEntity.status(HttpStatus.CREATED).build();
    } catch (Exception e) {
      e.printStackTrace();
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  @RequestMapping(value = "/images", method = RequestMethod.GET, produces = "application/json; charset=UTF-8")
  @ResponseBody
  public ArrayNode getImageList() {
    ArrayNode nodes = mapper.createArrayNode();

    imageDao.retrieveAll().forEach(img -> {
      com.fasterxml.jackson.databind.node.ObjectNode obj = nodes.addObject();
      obj.put("id", img.getId());
      obj.put("name", img.getName());

      ArrayNode keywordsNode = mapper.createArrayNode();
      img.getKeywords().forEach(keywordsNode::add);
      obj.set("keywords", keywordsNode);
    });

    return nodes;
  }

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

  @RequestMapping(value = "/images/{id}/keywords", method = RequestMethod.PUT)
  public ResponseEntity<?> addKeyword(@PathVariable long id, @RequestParam("tag") String tag) {
    if (!imageDao.retrieve(id).isPresent()) {
      return ResponseEntity.notFound().build();
    }
    imageDao.addKeyword(id, tag);
    return ResponseEntity.noContent().build();
  }

  @RequestMapping(value = "/images/{id}/keywords", method = RequestMethod.DELETE)
  public ResponseEntity<?> removeKeyword(@PathVariable long id, @RequestParam("tag") String tag) {
    return imageDao.retrieve(id).map(img -> {
      if (!img.getKeywords().contains(tag)) {
        return ResponseEntity.badRequest().build();
      }
      imageDao.removeKeyword(id, tag);
      return ResponseEntity.noContent().build();
    }).orElseGet(() -> ResponseEntity.notFound().build());
  }

  @RequestMapping(value = "/images/keywords", method = RequestMethod.GET, produces = "application/json; charset=UTF-8")
  @ResponseBody
  public List<String> getAllKeywords() {
    return imageDao.getAllKeywords();
  }

  // ✅ CORRIGÉ : endpoint POST qui accepte les paramètres du frontend
  @RequestMapping(value = "/images/search", method = RequestMethod.POST, consumes = "application/json", produces = "application/json; charset=UTF-8")
  public ResponseEntity<?> searchImages(@RequestBody Map<String, Object> body) {
    String query = body.getOrDefault("query", "").toString().trim();
    boolean searchId = Boolean.TRUE.equals(body.get("searchId"));
    boolean searchName = Boolean.TRUE.equals(body.get("searchName"));
    boolean searchKeyword = Boolean.TRUE.equals(body.get("searchKeyword"));

    // Si la requête est vide, on renvoie toutes les images
    if (query.isEmpty()) {
      ArrayNode nodes = mapper.createArrayNode();
      imageDao.retrieveAll().forEach(img -> nodes.add(img.getId()));
      return ResponseEntity.ok(nodes);
    }

    // On cherche dans les images selon les critères cochés
    List<Image> allImages = imageDao.retrieveAll();
    List<Long> matchedIds = allImages.stream().filter(img -> {
      // Recherche par ID
      if (searchId) {
        try {
          long queryId = Long.parseLong(query);
          if (img.getId() == queryId) return true;
        } catch (NumberFormatException ignored) {}
      }
      // Recherche par nom
      if (searchName && img.getName() != null &&
          img.getName().toLowerCase().contains(query.toLowerCase())) {
        return true;
      }
      // Recherche par mot-clé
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

  @RequestMapping(value = "/images/{id}/similar", method = RequestMethod.GET, produces = "application/json; charset=UTF-8")
  public ResponseEntity<?> getSimilarImages(
          @PathVariable long id,
          @RequestParam(name = "number", defaultValue = "5") int number,
          @RequestParam(name = "descriptor") String descriptor) {

    if (!imageDao.retrieve(id).isPresent()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    String descLower = descriptor.toLowerCase();
    if (!descLower.equals("rgb") && !descLower.equals("hsv") && !descLower.equals("gradient")) {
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
        e.printStackTrace();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

}