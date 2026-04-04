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
 * Data Access Object (DAO) pour la gestion des images.
 * <p>
 * Cette classe gère la persistance en base (PostgreSQL) et le stockage des
 * fichiers
 * d'images sur disque. Elle maintient également un cache mémoire (HashMap) pour
 * accélérer les lectures.
 */
@Repository
@Slf4j
public class ImageDao implements Dao<Image> , InitializingBean {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // Le cache mémoire (HashMap)
    private final Map<Long, Image> images = new HashMap<>();

    // Le dossier de stockage des fichiers (dossier runtime, relatif au dossier
    // depuis lequel le serveur est lancé)
    public static String IMAGE_DIR = "images/";

    /**
     * Called by Spring after bean construction.
     *
     * Cette méthode :
     * - crée les tables nécessaires (`images`, `image_keywords`) et tente d'activer
     * l'extension pgvector,
     * - charge les images déjà présentes sur disque dans le cache mémoire,
     * - indexe automatiquement les nouveaux fichiers ajoutés dans le dossier
     * d'images.
     *
     * @throws Exception si une erreur se produit lors de l'initialisation
     */
    @Override
    public void afterPropertiesSet() throws Exception {

        // ==========================================================================================

        // VERIFIE QUE LA BASE DONNES EXISTE SINON LA CREER

        // ==========================================================================================
        // 1. Création de la table si elle n'existe pas
        // INFO: BoofCV vs pgvector (Besoin 3)
        // - BoofCV : Le "moteur mathématique". Il va lire les pixels de l'image et
        // l'analyser pour extraire ses caractéristiques sous forme d'un tableau de
        // nombres (un vecteur).
        // - pgvector : Le "moteur de stockage". C'est une extension PostgreSQL qui
        // permet de stocker ces vecteurs géants et surtout de faire des recherches
        // ultra-rapides pour trouver les vecteurs "les plus proches" mathématiquement
        // (recherche de similarité).
        // Les deux travaillent donc ensemble !
        try {
            jdbcTemplate.execute(
                    "CREATE EXTENSION IF NOT EXISTS vector" // on
            );
        } catch (Exception e) {
            log.warn("Impossible de créer l'extension 'vector' (Droits administrateurs requis). Si elle n'est pas déjà installée, des erreurs liées aux vecteurs peuvent survenir.");
        }
       jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS images (id bigserial PRIMARY KEY, name character varying(255), type character varying(50), size bigint, width int, height int, rgb_desc vector(512), hsv_desc vector(64), grad_desc vector(18) , ai_desc vector(1000), user_id bigint REFERENCES users(id) ON DELETE CASCADE, user_id bigint) " // on
                                                                                                                                                                            // rajoute
                                                                                                                                                                        // widh
                                                                                                                                                                            // et
                                                                                                                                                                            // int
                                                                                                                                                                            // pour
                                                                                                                                                                            // effectuer
                                                                                                                                                                            // des
                                                                                                                                                                            // recherches
                                                                                                                                                                            // plus
                                                                                                                                                                            // efficaces
        );
        jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS images (id bigserial PRIMARY KEY, name character varying(255), type character varying(50), size bigint, width int, height int, rgb_desc vector(512), hsv_desc vector(64), grad_desc vector(18) , ai_desc vector(1000), user_id bigint REFERENCES users(id) ON DELETE CASCADE, user_id bigint) " // on
                                                                                                                                                                            // rajoute
                                                                                                                                                                        // widh
                                                                                                                                                                            // et
                                                                                                                                                                            // int
                                                                                                                                                                            // pour
                                                                                                                                                                            // effectuer
                                                                                                                                                                            // des
                                                                                                                                                                            // recherches
                                                                                                                                                                            // plus
                                                                                                                                                                  // efficaces
        );
        jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS image_keywords (image_id bigint REFERENCES images(id) ON DELETE CASCADE, keyword character varying(255), PRIMARY KEY(image_id, keyword))");
        jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS user_favorites (user_id bigint REFERENCES users(id) ON DELETE CASCADE, image_id bigint REFERENCES images(id) ON DELETE CASCADE, PRIMARY KEY (user_id, image_id))");
        jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS comments (id bigserial PRIMARY KEY, image_id bigint REFERENCES images(id) ON DELETE CASCADE, user_id bigint REFERENCES users(id) ON DELETE CASCADE, content text NOT NULL, created_at timestamp DEFAULT CURRENT_TIMESTAMP)");

        // ==========================================================================================

        // Verifie si le folder existe et que ce n'est pas un fichier .txt ou autre

        // ==========================================================================================
        // 2. Création du dossier de stockage s'il n'existe pas
        Path dirPath = Paths.get(IMAGE_DIR);
        if (!Files.exists(dirPath) || !Files.isDirectory(dirPath)) {
            throw new RuntimeException(
                    "Le dossier images n'existe pas à l'emplacement attendu : " + dirPath.toAbsolutePath());
        }

        // ==========================================================================================

        // Reconstruction de la HashMap à partir de la base de données car c'est plus
        // efficace et surtout utilisable par Java

        // ==========================================================================================

        // 3. Reconstruction de la HashMap à partir de la base de données
        String sql = "SELECT * FROM images";

        List<Image> dbImages = jdbcTemplate.query(sql, (rs, rowNum) -> { // rs = resultat de la ligne -> {
            // rowNum = numero de la ligne} // donc ici pour chaque ligne on execute sql()

            long id = rs.getLong("id"); // recuperation de l'ID
            String name = rs.getString("name"); // recuperation du name
            byte[] data = new byte[0];
            int width = rs.getInt("width");
            int height = rs.getInt("height");
            Long userId = rs.getObject("user_id", Long.class);

            // binaire sur le disque dur pour chaque entrée de la BDD via son nom
            try {
                Path path = Paths.get(IMAGE_DIR + name);
                if (Files.exists(path)) {
                    data = Files.readAllBytes(path);
                }
            } catch (IOException e) {
                log.error("Erreur lors de la lecture du fichier image: {}", name, e);
            }

            Image img = new Image(name, data);

            // Permet de ne pas recréer un ID pour chaque image car il est déjà
            // dans la BDD
            try {
                Field idField = Image.class.getDeclaredField("id");// on recupere l'id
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
                log.error("Erreur lors de l'accès aux champs de l'image (id/width/height)", e);
            }
            return img;
        });

        // On récupère les mots clés dans la table image_keywords et on les stock dans
        // notre HashMap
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

        // Remplissage final du cache (MAP Indéxé par ID)
        images.clear(); // on vide d'abord notre Hashmap pour ne pas avoir n'importe quoi
        for (Image img : dbImages) { // en remplis notre hashmap avec les données récupéré en haut
            images.put(img.getId(), img);
        }

        // 4. Indexation automatique des images présentes dans le dossier (Besoin 1)
        try (java.util.stream.Stream<Path> stream = Files.list(dirPath)) {
            stream.filter(file -> !Files.isDirectory(file))
                    .forEach(file -> {
                        String filename = file.getFileName().toString();

                        // On vérifie si ce fichier est déjà dans la base
                        boolean alreadyIndexed = images.values().stream()
                                .anyMatch(img -> img.getName().equals(filename));

                        if (!alreadyIndexed) {
                            String lowerName = filename.toLowerCase();
                            if (lowerName.endsWith(".jpeg")
                                    || lowerName.endsWith(".png")) {
                                try {
                                    byte[] data = Files.readAllBytes(file);
                                    Image newImg = new Image(filename, data);

                                    // Insertion uniquement en base de données et dans le cache (le fichier est déjà
                                    // sur disque)
                                    indexExistingFile(newImg);
                                    log.info("Image indexée automatiquement : {} (Nouvel ID: {})", filename, newImg.getId());
                                } catch (IOException e) {
                                    log.error("Erreur lors de l'indexation automatique du fichier: {}", filename, e);
                                }
                            }
                        }
                    });
        } catch (IOException e) {
            log.error("Erreur lors du listage des fichiers pour indexation", e);
        }
    }

    /**
     * Crée une nouvelle image :
     * - sauvegarde le fichier dans le dossier de stockage,
     * - calcule les caractéristiques (dimensions, vecteurs),
     * - insère la ligne correspondante dans la base de données,
     * - met à jour le cache en mémoire.
     *
     * @param img Image à créer
     */
    @Override
    public void create(final Image img) {
        // Sauvegarde du fichier binaire sur le disque avec son nom original AVANT
        // l'insertion en BDD
        if (!isValidImageBytes(img.getData())) {
            throw new IllegalArgumentException(
                    "Les données de l'image sont invalides.  format du fichier non supporté : " + img.getName());
        }

        try (FileOutputStream fos = new FileOutputStream(getSafePath(img.getName()).toFile())) {
            fos.write(img.getData());
        } catch (IOException e) {
            log.error("Erreur lors de l'écriture du fichier sur disque: {}", img.getName(), e);
        }

        // On réutilise la méthode d'insertion pour éviter la duplication
        indexExistingFile(img);
    }

    private void indexExistingFile(Image img) {
        int width = 0;
        int height = 0;

        // On extrait les dimensions (On prépare le terrain pour BoofCV ici plus tard)
        try {
            BufferedImage bimg = ImageIO.read(new ByteArrayInputStream(img.getData()));
            if (bimg != null) {
                width = bimg.getWidth();
                height = bimg.getHeight();
            }
        } catch (IOException e) {
            log.error("Erreur lors de la lecture des dimensions de l'image (ImageIO): {}", img.getName(), e);
        }

        // Extraction des descripteurs avec BoofCV
        float[] rgb = BoofCVEvaluator.getRGBHistogram(img.getData());
        float[] hsv = BoofCVEvaluator.getHSVHistogram(img.getData());
        float[] grad = BoofCVEvaluator.getGradientHistogram(img.getData());

        float[] aiDesc = AIEvaluator.getAIVector(img.getData());

        if (rgb.length == 0 || hsv.length == 0 || grad.length == 0) {
            log.warn("⚠️ Fichier ignoré car ce n'est pas une image lisible : {}", img.getName());
            return; // On annule l'insertion dans la base pour ce mauvais fichier
        }

        String sql = "INSERT INTO images (name, type, size, width, height, rgb_desc, hsv_desc, grad_desc, ai_desc, user_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        // Variables finales pour le thread JDBC
        final int w = width;
        final int h = height;

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[] { "id" });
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

        // Récupération de l'ID généré par la base (auto-incrément)
        Number key = keyHolder.getKey();
        long newId = (key != null) ? key.longValue() : -1;

        // 2. Mise à jour de l'objet Java avec le nouvel ID (via réflexion)
        try {
            Field idField = Image.class.getDeclaredField("id");
            idField.setAccessible(true);
            idField.set(img, newId);
        } catch (Exception e) {
            log.error("Erreur lors de l'assignation de l'ID à l'objet image", e);
        }

        // 3. Ajout dans la HashMap pour accès immédiat
        images.put(img.getId(), img);
    }

    /**
     * Récupère une image par son ID depuis le cache mémoire.
     *
     * @param id Identifiant de l'image
     * @return Optional contenant l'image si trouvée, sinon vide
     */
    @Override
    public Optional<Image> retrieve(final long id) {
        return Optional.ofNullable(images.get(id));
    }

    /**
     * Récupère toutes les images présentes dans le cache mémoire.
     *
     * @return liste de toutes les images
     */
    @Override
    public List<Image> retrieveAll() {
        return new ArrayList<>(images.values());
    }

    /**
     * Supprime une image :
     * - efface la ligne dans la base,
     * - supprime le fichier du disque,
     * - retire l'entrée du cache mémoire.
     *
     * @param img Image à supprimer
     */
    @Override
    public void delete(final Image img) {
        // Suppression BDD
        jdbcTemplate.update("DELETE FROM images WHERE id = ?", img.getId());

        // Suppression Fichier en utilisant son nom
        try {
            Files.deleteIfExists(Paths.get(IMAGE_DIR + img.getName()));
        } catch (IOException e) {
            log.error("Erreur lors de la suppression du fichier image: {}", img.getName(), e);
        }

        // Suppression Cache
        images.remove(img.getId());
    }

    /**
     * Mise à jour d'une image (non implémenté dans cette version).
     *
     * @param img    Image modifiée
     * @param params Paramètres de mise à jour (non utilisés)
     */
    @Override
    public void update(final Image img, final String[] params) {
        // Non implémenté
    }

    /**
     * Ajoute un mot-clé à une image en base et dans le cache.
     *
     * @param id      Identifiant de l'image
     * @param keyword Mot-clé à ajouter
     */
    public void addKeyword(long id, String keyword) {
        Image img = images.get(id);
        if (img != null && !img.getKeywords().contains(keyword)) {
            jdbcTemplate.update("INSERT INTO image_keywords (image_id, keyword) VALUES (?, ?)", id, keyword);
            img.getKeywords().add(keyword);
        }
    }

    /**
     * Supprime un mot-clé d'une image.
     *
     * @param id      Identifiant de l'image
     * @param keyword Mot-clé à supprimer
     */
    public void removeKeyword(long id, String keyword) {
        Image img = images.get(id);
        if (img != null && img.getKeywords().contains(keyword)) {
            jdbcTemplate.update("DELETE FROM image_keywords WHERE image_id = ? AND keyword = ?", id, keyword);
            img.getKeywords().remove(keyword);
        }
    }

    /**
     * Récupère tous les mots-clés distincts enregistrés en base.
     *
     * @return Liste de mots-clés
     */
    public List<String> getAllKeywords() {
        return jdbcTemplate.queryForList("SELECT DISTINCT keyword FROM image_keywords ORDER BY keyword", String.class);
    }

    /**
     * Recherche en mémoire sur base des critères fournis (nom, format, mots-clés,
     * taille).
     *
     * @param name     Filtre sur le nom du fichier (contenu)
     * @param size     Filtre sur la largeur ou hauteur (recherche exacte)
     * @param format   Filtre sur l'extension/type (ex: "png")
     * @param keywords Liste de mots-clés devant être présents
     * @return liste d'images correspondant aux critères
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
                // Utilisation directe des attributs en mémoire (Ultra-rapide)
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
     * Recherche les images les plus similaires à l'image donnée selon un vecteur de
     * descripteurs.
     *
     * @param id             Identifiant de l'image de référence
     * @param limit          Nombre maximum de résultats
     * @param descriptorType "rgb", "hsv" ou "gradient"
     * @return Liste de maps [id, distance] triées par proximité
     */
    public List<Map<String, Object>> getSimilarImages(long id, int limit, String descriptorType) {
        String column;
        // La magie est ici : on utilise le Cosinus (<=>) pour l'IA, et l'Euclidien (<->) pour les couleurs
        String operator = descriptorType.equalsIgnoreCase("ai") ? "<=>" : "<->";

        switch(descriptorType.toLowerCase()) {
            case "rgb": column = "rgb_desc"; break;
            case "hsv": column = "hsv_desc"; break;
            case "gradient": column = "grad_desc"; break;
            case "ai": column = "ai_desc"; break;
            default: throw new IllegalArgumentException("Descripteur inconnu");
        }

        String sql = "SELECT id, " + column + " " + operator + " (SELECT " + column + " FROM images WHERE id = ?) AS distance " +
                "FROM images WHERE id != ? " +
                "ORDER BY distance ASC LIMIT ?";

        return jdbcTemplate.queryForList(sql, id, id, limit);
    }

    /**
     * Recherche les images les plus proches d'un vecteur donné (utilisé pour le
     * ROI).
     */
    public List<Map<String, Object>> getSimilarImagesByVector(float[] vector, int limit, String descriptorType) {
        String column = switch(descriptorType.toLowerCase()) {
            case "rgb" -> "rgb_desc";
            case "hsv" -> "hsv_desc";
            case "gradient" -> "grad_desc";
            case "ai" -> "ai_desc";
            default -> throw new IllegalArgumentException("Descripteur inconnu");
        };

        // Même logique pour la recherche par zone (ROI)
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
     * Récupère la liste des images aimées par un utilisateur donné.
     *
     * @param userId Identifiant de l'utilisateur
     * @return Liste d'objets Image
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
            return false; // première barrière de sécurité : pas de données ou trop peu de données
            // un fichier .JPEG et PNG font au moins 4 octets
        }

        // JPEG : FF D8 FF
        if (data[0] == (byte) 0xFF && data[1] == (byte) 0xD8 && data[2] == (byte) 0xFF) {
            return true;
        }
        // PNG : 89 50 4E 47
        if (data[0] == (byte) 0x89 && data[1] == (byte) 0x50 && data[2] == (byte) 0x4E && data[3] == (byte) 0x47) {
            return true;
        }
        return false;
    }

    private java.nio.file.Path getSafePath(String filename) {
        java.nio.file.Path base = java.nio.file.Paths.get(IMAGE_DIR).toAbsolutePath().normalize();// ici on normalise le
                                                                                                  // chemin pour éviter
                                                                                                  // les attaques par
                                                                                                  // traversée de
                                                                                                  // répertoire
        java.nio.file.Path resolved = base.resolve(filename).normalize();
        if (!resolved.startsWith(base)) {
            throw new SecurityException("Tentative d'accès hors répertoire autorisé" + filename);
        }
        return resolved;
    }
}
