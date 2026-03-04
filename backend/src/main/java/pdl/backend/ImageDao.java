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

@Repository
public class ImageDao implements Dao<Image>, InitializingBean {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // Le cache mémoire (HashMap)
    private final Map<Long, Image> images = new HashMap<>();
    
    // Le dossier de stockage des fichiers
    private static final String IMAGE_DIR = "src/main/resources/images/";

    @Override
    public void afterPropertiesSet() throws Exception {
        // 1. Création de la table si elle n'existe pas
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS images (id bigserial PRIMARY KEY, name character varying(255), type character varying(50), size bigint)");
        jdbcTemplate.execute("CREATE TABLE IF NOT EXISTS image_keywords (image_id bigint REFERENCES images(id) ON DELETE CASCADE, keyword character varying(255), PRIMARY KEY(image_id, keyword))");

        // 2. Création du dossier de stockage s'il n'existe pas -> Modifié pour Besoin 1 : Lever une erreur
        Path dirPath = Paths.get(IMAGE_DIR);
        if (!Files.exists(dirPath) || !Files.isDirectory(dirPath)) {
            throw new RuntimeException("Le dossier images n'existe pas à l'emplacement attendu : " + dirPath.toAbsolutePath());
        }

        // 3. Reconstruction de la HashMap à partir de la base de données
        String sql = "SELECT * FROM images";
        
        List<Image> dbImages = jdbcTemplate.query(sql, (rs, rowNum) -> {
            long id = rs.getLong("id");
            String name = rs.getString("name");
            byte[] data = new byte[0];

            // Lecture du fichier binaire sur le disque pour chaque entrée de la BDD
            try {
                Path path = Paths.get(IMAGE_DIR + id);
                if (Files.exists(path)) {
                    data = Files.readAllBytes(path);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }

            Image img = new Image(name, data);
            
            // ASTUCE : Injection de l'ID via réflexion
            try {
                Field idField = Image.class.getDeclaredField("id");
                idField.setAccessible(true);
                idField.set(img, id);
            } catch (Exception e) {
                e.printStackTrace();
            }
            return img;
        });

        // Charger les mots-clés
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

        // Remplissage final du cache
        images.clear();
        for (Image img : dbImages) {
            images.put(img.getId(), img);
        }

        // 4. Indexation automatique des images présentes dans le dossier (Besoin 1)
        try (java.util.stream.Stream<Path> stream = Files.list(dirPath)) {
            stream.filter(file -> !Files.isDirectory(file))
                  .forEach(file -> {
                      String filename = file.getFileName().toString();
                      // On ignore les fichiers qui sont déjà nommés par leur ID (que des chiffres)
                      if (!filename.matches("\\d+")) {
                          String lowerName = filename.toLowerCase();
                          if (lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") || lowerName.endsWith(".png")) {
                              try {
                                  byte[] data = Files.readAllBytes(file);
                                  
                                  Optional<Image> existingImgOpt = images.values().stream()
                                          .filter(img -> img.getName().equals(filename))
                                          .findFirst();

                                  if (existingImgOpt.isPresent()) {
                                      Image existingImg = existingImgOpt.get();
                                      // Mettre à jour la base de données (taille)
                                      jdbcTemplate.update("UPDATE images SET size = ? WHERE id = ?", data.length, existingImg.getId());
                                      
                                      // Mettre à jour l'objet
                                      existingImg.setData(data);
                                      
                                      // Mettre à jour le fichier sur le disque sous son ID
                                      try (FileOutputStream fos = new FileOutputStream(IMAGE_DIR + existingImg.getId())) {
                                          fos.write(data);
                                      }
                                      System.out.println("Image mise à jour lors de l'indexation : " + filename + " (ID: " + existingImg.getId() + ")");
                                  } else {
                                      Image newImg = new Image(filename, data);
                                      
                                      // Utilisation de la méthode create pour l'insérer en base et le sauvegarder sous son ID
                                      create(newImg);
                                      System.out.println("Image indexée automatiquement : " + filename + " (Nouvel ID: " + newImg.getId() + ")");
                                  }
                                  
                                  // On supprime le fichier original pour éviter de le re-indexer au prochain démarrage
                                  Files.delete(file);
                              } catch (IOException e) {
                                  e.printStackTrace();
                              }
                          }
                      }
                  });
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void create(final Image img) {
        // 1. Insertion des méta-données (nom, type, taille) dans la BDD
        String sql = "INSERT INTO images (name, type, size) VALUES (?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[]{"id"});  // Spécifie la colonne clé
            ps.setString(1, img.getName());
            ps.setString(2, "image/jpeg");  // Type hardcodé car le contrôleur vérifie que c'est du JPEG
            ps.setLong(3, img.getData().length);  // Taille des données
            return ps;
        }, keyHolder);

        // Récupération de l'ID généré par la base (auto-incrément)
        Number key = keyHolder.getKey();
        long newId = (key != null) ? key.longValue() : -1;

        // 2. Mise à jour de l'objet Java avec le nouvel ID (via réflexion)
        try {
            Field idField = Image.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(img, newId);
        } catch (Exception e) {
            e.printStackTrace();
        }

        // 3. Sauvegarde du fichier binaire sur le disque
        try (FileOutputStream fos = new FileOutputStream(IMAGE_DIR + newId)) {
            fos.write(img.getData());
        } catch (IOException e) {
            e.printStackTrace();
        }

        // 4. Ajout dans la HashMap pour accès immédiat
        images.put(img.getId(), img);
    }

    @Override
    public Optional<Image> retrieve(final long id) {
        return Optional.ofNullable(images.get(id));
    }

    @Override
    public List<Image> retrieveAll() {
        return new ArrayList<>(images.values());
    }

    @Override
    public void delete(final Image img) {
        // Suppression BDD
        jdbcTemplate.update("DELETE FROM images WHERE id = ?", img.getId());
        
        // Suppression Fichier
        try {
            Files.deleteIfExists(Paths.get(IMAGE_DIR + img.getId()));
        } catch (IOException e) {
            e.printStackTrace();
        }

        // Suppression Cache
        images.remove(img.getId());
    }

    @Override
    public void update(final Image img, final String[] params) {
        // Non implémenté
    }

    public void addKeyword(long id, String keyword) {
        Image img = images.get(id);
        if (img != null && !img.getKeywords().contains(keyword)) {
            jdbcTemplate.update("INSERT INTO image_keywords (image_id, keyword) VALUES (?, ?)", id, keyword);
            img.getKeywords().add(keyword);
        }
    }

    public void removeKeyword(long id, String keyword) {
        Image img = images.get(id);
        if (img != null && img.getKeywords().contains(keyword)) {
            jdbcTemplate.update("DELETE FROM image_keywords WHERE image_id = ? AND keyword = ?", id, keyword);
            img.getKeywords().remove(keyword);
        }
    }

    public List<String> getAllKeywords() {
        return jdbcTemplate.queryForList("SELECT DISTINCT keyword FROM image_keywords ORDER BY keyword", String.class);
    }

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
                try {
                    BufferedImage bimg = ImageIO.read(new ByteArrayInputStream(img.getData()));
                    if (bimg != null) {
                        String w = String.valueOf(bimg.getWidth());
                        String h = String.valueOf(bimg.getHeight());
                        if (!size.equals(w) && !size.equals(h)) {
                            return false;
                        }
                    } else {
                        return false;
                    }
                } catch (Exception e) {
                    return false;
                }
            }
            return true;
        }).collect(Collectors.toList());
    }
}