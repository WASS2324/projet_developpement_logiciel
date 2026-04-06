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
 * Contrôleur REST principal gérant les opérations CRUD et les traitements sur
 * les images.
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
   * Renvoie le binaire d'une image.
   *
   * @param id Identifiant de l'image
   * @return ResponseEntity contenant le flux binaire (image/jpeg ou image/png) ou
   *         404 si l'image n'existe pas
   */
  // ici j'ai fait une petite modification j'ai mis un regex pour que l'id soit
  // un entier 0 a 9 et + donc ça veut dire qu'on peut le refaire plusieurs fois (
  // 99 11 ect ect)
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
   * Supprime une image (BDD + fichier disque).
   *
   * @param id Identifiant de l'image à supprimer
   * @return 204 si supprimé, 404 si non trouvé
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
   * Upload d'une image (JPEG/PNG) via un formulaire multipart.
   *
   * @param file               Fichier envoyé par le client
   * @param redirectAttributes non utilisé (nécessaire pour Spring Multipart)
   * @return 201 si créé, 415 si type non supporté, 500 en cas d'erreur interne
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

      String originalName = file.getOriginalFilename(); // on récupère le nom du fichier
      if (originalName == null || originalName.isBlank()) {
        return ResponseEntity.badRequest().body("Nom de fichier invalide");
      }
      // On extrait uniquement le nom final du fichier, sans les chemins relatifs
      String safeName = java.nio.file.Paths.get(originalName).getFileName().toString();
      // Validation binaire (Magic Bytes) via le DAO
      if (!imageDao.isValidImageBytes(file.getBytes())) {
        log.warn("Tentative d'upload d'un fichier invalide par {}", user.getUsername());
        return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE)
            .body("Signature de fichier invalide (Magic Bytes)");
      }

      Image img = new Image(safeName, file.getBytes());
      img.setUserId(user.getId());

      log.info("Upload de l'image {} ({} bytes) par {}", safeName, img.getData().length, user.getUsername());
      imageDao.create(img);
      return ResponseEntity.status(HttpStatus.CREATED).build();
    } catch (Exception e) {
      log.error("Erreur lors de l'upload de l'image", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  /**
   * Renvoie la liste des images avec leurs mots-clés.
   *
   * @return Liste JSON {id, name, keywords[]}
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
   * Renvoie la liste des images appartenant à l'utilisateur authentifié.
   *
   * @return Liste JSON {id, name, keywords[]}
   */
  // création d'une méthode get pour récupérer les images de l'utilisateur qui
  // reponds au besoin crée pour samir,
  // ce qu'on fait c'est qu'on verifie qu'un utilisateur est bien connecté, dans
  // le cas contraire, on retourne 401 UNAUTHORIZED
  // ensuite on recupere l'utilisateur et on parcours toutes les images et on
  // ajoute
  // dans un tableau json les images qui appartiennent à l'utilisateur
  // et on retourne 200 OK
  // en gros on recupere les images de l'utilisateur et on les retourne sous forme
  // de json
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
   * Renvoie la liste des images aimées par l'utilisateur authentifié.
   *
   * @param authentication Informations d'authentification
   * @return Liste JSON {id, name, keywords[]}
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
   * Retourne des métadonnées (dimensions, mots-clés, etc.) pour une image.
   *
   * @param id Identifiant de l'image
   * @return JSON décrivant l'image ou 404 si non trouvé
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
   * Ajoute un mot-clé à une image existante.
   *
   * @param id  Identifiant de l'image
   * @param tag Mot-clé à ajouter
   * @return 204 si le mot-clé a été ajouté, 404 si l'image n'existe pas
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
   * Supprime un mot-clé associé à une image.
   *
   * @param id  Identifiant de l'image
   * @param tag Mot-clé à supprimer
   * @return 204 si supprimé, 400 si le mot-clé n'existe pas, 404 si l'image
   *         n'existe pas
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
   * Renvoie tous les mots-clés enregistrés en base (sans doublons).
   *
   * @return liste de mots-clés
   */
  @RequestMapping(value = "/images/keywords", method = RequestMethod.GET, produces = "application/json; charset=UTF-8")
  @ResponseBody
  public List<String> getAllKeywords() {
    return imageDao.getAllKeywords();
  }

  /**
   * Recherche d'images (par ID, nom et mot-clé) selon les options fournies.
   *
   * @param body Map contenant :
   *             - query : chaîne de recherche
   *             - searchId : bool (recherche par ID)
   *             - searchName : bool (recherche par nom)
   *             - searchKeyword : bool (recherche par mot-clé)
   * @return Liste d'IDs d'images correspondant aux critères
   */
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
          if (img.getId() == queryId)
            return true;
        } catch (NumberFormatException ignored) {
        }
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

  /**
   * Renvoie les images les plus similaires à une image donnée,
   * en utilisant les vecteurs de caractéristiques stockés dans PostgreSQL
   * (pgvector).
   *
   * @param id         Identifiant de l'image de référence
   * @param number     Nombre maximum de résultats renvoyés
   * @param descriptor Type de vecteur utilisé (rgb, hsv, gradient)
   * @return Liste JSON d'objets {id, score} triés par similarité (score + faible
   *         = plus proche)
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
      log.error("Erreur lors de la recherche d'images similaires", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

  /**
   * Renvoie les images les plus similaires à une région spécifique (ROI) d'une
   * image de référence,
   * en utilisant les vecteurs de caractéristiques stockés.
   *
   * @param id         Identifiant de l'image de référence
   * @param x          Coordonnée X du coin supérieur gauche de la région
   *                   d'intérêt
   * @param y          Coordonnée Y du coin supérieur gauche de la région
   *                   d'intérêt
   * @param w          Largeur de la région d'intérêt
   * @param h          Hauteur de la région d'intérêt
   * @param number     Nombre maximum de résultats renvoyés
   * @param descriptor Type de vecteur utilisé (rgb, hsv, gradient)
   * @return Liste JSON d'objets {id, score} triés par similarité, ou 400 BAD
   *         REQUEST en cas d'erreur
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

    // 1. Vérifier que l'image source existe
    Optional<Image> imgOpt = imageDao.retrieve(id);
    if (!imgOpt.isPresent())
      return ResponseEntity.notFound().build();

    try {
      // 2. Calculer le vecteur uniquement pour la zone sélectionnée (ROI)
      float[] roiVector = BoofCVEvaluator.getHistogramROI(imgOpt.get().getData(), x, y, w, h, descriptor);

      if (roiVector.length == 0)
        return ResponseEntity.badRequest().body("Erreur lors du découpage ou descripteur invalide");

      // 3. Demander au DAO de trouver les images proches de ce vecteur
      List<Map<String, Object>> similarImages = imageDao.getSimilarImagesByVector(roiVector, number, descriptor);

      ArrayNode nodes = mapper.createArrayNode();
      for (Map<String, Object> row : similarImages) {
        com.fasterxml.jackson.databind.node.ObjectNode obj = nodes.addObject();
        obj.put("id", ((Number) row.get("id")).longValue());
        obj.put("score", ((Number) row.get("distance")).doubleValue());
      }
      return ResponseEntity.ok(nodes);

    } catch (Exception e) {
      log.error("Erreur lors de la recherche d'images similaires", e);
      return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

}