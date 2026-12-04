import java.sql.SQLException;

/**
 * Thrown when something goes wrong while talking to the database.
 * It wraps SQLException so the rest of the program never has to import java.sql
 * or know that SQL exists. It is unchecked, like IllegalArgumentException, so no
 * "throws" clauses are needed.
 *
 */
public class DataAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private static final int MYSQL_DUPLICATE_KEY = 1062;
    private static final int MYSQL_PARENT_ROW_MISSING = 1452;   // inserting a row that points to nothing
    private static final int MYSQL_ROW_IS_REFERENCED = 1451;    // deleting a row something still points to
    private static final int OLD_ROW_IS_REFERENCED = 1217;      // same two problems, older error numbers
    private static final int OLD_PARENT_ROW_MISSING = 1216;     // that some drivers still report

    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    public static DataAccessException from(String message, SQLException e) {
        String full = message + " (" + e.getMessage() + ")";
        int code = e.getErrorCode();
        String text = String.valueOf(e.getMessage()).toLowerCase();
        boolean integrityError = e.getSQLState() != null && e.getSQLState().startsWith("23");

        if (code == MYSQL_DUPLICATE_KEY || (integrityError && text.contains("duplicate entry"))) {
            return new DuplicateRecordException(full, e);
        }
        if (code == MYSQL_PARENT_ROW_MISSING || code == MYSQL_ROW_IS_REFERENCED
                || code == OLD_ROW_IS_REFERENCED || code == OLD_PARENT_ROW_MISSING
                || (integrityError && text.contains("foreign key"))) {
            return new ReferenceViolationException(full, e);
        }
        return new DataAccessException(full, e);
    }
}
