import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** All SQL for the admission table. Each admission is loaded together with its patient in ONE query. */
public class AdmissionDAO implements DAO<Admission> {

    private static final String SELECT =
            "SELECT a.admission_id, a.room_number, a.ward AS admission_ward, a.admission_date, "
            + "a.discharge_date, a.status, " + PatientDAO.COLUMNS
            + " FROM admission a JOIN patient p ON p.patient_id = a.patient_id ";

    // ---------- public API ----------

    @Override
    public void save(Admission admission) {
        Transaction.inTransaction("Saving admission " + admission.getAdmissionId(), conn -> insert(conn, admission));
    }

    @Override
    public Admission findById(String id) {
        return Transaction.read("Finding admission " + id, conn -> findById(conn, id));
    }

    @Override
    public List<Admission> findAll() {
        return Transaction.read("Listing admissions",
                conn -> query(conn, SELECT + "ORDER BY a.admission_date DESC, a.admission_id DESC", null));
    }

    /** Patients who are in the hospital right now. */
    public List<Admission> findActive() {
        return Transaction.read("Listing active admissions",
                conn -> query(conn, SELECT + "WHERE a.status = 'Admitted' ORDER BY a.admission_date, a.admission_id", null));
    }

    public List<Admission> findByPatient(String patientId) {
        return Transaction.read("Listing admissions of patient " + patientId, conn -> query(conn,
                SELECT + "WHERE a.patient_id = ? ORDER BY a.admission_date DESC, a.admission_id DESC", patientId));
    }

    @Override
    public boolean update(Admission admission) {
        return Transaction.execute("Updating admission " + admission.getAdmissionId(), conn -> update(conn, admission));
    }

    @Override
    public boolean delete(String id) {
        return Transaction.execute("Deleting admission " + id, conn -> {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM admission WHERE admission_id = ?")) {
                ps.setString(1, id);
                return ps.executeUpdate() > 0;
            }
        });
    }

    // ---------- Connection-aware versions ----------

    void insert(Connection conn, Admission a) throws SQLException {
        String sql = "INSERT INTO admission (admission_id, patient_id, room_number, ward, admission_date, "
                + "discharge_date, status) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.getAdmissionId());
            ps.setString(2, a.getPatient().getPatientId());
            ps.setString(3, a.getRoomNumber());
            ps.setString(4, a.getWard());
            Jdbc.setDate(ps, 5, LocalDate.parse(a.getAdmissionDate()));
            Jdbc.setDate(ps, 6, dischargeDateOrNull(a));
            ps.setString(7, a.getStatus());
            ps.executeUpdate();
        }
    }

    boolean update(Connection conn, Admission a) throws SQLException {
        String sql = "UPDATE admission SET room_number = ?, ward = ?, discharge_date = ?, status = ? "
                + "WHERE admission_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.getRoomNumber());
            ps.setString(2, a.getWard());
            Jdbc.setDate(ps, 3, dischargeDateOrNull(a));
            ps.setString(4, a.getStatus());
            ps.setString(5, a.getAdmissionId());
            return ps.executeUpdate() > 0;
        }
    }

    Admission findById(Connection conn, String id) throws SQLException {
        List<Admission> found = query(conn, SELECT + "WHERE a.admission_id = ?", id);
        return found.isEmpty() ? null : found.get(0);
    }

    boolean lockById(Connection conn, String id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT 1 FROM admission WHERE admission_id = ? FOR UPDATE")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    boolean hasActiveAdmission(Connection conn, String patientId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT 1 FROM admission WHERE patient_id = ? AND status = 'Admitted' LIMIT 1")) {
            ps.setString(1, patientId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // ---------- mapping ----------

    /** The model uses the text "Not Discharged" where the database uses NULL. */
    private static LocalDate dischargeDateOrNull(Admission a) {
        String text = a.getDischargeDate();
        if (text == null || text.isBlank() || Admission.NOT_DISCHARGED.equals(text)) {
            return null;
        }
        return LocalDate.parse(text);
    }

    private static List<Admission> query(Connection conn, String sql, String parameter) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (parameter != null) {
                ps.setString(1, parameter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Admission> list = new ArrayList<>();
                while (rs.next()) {
                    LocalDate discharge = Jdbc.getDate(rs, "discharge_date");
                    list.add(new Admission(
                            rs.getString("admission_id"),
                            PatientDAO.mapRow(rs),
                            rs.getString("room_number"),
                            rs.getString("admission_ward"),
                            Jdbc.getDate(rs, "admission_date").toString(),
                            discharge == null ? Admission.NOT_DISCHARGED : discharge.toString(),
                            rs.getString("status")));
                }
                return list;
            }
        }
    }
}
