import java.util.ArrayList;

// Business rules for patient
public class PatientManager {

    private final PatientDAO dao;

    public PatientManager() {
        this(new PatientDAO());
    }

    public PatientManager(PatientDAO dao) {
        this.dao = dao;
    }

    public void register(Patient patient) {
        if (patient == null) {
            throw new IllegalArgumentException("Patient cannot be null");
        }
        String id = InputChecks.requireText(patient.getPatientId(), "A patient must have an ID.");
        InputChecks.requireText(patient.getFullName(), "A patient must have a name.");
        InputChecks.requireAge(patient.getAge(), "A patient's");

        try {
            dao.save(patient);
        } catch (DuplicateRecordException e) {
            throw new IllegalArgumentException("A patient with ID " + id + " is already registered.", e);
        }
    }

    /* Returns the patient, or throws IllegalArgumentException if the ID is unknown. */
    public Patient find(String patientId) {
        String id = InputChecks.requireText(patientId, "Please enter a patient ID and try again.");
        Patient found = dao.findById(id);
        if (found == null) {
            throw new IllegalArgumentException("No patient found with ID " + id + ". Please check the ID and try again.");
        }
        return found;
    }

    public ArrayList<Patient> getAll() {
        return new ArrayList<>(dao.findAll());
    }

    public ArrayList<Patient> searchByName(String fragment) {
        String text = InputChecks.requireText(fragment, "Please enter a name to search for.");
        return new ArrayList<>(dao.findByName(text));
    }

    public void updateWard(String patientId, String newWard) {
        String id = InputChecks.requireText(patientId, "Please enter a patient ID and try again.");
        String ward = InputChecks.requireText(newWard, "Please enter a ward and try again.");
        change(id, patient -> patient.setWard(ward));
    }

    public void updateMedicalRecord(String patientId, String newMedicalRecord) {
        String id = InputChecks.requireText(patientId, "Please enter a patient ID and try again.");
        String record = InputChecks.requireText(newMedicalRecord, "Please enter a medical record and try again.");
        change(id, patient -> patient.setMedicalRecord(record));
    }

    public void updateContact(String patientId, String phoneNumber, String address) {
        String id = InputChecks.requireText(patientId, "Please enter a patient ID and try again.");
        change(id, patient -> {
            if (phoneNumber != null) {
                patient.setPhoneNumber(phoneNumber.trim());
            }
            if (address != null) {
                patient.setAddress(address.trim());
            }
        });
    }

    /* Removes a patient who has no admissions, appointments or bills. */
    public void remove(String patientId) {
        String id = InputChecks.requireText(patientId, "Please enter a patient ID and try again.");
        try {
            if (!dao.delete(id)) {
                throw new IllegalArgumentException("No patient found with ID " + id + ". Please check the ID and try again.");
            }
        } catch (ReferenceViolationException e) {
            throw new IllegalArgumentException("Patient " + id
                    + " cannot be removed because admissions, appointments or bills exist for them.", e);
        }
    }


    private void change(String id, java.util.function.Consumer<Patient> modification) {
        Transaction.inTransaction("Updating patient " + id, conn -> {
            if (!dao.lockById(conn, id)) {
                throw new IllegalArgumentException("No patient found with ID " + id + ". Please check the ID and try again.");
            }
            Patient patient = dao.findById(conn, id);
            modification.accept(patient);
            dao.update(conn, patient);
        });
    }
}
