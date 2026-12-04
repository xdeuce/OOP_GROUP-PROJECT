import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class PersonnelDAO implements DAO<Personnel> {

    private static final String SELECT =
            "SELECT p.staff_id, p.staff_type, p.name, p.age, p.gender, p.phone_number, p.address, p.salary, "
            + "d.specialization, d.consult_fee, d.schedule, "
            + "s.department AS sub_department, s.qualification, s.shift AS sub_shift, "
            + "n.job_title, n.department AS non_department, n.shift AS non_shift "
            + "FROM personnel p "
            + "LEFT JOIN doctor d ON d.staff_id = p.staff_id "
            + "LEFT JOIN sub_medical_staff s ON s.staff_id = p.staff_id "
            + "LEFT JOIN non_medical_staff n ON n.staff_id = p.staff_id ";

    // ---------- public API ----------

    @Override
    public void save(Personnel staff) {
        Transaction.inTransaction("Saving staff member " + staff.getPersonnelID(), conn -> insert(conn, staff));
    }

    @Override
    public Personnel findById(String id) {
        return Transaction.read("Finding staff member " + id, conn -> findById(conn, id));
    }

    @Override
    public List<Personnel> findAll() {
        return Transaction.read("Listing staff", conn -> query(conn, SELECT + "ORDER BY p.staff_id", null));
    }

    public List<Doctor> findAllDoctors() {
        return Transaction.read("Listing doctors", conn -> {
            List<Doctor> doctors = new ArrayList<>();
            for (Personnel p : query(conn, SELECT + "WHERE p.staff_type = 'DOCTOR' ORDER BY p.staff_id", null)) {
                doctors.add((Doctor) p);
            }
            return doctors;
        });
    }

    @Override
    public boolean update(Personnel staff) {
        return Transaction.execute("Updating staff member " + staff.getPersonnelID(), conn -> update(conn, staff));
    }

    @Override
    public boolean delete(String id) {
        // The subtype rows are removed automatically (ON DELETE CASCADE).
        return Transaction.execute("Deleting staff member " + id, conn -> {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM personnel WHERE staff_id = ?")) {
                ps.setString(1, id);
                return ps.executeUpdate() > 0;
            }
        });
    }

    // ---------- Connection-aware versions ----------

    void insert(Connection conn, Personnel staff) throws SQLException {
        String type = typeOf(staff);

        String sql = "INSERT INTO personnel (staff_id, staff_type, name, age, gender, phone_number, address, salary) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, staff.getPersonnelID());
            ps.setString(2, type);
            ps.setString(3, staff.getName());
            ps.setInt(4, staff.getAge());
            ps.setString(5, staff.getGender());
            ps.setString(6, staff.getPhoneNumber());
            ps.setString(7, staff.getAddress());
            ps.setBigDecimal(8, Jdbc.money(staff.getSalary()));
            ps.executeUpdate();
        }

        if (staff instanceof Doctor) {
            Doctor d = (Doctor) staff;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO doctor (staff_id, specialization, consult_fee, schedule) VALUES (?, ?, ?, ?)")) {
                ps.setString(1, d.getPersonnelID());
                ps.setString(2, d.getSpecialization());
                ps.setBigDecimal(3, Jdbc.money(d.getConsultFee()));
                ps.setString(4, d.getSchedule());
                ps.executeUpdate();
            }
        } else if (staff instanceof SubMedicalStaff) {
            SubMedicalStaff s = (SubMedicalStaff) staff;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO sub_medical_staff (staff_id, department, qualification, shift) VALUES (?, ?, ?, ?)")) {
                ps.setString(1, s.getPersonnelID());
                ps.setString(2, s.getDepartment());
                ps.setString(3, s.getQualification());
                ps.setString(4, s.getShift());
                ps.executeUpdate();
            }
        } else {
            NonMedicalStaff n = (NonMedicalStaff) staff;
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO non_medical_staff (staff_id, job_title, department, shift) VALUES (?, ?, ?, ?)")) {
                ps.setString(1, n.getPersonnelID());
                ps.setString(2, n.getJobTitle());
                ps.setString(3, n.getDepartment());
                ps.setString(4, n.getShift());
                ps.executeUpdate();
            }
        }
    }

    boolean update(Connection conn, Personnel staff) throws SQLException {
        typeOf(staff); // rejects unknown subclasses early

        String sql = "UPDATE personnel SET name = ?, age = ?, gender = ?, phone_number = ?, address = ?, salary = ? "
                + "WHERE staff_id = ?";
        boolean found;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, staff.getName());
            ps.setInt(2, staff.getAge());
            ps.setString(3, staff.getGender());
            ps.setString(4, staff.getPhoneNumber());
            ps.setString(5, staff.getAddress());
            ps.setBigDecimal(6, Jdbc.money(staff.getSalary()));
            ps.setString(7, staff.getPersonnelID());
            found = ps.executeUpdate() > 0;
        }
        if (!found) {
            return false;
        }

        if (staff instanceof Doctor) {
            Doctor d = (Doctor) staff;
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE doctor SET specialization = ?, consult_fee = ?, schedule = ? WHERE staff_id = ?")) {
                ps.setString(1, d.getSpecialization());
                ps.setBigDecimal(2, Jdbc.money(d.getConsultFee()));
                ps.setString(3, d.getSchedule());
                ps.setString(4, d.getPersonnelID());
                ps.executeUpdate();
            }
        } else if (staff instanceof SubMedicalStaff) {
            SubMedicalStaff s = (SubMedicalStaff) staff;
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE sub_medical_staff SET department = ?, qualification = ?, shift = ? WHERE staff_id = ?")) {
                ps.setString(1, s.getDepartment());
                ps.setString(2, s.getQualification());
                ps.setString(3, s.getShift());
                ps.setString(4, s.getPersonnelID());
                ps.executeUpdate();
            }
        } else {
            NonMedicalStaff n = (NonMedicalStaff) staff;
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE non_medical_staff SET job_title = ?, department = ?, shift = ? WHERE staff_id = ?")) {
                ps.setString(1, n.getJobTitle());
                ps.setString(2, n.getDepartment());
                ps.setString(3, n.getShift());
                ps.setString(4, n.getPersonnelID());
                ps.executeUpdate();
            }
        }
        return true;
    }

    Personnel findById(Connection conn, String id) throws SQLException {
        List<Personnel> found = query(conn, SELECT + "WHERE p.staff_id = ?", id);
        return found.isEmpty() ? null : found.get(0);
    }

    boolean doctorExists(Connection conn, String id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM doctor WHERE staff_id = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean doctorExists(String id) {
        return Transaction.read("Checking doctor " + id, conn -> doctorExists(conn, id));
    }

    // ---------- mapping ----------

    private static String typeOf(Personnel staff) {
        if (staff instanceof Doctor) {
            return "DOCTOR";
        } else if (staff instanceof SubMedicalStaff) {
            return "SUB_MEDICAL";
        } else if (staff instanceof NonMedicalStaff) {
            return "NON_MEDICAL";
        }
        throw new IllegalArgumentException("Unsupported staff type: " + staff.getClass().getSimpleName()
                + ". Add it to the schema and to PersonnelDAO first.");
    }

    private static List<Personnel> query(Connection conn, String sql, String idParameter) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (idParameter != null) {
                ps.setString(1, idParameter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                List<Personnel> list = new ArrayList<>();
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        }
    }

    private static Personnel mapRow(ResultSet rs) throws SQLException {
        String id = rs.getString("staff_id");
        String name = rs.getString("name");
        int age = rs.getInt("age");
        String gender = rs.getString("gender");
        String phone = rs.getString("phone_number");
        String address = rs.getString("address");
        double salary = Jdbc.getMoney(rs, "salary");

        String type = rs.getString("staff_type");
        switch (type) {
            case "DOCTOR":
                // Doctor(id, name, age, gender, phone, ADDRESS, SALARY, specialization, fee, schedule)
                return new Doctor(id, name, age, gender, phone, address, salary,
                        rs.getString("specialization"), Jdbc.getMoney(rs, "consult_fee"), rs.getString("schedule"));
            case "SUB_MEDICAL":
                // SubMedicalStaff(id, name, age, gender, phone, SALARY, ADDRESS, department, qualification, shift)
                return new SubMedicalStaff(id, name, age, gender, phone, salary, address,
                        rs.getString("sub_department"), rs.getString("qualification"), rs.getString("sub_shift"));
            case "NON_MEDICAL":
                // NonMedicalStaff(id, name, age, gender, phone, SALARY, ADDRESS, jobTitle, department, shift)
                return new NonMedicalStaff(id, name, age, gender, phone, salary, address,
                        rs.getString("job_title"), rs.getString("non_department"), rs.getString("non_shift"));
            default:
                throw new SQLException("Unknown staff_type '" + type + "' for staff " + id);
        }
    }
}
