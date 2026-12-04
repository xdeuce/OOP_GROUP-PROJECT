import java.time.LocalDate;
import java.util.ArrayList;

/**
 * Admitting a patient touches two tables (the new admission AND
 * the patient's ward), so it runs as one transaction: both are saved or neither is.
 */
public class AdmissionManager {

    private final AdmissionDAO admissionDao;
    private final PatientDAO patientDao;

    public AdmissionManager() {
        this(new AdmissionDAO(), new PatientDAO());
    }

    public AdmissionManager(AdmissionDAO admissionDao, PatientDAO patientDao) {
        this.admissionDao = admissionDao;
        this.patientDao = patientDao;
    }

    /* Admits a patient and returns the new admission ID (AD-1, AD-2, ...) */
    public String admit(String patientId, String roomNumber, String ward, String admissionDate) {
        String room = InputChecks.requireText(roomNumber, "Please enter a room number and try again.");
        String wardName = InputChecks.requireText(ward, "Please enter a ward and try again.");
        LocalDate date = InputChecks.parseDate(admissionDate, "admission date");
        String id = InputChecks.requireText(patientId, "Please enter a patient ID and try again.");

        try {
            return Transaction.execute("Admitting patient " + id, conn -> {
                // Lock the patient so two people cannot admit the same patient at the same moment.
                if (!patientDao.lockById(conn, id)) {
                    throw new IllegalArgumentException("No patient found with ID " + id + ". Please check the ID and try again.");
                }
                if (admissionDao.hasActiveAdmission(conn, id)) {
                    throw new IllegalArgumentException("This patient is already admitted.");
                }
                Patient patient = patientDao.findById(conn, id);
                String admissionId = IdGenerator.next(conn, "AD");

                Admission admission = new Admission(admissionId, patient, room, wardName, date.toString());
                admissionDao.insert(conn, admission);   // the Admission constructor also set the patient's ward...
                patientDao.update(conn, patient);       // ...so save the patient too
                return admissionId;
            });
        } catch (DuplicateRecordException e) {
            throw new IllegalArgumentException("This patient is already admitted.", e);
        }
    }

    public void discharge(String admissionId, String dischargeDate) {
        String id = InputChecks.requireText(admissionId, "Please enter an admission ID and try again.");
        LocalDate date = InputChecks.parseDate(dischargeDate, "discharge date");

        Transaction.inTransaction("Discharging admission " + id, conn -> {
            Admission admission = lockAndLoad(conn, id);
            if (!admission.isActive()) {
                throw new IllegalArgumentException("This patient has already been discharged.");
            }
            if (date.isBefore(LocalDate.parse(admission.getAdmissionDate()))) {
                throw new IllegalArgumentException("The discharge date cannot be before the admission date ("
                        + admission.getAdmissionDate() + ").");
            }
            admission.dischargePatient(date.toString());
            admissionDao.update(conn, admission);
        });
    }

    public void changeRoom(String admissionId, String newRoomNumber) {
        String id = InputChecks.requireText(admissionId, "Please enter an admission ID and try again.");
        String room = InputChecks.requireText(newRoomNumber, "Please enter a new room number and try again.");

        Transaction.inTransaction("Changing room of admission " + id, conn -> {
            Admission admission = lockAndLoad(conn, id);
            if (!admission.isActive()) {
                throw new IllegalArgumentException("This patient has already been discharged, so the room cannot be changed.");
            }
            admission.changeRoom(room);
            admissionDao.update(conn, admission);
        });
    }

    public Admission find(String admissionId) {
        String id = InputChecks.requireText(admissionId, "Please enter an admission ID and try again.");
        Admission found = admissionDao.findById(id);
        if (found == null) {
            throw new IllegalArgumentException("No admission found with ID " + id + ". Please check the ID and try again.");
        }
        return found;
    }

    /** Patients who are in the hospital right now. */
    public ArrayList<Admission> getActiveAdmissions() {
        return new ArrayList<>(admissionDao.findActive());
    }

    public ArrayList<Admission> getAdmissionsByPatient(String patientId) {
        String id = InputChecks.requireText(patientId, "Please enter a patient ID and try again.");
        return new ArrayList<>(admissionDao.findByPatient(id));
    }

    private Admission lockAndLoad(java.sql.Connection conn, String id) throws java.sql.SQLException {
        if (!admissionDao.lockById(conn, id)) {
            throw new IllegalArgumentException("No admission found with ID " + id + ". Please check the ID and try again.");
        }
        return admissionDao.findById(conn, id);
    }
}
