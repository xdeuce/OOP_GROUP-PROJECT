import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/*
 * Helper functions that keep the DAOs short and consistent: dates, times, money and NULLs.
 * (Package-private: only the database classes use it.)
 */
final class Jdbc {

    private Jdbc() {
    }

    static void setDate(PreparedStatement ps, int index, LocalDate value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.DATE);
        } else {
            ps.setObject(index, value);
        }
    }

    static void setTime(PreparedStatement ps, int index, LocalTime value) throws SQLException {
        if (value == null) {
            ps.setNull(index, Types.TIME);
        } else {
            ps.setObject(index, value);
        }
    }

    /* MySQL stores money as DECIMAL(x,2); round the double to two places on the way in. */
    static BigDecimal money(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    static double getMoney(ResultSet rs, String column) throws SQLException {
        BigDecimal value = rs.getBigDecimal(column);
        return value == null ? 0.0 : value.doubleValue();
    }

    static LocalDate getDate(ResultSet rs, String column) throws SQLException {
        return rs.getObject(column, LocalDate.class);
    }

    static LocalTime getTime(ResultSet rs, String column) throws SQLException {
        return rs.getObject(column, LocalTime.class);
    }

    static LocalDateTime getDateTime(ResultSet rs, String column) throws SQLException {
        return rs.getObject(column, LocalDateTime.class);
    }

    /*Enum -> text for the database (null stays null so MySQL can report a clear NOT NULL error). */
    static String name(Enum<?> value) {
        return value == null ? null : value.name();
    }

    /*NULL text from the database -> "" (the model classes use "" for "nothing yet"). */
    static String emptyIfNull(String value) {
        return value == null ? "" : value;
    }
}
