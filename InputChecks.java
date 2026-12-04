import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Input checks shared by all the managers, so the same rule gives the same message everywhere.
 */
final class InputChecks {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("H:mm[:ss]");

    private InputChecks() {
    }

    /** Returns the trimmed text, or throws IllegalArgumentException(message) if it is null/blank. */
    static String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    /** Accepts yyyy-MM-dd, for example 2026-12-31. */
    static LocalDate parseDate(String raw, String fieldLabel) {
        String text = requireText(raw, "Please enter a valid " + fieldLabel + " and try again.");
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("'" + text + "' is not a valid " + fieldLabel
                    + ". Please use the format yyyy-MM-dd, for example 2026-12-31.");
        }
    }

    /** Accepts 24-hour times such as 9:30, 09:30 or 14:05:00. */
    static LocalTime parseTime(String raw, String fieldLabel) {
        String text = requireText(raw, "Please enter a valid " + fieldLabel + " and try again.");
        try {
            return LocalTime.parse(text, TIME_FORMAT);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("'" + text + "' is not a valid " + fieldLabel
                    + ". Please use 24-hour time such as 09:30 or 14:45.");
        }
    }

    static void requireAge(int age, String who) {
        if (age < 0 || age > 150) {
            throw new IllegalArgumentException(who + " age must be between 0 and 150.");
        }
    }
}
