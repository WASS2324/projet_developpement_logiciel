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

        // 2. Création du dossier de stockage s'il n'existe pas
        Files.createDirectories(Paths.get(IMAGE_DIR));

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
            
            // ASTUCE : Injection de l'ID via réflexion (car Image.java n'a pas de setId)
            try {
                Field idField = Image.class.getDeclaredField("id");
                idField.setAccessible(true);
                idField.set(img, id);
            } catch (Exception e) {
                e.printStackTrace();
            }
            return img;
        });

        // Remplissage final du cache
        images.clear();
        for (Image img : dbImages) {
            images.put(img.getId(), img);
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
}