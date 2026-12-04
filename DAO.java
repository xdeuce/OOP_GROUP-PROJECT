import java.util.List;

/**
 * The contract every DAO (Data Access Object) follows, so that all of them look the same.
 *
 * Each method here opens its own connection. DAOs also offer extra overloads that take a
 * Connection, used by the managers when several steps must share one transaction.
 */
public interface DAO<T> {

    /** Inserts a new row (or rows). Throws DuplicateRecordException if the ID already exists. */
    void save(T entity);

    /** Returns the matching object, or null if there is none. */
    T findById(String id);

    List<T> findAll();

    /** Saves changes to an existing object. Returns false if it was not found. */
    boolean update(T entity);

    /** Returns true if a row was deleted. Throws ReferenceViolationException if still in use. */
    boolean delete(String id);
}
