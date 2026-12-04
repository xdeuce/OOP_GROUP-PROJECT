import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** All SQL for the appointment table. Each appointment is loaded together with its patient in ONE query. */
public class AppointmentDAO implements DAO<Appointment> {

    /** Name of the UNIQUE key in schema.sql that stops a doctor being double-booked. */
    static final String DOCTOR_SLOT_KEY = "uq_doctor_slot";

    private static final String SELECT =
            "SELECT a.appointment_id, a.doctor_id, a.appointment_date, a.appointment_time, a.reason, a.status, "
            + PatientDAO.COLUMNS
            + " FROM appointment a JOIN patient p ON p.patient_id = a.patient_id ";

    // ---------- public API ----------

    @Override
    public void save(Appointment appointment) {
        Transaction.inTransaction("Saving appointment " + appointment.getAppointmentId(),
                conn -> insert(conn, appointment));
    }

    @Override
    public Appointment findById(String id) {
        return Transaction.read("Finding appointment " + id, conn -> findById(conn, id));
    }

    @Override
    public List<Appointment> findAll() {
        return Transaction.read("Listing appointments", conn -> query(conn,
                SELECT + "ORDER BY a.appointment_date, a.appointment_time, a.appointment_id", null));
    }

    public List<Appointment> findByDoctor(String doctorId) {
        return Transaction.read("Listing appointments of doctor " + doctorId, conn -> query(conn,
                SELECT + "WHERE a.doctor_id = ? ORDER BY a.appointment_date, a.appointment_time", doctorId));
    }

    public List<Appointment> findByPatient(String patientId) {
        return Transaction.read("Listing appointments of patient " + patientId, conn -> query(conn,
                SELECT + "WHERE a.patient_id = ? ORDER BY a.appointment_date, a.appointment_time", patientId));
    }

    @Override
    public boolean update(Appointment appointment) {
        return Transaction.execute("Updating appointment " + appointment.getAppointmentId(),
                conn -> update(conn, appointment));
    }

    @Override
    public boolean delete(String id) {
        return Transaction.execute("Deleting appointment " + id, conn -> {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM appointment WHERE appointment_id = ?")) {
                ps.setString(1, id);
                return ps.executeUpdate() > 0;
            }
        });
    }

    // ---------- Connection-aware versions ----------

    void insert(Connection conn, Appointment a) throws SQLException {
        String sql = "INSERT INTO appointment (appointment_id, patient_id, doctor_id, appointment_date, "
                + "appointment_time, reason, status) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.getAppointmentId());
            ps.setString(2, a.getPatient().getPatientId());
            ps.setString(3, a.getDoctorId());
            Jdbc.setDate(ps, 4, LocalDate.parse(a.getAppointmentDate()));
            Jdbc.setTime(ps, 5, LocalTime.parse(a.getAppointmentTime()));
            ps.setString(6, a.getReason());
            ps.setString(7, a.getStatus());
            ps.executeUpdate();
        }
    }

    boolean update(Connection conn, Appointment a) throws SQLException {
        String sql = "UPDATE appointment SET appointment_date = ?, appointment_time = ?, reason = ?, status = ? "
                + "WHERE appointment_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            Jdbc.setDate(ps, 1, LocalDate.parse(a.getAppointmentDate()));
            Jdbc.setTime(ps, 2, LocalTime.parse(a.getAppointmentTime()));
            ps.setString(3, a.getReason());
            ps.setString(4, a.getStatus());
            ps.setString(5, a.getAppointmentId());
            return ps.executeUpdate() > 0;
        }
    }

    Appointment findById(Connection conn, String id) throws SQLException {
        List<Appointment> found = query(conn, SELECT + "WHERE a.appointment_id = ?", id);
        return found.isEmpty() ? null : found.get(0);
    }

    boolean lockById(Connection conn, String id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT 1 FROM appointment WHERE appointment_id = ? FOR UPDATE")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Checking if a doctor has a appointment at that date and time?
     * ignoredAppointmentId lets an appointment be rescheduled without clashing with itself (may be null).
     */
    boolean isDoctorBusy(Connection conn, String doctorId, LocalDate date, LocalTime time,
                         String ignoredAppointmentId) throws SQLException {
        String sql = "SELECT 1 FROM appointment WHERE doctor_id = ? AND appointment_date = ? "
                + "AND appointment_time = ? AND status <> 'Cancelled' "
                + "AND (? IS NULL OR appointment_id <> ?) LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, doctorId);
            Jdbc.setDate(ps, 2, date);
            Jdbc.setTime(ps, 3, time);
            ps.setString(4, ignoredAppointmentId);
            ps.setString(5, ignoredAppointmentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // ---------- mapping ----------

    private static List<Appointment> query(Connection conn, String sql, String parameter) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (parameter != null) {
                ps.setString(1, parameter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Appointment> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(new Appointment(
                            rs.getString("appointment_id"),
                            PatientDAO.mapRow(rs),
                            rs.getString("doctor_id"),
                            Jdbc.getDate(rs, "appointment_date").toString(),
                            Jdbc.getTime(rs, "appointment_time").toString(),
                            rs.getString("reason"),
                            rs.getString("status")));
                }
                return list;
            }
        }
    }
}
