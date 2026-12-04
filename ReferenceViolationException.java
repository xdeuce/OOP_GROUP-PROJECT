import java.sql.SQLException;

/**
 * A foreign key rule was broken: either a row points at something that does not exist
 * (a bill for an unknown patient), or you tried to delete something that is still in use
 * (a doctor who still has appointments).
 */
public class ReferenceViolationException extends DataAccessException {

    private static final long serialVersionUID = 1L;

    public ReferenceViolationException(String message, SQLException cause) {
        super(message, cause);
    }
}
