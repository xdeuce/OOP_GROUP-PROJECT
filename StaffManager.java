import java.util.ArrayList;
import java.util.List;

/*
 * Business rules for hospital staff. Rules live here; SQL lives in PersonnelDAO.
 */
public class StaffManager {

    private final PersonnelDAO dao;

    public StaffManager() {
        this(new PersonnelDAO());
    }

    public StaffManager(PersonnelDAO dao) {
        this.dao = dao;
    }

    /** Adds a Doctor, SubMedicalStaff or NonMedicalStaff. */
    public void add(Personnel staff) {
        if (staff == null) {
            throw new IllegalArgumentException("Please provide a staff member and try again.");
        }
        String id = staff.getPersonnelID();
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("A staff member must have an ID.");
        }
        InputChecks.requireText(staff.getName(), "A staff member must have a name.");
        InputChecks.requireAge(staff.getAge(), "A staff member's");
        if (staff.getSalary() < 0) {
            throw new IllegalArgumentException("A salary cannot be negative.");
        }

        if (staff instanceof Doctor) {
            Doctor d = (Doctor) staff;
            InputChecks.requireText(d.getSpecialization(), "A doctor must have a specialization.");
            if (d.getConsultFee() < 0) {
                throw new IllegalArgumentException("A consultation fee cannot be negative.");
            }
        } else if (staff instanceof SubMedicalStaff) {
            InputChecks.requireText(((SubMedicalStaff) staff).getDepartment(), "Sub-medical staff must have a department.");
        } else if (staff instanceof NonMedicalStaff) {
            InputChecks.requireText(((NonMedicalStaff) staff).getJobTitle(), "Non-medical staff must have a job title.");
        }

        try {
            dao.save(staff);
        } catch (DuplicateRecordException e) {
            throw new IllegalArgumentException("A staff member with ID " + id + " already exists.", e);
        }
    }

    /** Returns the staff member, or throws IllegalArgumentException if the ID is unknown. */
    public Personnel find(String staffId) {
        String id = InputChecks.requireText(staffId, "Please enter a staff ID and try again.");
        Personnel found = dao.findById(id);
        if (found == null) {
            throw new IllegalArgumentException("No staff member found with ID " + id + ". Please check the ID and try again.");
        }
        return found;
    }

    public ArrayList<Personnel> getAll() {
        return new ArrayList<>(dao.findAll());
    }

    public List<Doctor> getAllDoctors() {
        return dao.findAllDoctors();
    }

    public void update(Personnel staff) {
        if (staff == null) {
            throw new IllegalArgumentException("Please provide a staff member and try again.");
        }
        InputChecks.requireText(staff.getName(), "A staff member must have a name.");
        InputChecks.requireAge(staff.getAge(), "A staff member's");
        if (staff.getSalary() < 0) {
            throw new IllegalArgumentException("A salary cannot be negative.");
        }
        if (!dao.update(staff)) {
            throw new IllegalArgumentException("No staff member found with ID " + staff.getPersonnelID() + ".");
        }
    }

    /** Removes a staff member who has no appointments. */
    public void remove(String staffId) {
        String id = InputChecks.requireText(staffId, "Please enter a staff ID and try again.");
        try {
            if (!dao.delete(id)) {
                throw new IllegalArgumentException("No staff member found with ID " + id + ". Please check the ID and try again.");
            }
        } catch (ReferenceViolationException e) {
            throw new IllegalArgumentException("Staff member " + id
                    + " cannot be removed because they still have appointments on record.", e);
        }
    }
}
