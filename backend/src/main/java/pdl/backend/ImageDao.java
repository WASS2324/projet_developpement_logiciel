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
import org.postgresql.util.PGobject;

@Repository
public class ImageDao implements Dao<Image>, InitializingBean {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // Le cache mémoire (HashMap)
    private final Map<Long, Image> images = new HashMap<>();

    // Le dossier de stockage des fichiers
    public static String IMAGE_DIR = "src/main/resources/images/";

    @Override
    public void afterPropertiesSet() throws Exception {

        // ==========================================================================================

        // VERIFIE QUE LA BASE DONNES EXISTE SINON LA CREER

        // ==========================================================================================
        // Ajout explicite de l'extension pgvector pour permettre le type vector
        jdbcTemplate.execute("CREATE EXTENSION IF NOT EXISTS vector");

        // 1. Création de la table si elle n'existe pas
        jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS images (id bigserial PRIMARY KEY, name character varying(255), type character varying(50), size bigint, width int, height int, rgb_hist vector(24), hsv_hist vector(64), grad_hist vector(16))"
        );
        jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS image_keywords (image_id bigint REFERENCES images(id) ON DELETE CASCADE, keyword character varying(255), PRIMARY KEY(image_id, keyword))");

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
            int height = rs.getInt("height"); // permet d'eviter l'erreur NullPointerException ( faire planter le
                                              // serveur si
                                              // par exemple l'image a été supprimé du dossier mais pas de la BDD) on
                                              // renvoie
                                              // un tableau vide a la place pour pas faire planter notre serveur

            // binaire sur le disque dur pour chaque entrée de la BDD via son nom
            try {
                Path path = Paths.get(IMAGE_DIR + name);
                if (Files.exists(path)) {
                    data = Files.readAllBytes(path);
                }
            } catch (IOException e) {
                e.printStackTrace();
            }

            Image img = new Image(name, data); // donc soit en renvoie l'image avec les données du fichier soit un
                                               // tableau vide
                                               
            // Recharger les histogrammes
            try {
                Object rgbObj = rs.getObject("rgb_hist");
                if (rgbObj instanceof PGvector) {
                    img.setRgbHistogram(((PGvector) rgbObj).toArray());
                }
                Object hsvObj = rs.getObject("hsv_hist");
                if (hsvObj instanceof PGvector) {
                    img.setHsvHistogram(((PGvector) hsvObj).toArray());
                }
                Object gradObj = rs.getObject("grad_hist");
                if (gradObj instanceof PGvector) {
                    img.setGradientHistogram(((PGvector) gradObj).toArray());
                }
            } catch (Exception ignored) { }

            // Permet de ne pas recréer un ID pour chaque image car il est déjà
            // dans la BDD
            try {

                Field idField = Image.class.getDeclaredField("id");// on recupere l'id
                Field wField = Image.class.getDeclaredField("width");
                Field hField = Image.class.getDeclaredField("height");
                idField.setAccessible(true);
                wField.setAccessible(true);
                hField.setAccessible(true);// on l'active
                idField.set(img, id);
                wField.set(img, width);
                hField.set(img, height);
            } catch (Exception e) {
                e.printStackTrace();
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
                            if (lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg")
                                    || lowerName.endsWith(".png")) {
                                try {
                                    byte[] data = Files.readAllBytes(file);
                                    Image newImg = new Image(filename, data);

                                    // Insertion uniquement en base de données et dans le cache (le fichier est déjà
                                    // sur disque)
                                    indexExistingFile(newImg);
                                    System.out.println("Image indexée automatiquement : " + filename + " (Nouvel ID: "
                                            + newImg.getId() + ")");

                                    // NB: On ne supprime plus le fichier original car c'est lui qui sert de source
                                    // désormais.
                                } catch (IOException e) {
                                    e.printStackTrace();
                                }
                            }
                        } else {
                            // C'est ici qu'on gère l'image qui existe déjà !
                            try {
                                byte[] data = Files.readAllBytes(file);
                                Image existingImg = images.values().stream()
                                    .filter(img -> img.getName().equals(filename))
                                    .findFirst().get();

                                // Nouveau : recalculer et mettre à jour les histogrammes (Besoin 3)
                                float[] newRgb = BoofCVEvaluator.getRGBHistogram(data);
                                float[] newHsv = BoofCVEvaluator.getHSVHistogram(data);
                                float[] newGrad = BoofCVEvaluator.getGradientHistogram(data);

                                // Mettre à jour la base de données (taille et vecteurs)
                                jdbcTemplate.update("UPDATE images SET size = ?, rgb_hist = ?, hsv_hist = ?, grad_hist = ? WHERE id = ?", 
                                        data.length, new PGvector(newRgb), new PGvector(newHsv), new PGvector(newGrad), existingImg.getId());

                                // Mettre à jour l'objet existant en RAM
                                existingImg.setData(data);
                                existingImg.setRgbHistogram(newRgb);
                                existingImg.setHsvHistogram(newHsv);
                                existingImg.setGradientHistogram(newGrad);
                                
                                System.out.println("Image mise à jour lors de l'indexation : " + filename + " (ID: " + existingImg.getId() + ")");
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }
                    });
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Override
    public void create(final Image img) {
        // Sauvegarde du fichier binaire sur le disque avec son nom original AVANT
        // l'insertion en BDD
        try (FileOutputStream fos = new FileOutputStream(IMAGE_DIR + img.getName())) {
            fos.write(img.getData());
        } catch (IOException e) {
            e.printStackTrace();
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
            e.printStackTrace(); // L'image est peut-être corrompue
        }

        String sql = "INSERT INTO images (name, type, size, width, height, rgb_hist, hsv_hist, grad_hist) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        KeyHolder keyHolder = new GeneratedKeyHolder();

        // Variables finales pour le thread JDBC
        final int w = width;
        final int h = height;
        
        // Calcul des histogrammes BoofCV (Besoin 3) avant l'insertion BDD
        float[] rgbH = BoofCVEvaluator.getRGBHistogram(img.getData());
        float[] hsvH = BoofCVEvaluator.getHSVHistogram(img.getData());
        float[] gradH = BoofCVEvaluator.getGradientHistogram(img.getData());
        
        img.setRgbHistogram(rgbH);
        img.setHsvHistogram(hsvH);
        img.setGradientHistogram(gradH);

        jdbcTemplate.update(connection -> {
            PreparedStatement ps = connection.prepareStatement(sql, new String[] { "id" });
            ps.setString(1, img.getName());
            String contentType = img.getName().toLowerCase().endsWith(".png") ? "image/png" : "image/jpeg";
            ps.setString(2, contentType);
            ps.setLong(3, img.getData().length);
            ps.setInt(4, w);
            ps.setInt(5, h);
            ps.setObject(6, new PGvector(rgbH));
            ps.setObject(7, new PGvector(hsvH));
            ps.setObject(8, new PGvector(gradH));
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

        // 3. Ajout dans la HashMap pour accès immédiat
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

        // Suppression Fichier en utilisant son nom
        try {
            Files.deleteIfExists(Paths.get(IMAGE_DIR + img.getName()));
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
}