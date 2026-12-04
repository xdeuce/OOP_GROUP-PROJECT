import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Creates IDs such as AD-1, AP-7, BL-12 for admissions, appointments and bills.
 */
final class IdGenerator {

    private IdGenerator() {
    }

    static String next(Connection conn, String prefix) throws SQLException {
        // LAST_INSERT_ID(expr) remembers the new value for THIS connection only,
        // so concurrent users can never read each other's number.
        String update = "UPDATE id_sequence SET current_value = LAST_INSERT_ID(current_value + 1) WHERE seq_name = ?";
        try (PreparedStatement ps = conn.prepareStatement(update)) {
            ps.setString(1, prefix);
            if (ps.executeUpdate() == 0) {
                throw new SQLException("Unknown ID sequence '" + prefix + "'. Is it listed in the id_sequence table?");
            }
        }
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT LAST_INSERT_ID()")) {
            rs.next();
            return prefix + "-" + rs.getLong(1);
        }
    }
}
