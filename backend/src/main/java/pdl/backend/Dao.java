package pdl.backend;

import java.util.Optional;
import java.util.List;

/**
 * Generic Data Access Object (DAO) interface.
 *
 * @param <T> Entity type managed by this DAO
 */
public interface Dao<T> {

  /**
   * Creates or persists an entity.
   *
   * @param t Entity to create
   */
  void create(final T t);

  /**
   * Finds an entity by its identifier.
   *
   * @param id Entity identifier
   * @return Optional containing the entity if it exists
   */
  Optional<T> retrieve(final long id);

  /**
   * Returns all entities.
   *
   * @return List of all entities
   */
  List<T> retrieveAll();

  /**
   * Updates an entity (generic method, unused in this project).
   *
   * @param t      Entity to update
   * @param params Update parameters
   */
  void update(final T t, final String[] params);

  /**
   * Deletes an entity.
   *
   * @param t Entity to delete
   */
  void delete(final T t);

  /**
   * Called after Spring bean initialization.
   *
   * @throws Exception if initialization fails
   */
  void afterPropertiesSet() throws Exception ;
  }
