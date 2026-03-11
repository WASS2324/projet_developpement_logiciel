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

@RestController
public class ImageController {

  @Autowired
  private ObjectMapper mapper;

  private final ImageDao imageDao;

  public ImageController(ImageDao imageDao) {
    this.imageDao = imageDao;
  }

  @RequestMapping(value = "/images/{id}", method = RequestMethod.GET, produces = { MediaType.IMAGE_JPEG_VALUE,
      MediaType.IMAGE_PNG_VALUE }) // C'est une méthode GET Serveur ---> nous
  public ResponseEntity<?> getImage(@PathVariable long id) {
    return imageDao.retrieve(id)
        .map(image -> ResponseEntity
            .ok()
            .contentType(image.getName().toLowerCase().endsWith(".png") ? MediaType.IMAGE_PNG
                : MediaType.IMAGE_JPEG) // ici on se pose la questeion si
            // c'est un png ou jpeg et on affecte le type necessaire

            .body(image.getData()))
        .orElseGet(() -> ResponseEntity.notFound().build());

  }

  @RequestMapping(value = "/images/{id}", method = RequestMethod.DELETE)
  public ResponseEntity<?> deleteImage(@PathVariable long id) {
    return imageDao.retrieve(id)
        .map(image -> {
          imageDao.delete(image);
          return ResponseEntity.noContent().build(); // modification on passe de 200 ----> 204 car on a supprimé l'image
          // la précision est importante afin de rester cohérent
        })
        .orElseGet(() -> ResponseEntity.notFound().build());
  }

  @RequestMapping(value = "/images", method = RequestMethod.POST) // ici on utilise
  // la méthode POST car on va ajouter une image Nous -----> serveur
  public ResponseEntity<?> addImage(@RequestParam MultipartFile file,
      RedirectAttributes redirectAttributes) { // Ici on récupére le fichier
    // et si ce n'est pas un JPEG ou PNG on retourne une erreur
    if (!MediaType.IMAGE_JPEG_VALUE.equals(file.getContentType())
        && !MediaType.IMAGE_PNG_VALUE.equals(file.getContentType())) {
      return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).build();
    }

    try { // ici on rentre dans le cas ou c'est un format qui nous interesse
      // on crée un objet Image avec le nom du fichier et les données du fichier
      Image img = new Image(file.getOriginalFilename(), file.getBytes());

      System.out.println("Uploaded image data length: " + img.getData().length); // Log ajouté
      imageDao.create(img); // ici on va utiliser la fonction create pour crée l'image
      // avec les données stocké dans img et on return en bas le code pour dire que
      // tout s'est bien passé
      return ResponseEntity.status(HttpStatus.CREATED).build(); // modification on passe de 200 ----> 201
    } catch (Exception e) {
      // cas ou il y'a eu une erreur on return une internal erreur du serveur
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

  // Récupérer les méta-données d'une image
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

  //  Ajout d'un mot-clé à une image
  @RequestMapping(value = "/images/{id}/keywords", method = RequestMethod.PUT)
  public ResponseEntity<?> addKeyword(@PathVariable long id, @RequestParam("tag") String tag) {
    if (!imageDao.retrieve(id).isPresent()) {
      return ResponseEntity.notFound().build();
    }
    imageDao.addKeyword(id, tag);
    return ResponseEntity.noContent().build();
  }

  // Besoin 13 : Suppression d'un mot-clé d'une image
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

  // Transférer la liste des mots-clés
  @RequestMapping(value = "/images/keywords", method = RequestMethod.GET, produces = "application/json; charset=UTF-8")
  @ResponseBody
  public List<String> getAllKeywords() {
    return imageDao.getAllKeywords();
  }

  // Rechercher des images par attributs
  @RequestMapping(value = "/images/search", method = RequestMethod.GET, consumes = "application/json", produces = "application/json; charset=UTF-8")
  public ResponseEntity<?> searchImages(@RequestBody ImageSearchRequest request) {
    List<Image> results = imageDao.search(request.getName(), request.getSize(), request.getFormat(),
        request.getKeywords());
    ArrayNode nodes = mapper.createArrayNode();
    results.forEach(img -> nodes.add(img.getId()));
    return ResponseEntity.ok(nodes);
  }

// ==========================================================================================
  // Besoin 10 : Transférer la liste des images les plus similaires à une image donnée
  // ==========================================================================================
  @RequestMapping(value = "/images/{id}/similar", method = RequestMethod.GET, produces = "application/json; charset=UTF-8")
  public ResponseEntity<?> getSimilarImages(
          @PathVariable long id,
          @RequestParam(name = "number", defaultValue = "5") int number,
          @RequestParam(name = "descriptor") String descriptor) {

    // Gestion de l'erreur 404 : on vérifie que l'image demandée existe bien dans la base de données
    if (!imageDao.retrieve(id).isPresent()) {
      return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
    }

    // Gestion de l'erreur 400 : on vérifie que le descripteur demandé fait partie des 3 disponibles
    String descLower = descriptor.toLowerCase();
    if (!descLower.equals("rgb") && !descLower.equals("hsv") && !descLower.equals("gradient")) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
    }

    try {
        // On demande à notre Dao de lancer la recherche mathématique avec pgvector
        // (J'utilise java.util.Map et java.util.List complets ici pour t'éviter d'avoir à rajouter des imports en haut du fichier)
        java.util.List<java.util.Map<String, Object>> similarImages = imageDao.getSimilarImages(id, number, descriptor);
        
        // On construit le résultat au format JSON attendu (un tableau d'objets avec id et score)
        ArrayNode nodes = mapper.createArrayNode();
        for (java.util.Map<String, Object> row : similarImages) {
            com.fasterxml.jackson.databind.node.ObjectNode obj = nodes.addObject();
            
            // On récupère l'ID
            obj.put("id", ((Number) row.get("id")).longValue());
            
            // On récupère la "distance" calculée par PostgreSQL (qui est notre score de similarité)
            obj.put("score", ((Number) row.get("distance")).doubleValue()); 
        }
        
        // 200 OK : La requête s'est bien passée, on renvoie la liste
        return ResponseEntity.ok(nodes);
        
    } catch (Exception e) {
        e.printStackTrace();
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
    }
  }

}
