import java.time.LocalDate;
import java.util.ArrayList;

/**
 * Business rules for bills.
 *
 * IMPORTANT: a Bill you get back is a SNAPSHOT of what is in the database. Calling
 * bill.addCharge(...) on that object changes only your copy. To change the saved bill, use
 * addCharge(billId, ...) and validate(billId)
 */
public class BillingManager {

    private final BillDAO billDao;
    private final PatientDAO patientDao;

    public BillingManager() {
        this(new BillDAO(), new PatientDAO());
    }

    public BillingManager(BillDAO billDao, PatientDAO patientDao) {
        this.billDao = billDao;
        this.patientDao = patientDao;
    }

    /** Creates an empty bill dated today for a registered patient. */
    public Bill create(Patient patient) {
        if (patient == null) {
            throw new IllegalArgumentException("Please select a patient before creating a bill.");
        }
        String patientId = InputChecks.requireText(patient.getPatientId(), "Please select a patient before creating a bill.");

        return Transaction.execute("Creating bill", conn -> {
            Patient registered = patientDao.findById(conn, patientId);
            if (registered == null) {
                throw new IllegalArgumentException("No patient found with ID " + patientId + ". Please check the ID and try again.");
            }
            String billId = IdGenerator.next(conn, "BL");
            Bill bill = new Bill(billId, registered, LocalDate.now().toString());
            billDao.insert(conn, bill);
            return bill;
        });
    }

    public Bill find(String billId) {
        String id = InputChecks.requireText(billId, "Please enter a bill ID and try again.");
        Bill bill = billDao.findById(id);
        if (bill == null) {
            throw new IllegalArgumentException("No bill found with ID " + id + ". Please check the ID and try again");
        }
        return bill;
    }

    public ArrayList<Bill> getByDate(String date) {
        LocalDate day = InputChecks.parseDate(date, "date");
        return new ArrayList<>(billDao.findByDate(day));
    }

    public ArrayList<Bill> getByPatient(String patientId) {
        String id = InputChecks.requireText(patientId, "Please enter a patient ID and try again.");
        return new ArrayList<>(billDao.findByPatient(id));
    }

    /** Adds one charge to a saved bill and returns the updated bill. */
    public Bill addCharge(String billId, String description, double amount) {
        String id = InputChecks.requireText(billId, "Please enter a bill ID and try again.");

        return Transaction.execute("Adding a charge to bill " + id, conn -> {
            Bill bill = lockAndLoad(conn, id);
            // The Bill class checks the description, the amount and whether the bill is locked.
            bill.addCharge(description, amount);
            String cleaned = description.trim();
            billDao.insertCharge(conn, id, cleaned, amount);
            return bill;
        });
    }

    /** Validates (locks) a saved bill. Returns true when it worked. */
    public boolean validate(String billId) {
        String id = InputChecks.requireText(billId, "Please enter a bill ID and try again.");

        return Transaction.execute("Validating bill " + id, conn -> {
            Bill bill = lockAndLoad(conn, id);
            boolean ok = bill.validate();   // throws if already validated, empty, or total <= 0
            billDao.markValidated(conn, id);
            return ok;
        });
    }

    private Bill lockAndLoad(java.sql.Connection conn, String id) throws java.sql.SQLException {
        if (!billDao.lockById(conn, id)) {
            throw new IllegalArgumentException("No bill found with ID " + id + ". Please check the ID and try again");
        }
        return billDao.findById(conn, id);
    }
}
