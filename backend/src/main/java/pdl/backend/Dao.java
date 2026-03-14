package pdl.backend;

import java.util.Optional;
import java.util.List;

/**
 * Interface générique de Data Access Object (DAO).
 *
 * @param <T> Type d'entité géré par le DAO
 */
public interface Dao<T> {
  
  /**
   * Crée ou persiste une entité.
   *
   * @param t Entité à créer
   */
  void create(final T t);

  /**
   * Recherche une entité par son identifiant.
   *
   * @param id Identifiant de l'entité
   * @return Optional contenant l'entité si elle existe
   */
  Optional<T> retrieve(final long id);

  /**
   * Récupère toutes les entités.
   *
   * @return Liste de toutes les entités
   */
  List<T> retrieveAll();

  /**
   * Met à jour une entité (méthode générique non utilisée dans ce projet).
   *
   * @param t Entité à mettre à jour
   * @param params Paramètres de mise à jour
   */
  void update(final T t, final String[] params);

  /**
   * Supprime une entité.
   *
   * @param t Entité à supprimer
   */
  void delete(final T t);

  /**
   * Méthode appelée après l'initialisation du bean (Spring).
   *
   * @throws Exception en cas d'erreur d'initialisation
   */
  void afterPropertiesSet() throws Exception ;
  }
