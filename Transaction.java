import java.sql.Connection;
import java.sql.SQLException;

/**
 * Runs database work safely.
 *
 *   inTransaction / execute : several SQL statements that must ALL succeed or ALL be undone
 *                             (e.g. admitting a patient = insert admission + update ward).
 *   - opens the connection and always closes it
 *   - commits if the work finishes, rolls back if anything is thrown
 *   - lets your own exceptions (IllegalArgumentException, ...) pass through untouched
 *   - turns SQLException into DataAccessException
 *   - retries automatically (up to 3 times) when MySQL kills the work because of a deadlock
 */
public final class Transaction {

    /* Work that returns a value. The Connection is handed to you; use it for every statement. */
    @FunctionalInterface
    public interface Work<T> {
        T run(Connection conn) throws SQLException;
    }

    /** Work that returns nothing. */
    @FunctionalInterface
    public interface VoidWork {
        void run(Connection conn) throws SQLException;
    }

    private static final int MYSQL_DEADLOCK = 1213;
    private static final int MAX_ATTEMPTS = 3;

    private Transaction() {
    }

    public static <T> T execute(String description, Work<T> work) {
        for (int attempt = 1; ; attempt++) {
            try (Connection conn = DatabaseConnection.getConnection()) {
                try {
                    conn.setAutoCommit(false);
                    T result = work.run(conn);
                    conn.commit();
                    return result;
                } catch (SQLException e) {
                    rollbackQuietly(conn);
                    if (e.getErrorCode() == MYSQL_DEADLOCK && attempt < MAX_ATTEMPTS) {
                        continue; 
                    }
                    throw DataAccessException.from(description + " failed", e);
                } catch (RuntimeException e) {
                    rollbackQuietly(conn);
                    throw e;
                }
            } catch (SQLException e) {
                throw DataAccessException.from(description + " failed while closing the connection", e);
            }
        }
    }

    public static void inTransaction(String description, VoidWork work) {
        execute(description, conn -> {
            work.run(conn);
            return null;
        });
    }

    public static <T> T read(String description, Work<T> work) {
        try (Connection conn = DatabaseConnection.getConnection()) {
            return work.run(conn);
        } catch (SQLException e) {
            throw DataAccessException.from(description + " failed", e);
        }
    }

    private static void rollbackQuietly(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException ignored) {
        
        }
    }
}
