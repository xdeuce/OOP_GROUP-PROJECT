import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * All SQL for bills. A Bill is stored as one row in "bill" plus one row per charge in
 * "bill_charge" (the two parallel ArrayLists in the Bill class become that table).
 * A bill and all its charges are loaded together in ONE query.
 */
public class BillDAO implements DAO<Bill> {

    private static final String SELECT =
            "SELECT b.bill_id, b.bill_date, b.validated, " + PatientDAO.COLUMNS + ", c.description, c.amount "
            + "FROM bill b JOIN patient p ON p.patient_id = b.patient_id "
            + "LEFT JOIN bill_charge c ON c.bill_id = b.bill_id ";

    private static final String ORDER = " ORDER BY b.bill_date, b.bill_id, c.charge_id";

    // ---------- public API ----------

    /** Saves the bill and every charge it already has, in one transaction. */
    @Override
    public void save(Bill bill) {
        Transaction.inTransaction("Saving bill " + bill.getBillId(), conn -> insert(conn, bill));
    }

    @Override
    public Bill findById(String id) {
        return Transaction.read("Finding bill " + id, conn -> findById(conn, id));
    }

    @Override
    public List<Bill> findAll() {
        return Transaction.read("Listing bills", conn -> query(conn, SELECT + ORDER, null));
    }

    public List<Bill> findByDate(LocalDate date) {
        return Transaction.read("Listing bills of " + date, conn -> {
            try (PreparedStatement ps = conn.prepareStatement(SELECT + "WHERE b.bill_date = ?" + ORDER)) {
                Jdbc.setDate(ps, 1, date);
                try (ResultSet rs = ps.executeQuery()) {
                    return mapBills(rs);
                }
            }
        });
    }

    public List<Bill> findByPatient(String patientId) {
        return Transaction.read("Listing bills of patient " + patientId,
                conn -> query(conn, SELECT + "WHERE b.patient_id = ?" + ORDER, patientId));
    }

    /** Only the validated flag can change on an existing bill; charges are added one at a time. */
    @Override
    public boolean update(Bill bill) {
        return Transaction.execute("Updating bill " + bill.getBillId(), conn -> {
            try (PreparedStatement ps = conn.prepareStatement("UPDATE bill SET validated = ? WHERE bill_id = ?")) {
                ps.setBoolean(1, bill.isValidated());
                ps.setString(2, bill.getBillId());
                return ps.executeUpdate() > 0;
            }
        });
    }

    /** Deletes the bill and its charges (ON DELETE CASCADE). */
    @Override
    public boolean delete(String id) {
        return Transaction.execute("Deleting bill " + id, conn -> {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM bill WHERE bill_id = ?")) {
                ps.setString(1, id);
                return ps.executeUpdate() > 0;
            }
        });
    }

    // ---------- Connection-aware versions ----------

    void insert(Connection conn, Bill bill) throws SQLException {
        String sql = "INSERT INTO bill (bill_id, patient_id, bill_date, validated) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, bill.getBillId());
            ps.setString(2, bill.patient().getPatientId());
            Jdbc.setDate(ps, 3, LocalDate.parse(bill.getDate()));
            ps.setBoolean(4, bill.isValidated());
            ps.executeUpdate();
        }
        List<String> descriptions = bill.getDescriptions();
        List<Double> amounts = bill.getAmount();
        for (int i = 0; i < descriptions.size(); i++) {
            insertCharge(conn, bill.getBillId(), descriptions.get(i), amounts.get(i));
        }
    }

    void insertCharge(Connection conn, String billId, String description, double amount) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO bill_charge (bill_id, description, amount) VALUES (?, ?, ?)")) {
            ps.setString(1, billId);
            ps.setString(2, description);
            ps.setBigDecimal(3, Jdbc.money(amount));
            ps.executeUpdate();
        }
    }

    void markValidated(Connection conn, String billId) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE bill SET validated = 1 WHERE bill_id = ?")) {
            ps.setString(1, billId);
            ps.executeUpdate();
        }
    }

    Bill findById(Connection conn, String id) throws SQLException {
        List<Bill> found = query(conn, SELECT + "WHERE b.bill_id = ?" + ORDER, id);
        return found.isEmpty() ? null : found.get(0);
    }

    boolean lockById(Connection conn, String id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM bill WHERE bill_id = ? FOR UPDATE")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // ---------- mapping ----------

    private static List<Bill> query(Connection conn, String sql, String parameter) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            if (parameter != null) {
                ps.setString(1, parameter);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return mapBills(rs);
            }
        }
    }

    /**
     * The query returns one row per charge (a bill with 3 charges = 3 rows), so rows are grouped
     * by bill_id. A validated bill is rebuilt by adding its charges FIRST and calling validate()
     * last, because a validated bill refuses new charges.
     */
    private static List<Bill> mapBills(ResultSet rs) throws SQLException {
        List<Bill> bills = new ArrayList<>();
        Bill current = null;
        String currentId = null;
        boolean currentIsValidated = false;

        while (rs.next()) {
            String id = rs.getString("bill_id");
            if (!id.equals(currentId)) {
                if (current != null && currentIsValidated) {
                    current.validate();
                }
                current = new Bill(id, PatientDAO.mapRow(rs), Jdbc.getDate(rs, "bill_date").toString());
                currentIsValidated = rs.getBoolean("validated");
                currentId = id;
                bills.add(current);
            }
            String description = rs.getString("description");
            if (description != null) {
                current.addCharge(description, Jdbc.getMoney(rs, "amount"));
            }
        }
        if (current != null && currentIsValidated) {
            current.validate();
        }
        return bills;
    }
}
