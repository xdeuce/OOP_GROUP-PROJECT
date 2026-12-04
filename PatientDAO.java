import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/* All SQL for the patient table. */
public class PatientDAO implements DAO<Patient> {

    static final String COLUMNS =
            "p.patient_id, p.full_name, p.age, p.gender, p.phone_number, p.address, p.medical_record, p.ward";

    private static final String SELECT = "SELECT " + COLUMNS + " FROM patient p ";

    // public API (each call opens its own connection)

    @Override
    public void save(Patient patient) {
        Transaction.inTransaction("Saving patient", conn -> insert(conn, patient));
    }

    @Override
    public Patient findById(String id) {
        return Transaction.read("Finding patient " + id, conn -> findById(conn, id));
    }

    @Override
    public List<Patient> findAll() {
        return Transaction.read("Listing patients", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(SELECT + "ORDER BY p.patient_id");
                 ResultSet rs = ps.executeQuery()) {
                return mapAll(rs);
            }
        });
    }

    /* Patients whose name contains the given text (case-insensitive). */
    public List<Patient> findByName(String fragment) {
        return Transaction.read("Searching patients", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(
                    SELECT + "WHERE p.full_name LIKE ? ORDER BY p.full_name")) {
                ps.setString(1, "%" + fragment.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%");
                try (ResultSet rs = ps.executeQuery()) {
                    return mapAll(rs);
                }
            }
        });
    }

    @Override
    public boolean update(Patient patient) {
        return Transaction.execute("Updating patient " + patient.getPatientId(), conn -> update(conn, patient));
    }

    @Override
    public boolean delete(String id) {
        return Transaction.execute("Deleting patient " + id, conn -> {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM patient WHERE patient_id = ?")) {
                ps.setString(1, id);
                return ps.executeUpdate() > 0;
            }
        });
    }

    //Connection-aware versions (for use inside a manager's transaction)

    void insert(Connection conn, Patient p) throws SQLException {
        String sql = "INSERT INTO patient (patient_id, full_name, age, gender, phone_number, address, "
                + "medical_record, ward) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getPatientId());
            ps.setString(2, p.getFullName());
            ps.setInt(3, p.getAge());
            ps.setString(4, p.getGender());
            ps.setString(5, p.getPhoneNumber());
            ps.setString(6, p.getAddress());
            ps.setString(7, p.getMedicalRecord());
            ps.setString(8, p.getWard());
            ps.executeUpdate();
        }
    }

    boolean update(Connection conn, Patient p) throws SQLException {
        // Name, age and gender have no setters on Patient, so only the changeable fields are saved.
        String sql = "UPDATE patient SET phone_number = ?, address = ?, medical_record = ?, ward = ? "
                + "WHERE patient_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getPhoneNumber());
            ps.setString(2, p.getAddress());
            ps.setString(3, p.getMedicalRecord());
            ps.setString(4, p.getWard());
            ps.setString(5, p.getPatientId());
            return ps.executeUpdate() > 0;
        }
    }

    Patient findById(Connection conn, String id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT + "WHERE p.patient_id = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    /* Locks the row until the transaction ends, so two users cannot change it at the same time. */
    boolean lockById(Connection conn, String id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM patient WHERE patient_id = ? FOR UPDATE")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // ---------- mapping ----------

    static Patient mapRow(ResultSet rs) throws SQLException {
        Patient patient = new Patient(
                rs.getString("patient_id"),
                rs.getString("full_name"),
                rs.getInt("age"),
                rs.getString("gender"),
                rs.getString("phone_number"),
                rs.getString("address"));
        patient.setMedicalRecord(Jdbc.emptyIfNull(rs.getString("medical_record")));
        patient.setWard(rs.getString("ward"));
        return patient;
    }

    private static List<Patient> mapAll(ResultSet rs) throws SQLException {
        List<Patient> list = new ArrayList<>();
        while (rs.next()) {
            list.add(mapRow(rs));
        }
        return list;
    }
}
