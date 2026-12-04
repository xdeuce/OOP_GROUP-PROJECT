import java.sql.SQLException;

/**
 * A UNIQUE or PRIMARY KEY rule was broken (for example, two staff with the same ID, or a
 * doctor booked twice at the same time). Managers catch this and turn it into a friendly
 * IllegalArgumentException.
 */
public class DuplicateRecordException extends DataAccessException {

    private static final long serialVersionUID = 1L;

    public DuplicateRecordException(String message, SQLException cause) {
        super(message, cause);
    }

    /** True if MySQL's message names the given key, e.g. isDuplicateOn("uq_doctor_slot"). */
    public boolean isDuplicateOn(String keyName) {
        Throwable cause = getCause();
        return cause != null && String.valueOf(cause.getMessage()).contains(keyName);
    }
}
