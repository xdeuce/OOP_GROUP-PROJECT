import java.time.LocalDate;
import java.util.ArrayList;

/**
 * Hospital hands every request to a manager, and the managers use the database.
 *     Hospital  ->  Managers (rules)  ->  DAOs (SQL)  ->  MySQL
 *
 *
 * Hospital (a Patient, a Bill, a Drug...) are SNAPSHOTS. Changing such an object in Java does not
 * change the database. To change saved data, call the matching Hospital method, for example
 * addChargeToBill(...) instead of bill.addCharge(...), and removeStock(...) instead of
 * item.removeStock(...).
 */
public class Hospital {
    private String hospitalName;
    private String location;

    private final StaffManager staffManager;
    private final PatientManager patientManager;
    private final AdmissionManager admissionManager;
    private final AppointmentManager appointmentManager;
    private final BillingManager billingManager;
    private final InventoryManager inventoryManager;

    public Hospital(String hospitalName, String location) {
        this.hospitalName = hospitalName;
        this.location = location;

        this.staffManager = new StaffManager();
        this.patientManager = new PatientManager();
        this.admissionManager = new AdmissionManager();
        this.appointmentManager = new AppointmentManager();
        this.billingManager = new BillingManager();
        this.inventoryManager = new InventoryManager();
    }

    public String getHospitalName() {
        return hospitalName;
    }

    public String getLocation() {
        return location;
    }

    public void setHospitalName(String hospitalName) {
        this.hospitalName = hospitalName;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    // Everything these return is read fresh from the database each time they are called.
    public ArrayList<Patient> getPatients() {
        return patientManager.getAll();
    }

    public ArrayList<Personnel> getPersonnels() {
        return staffManager.getAll();
    }

    public ArrayList<InventoryItem> getInventoryItems() {
        return inventoryManager.getAll();
    }

    //STAFF

    public boolean addDoctor(Doctor doctor) {
        staffManager.add(doctor);
        return true;
    }

    public boolean addSubMedicalStaff(SubMedicalStaff subMedicalStaff) {
        staffManager.add(subMedicalStaff);
        return true;
    }

    public boolean addNonMedicalStaff(NonMedicalStaff nonMedicalStaff) {
        staffManager.add(nonMedicalStaff);
        return true;
    }

    public Personnel findPersonnel(String staffId) {
        return staffManager.find(staffId);
    }

    /** Saves changes made to a staff object you loaded earlier (phone, salary, schedule...). */
    public boolean updatePersonnel(Personnel staff) {
        staffManager.update(staff);
        return true;
    }

    public boolean removePersonnel(String staffId) {
        staffManager.remove(staffId);
        return true;
    }

    //PATIENTS

    public Patient findPatient(String patientId) {
        return patientManager.find(patientId);
    }

    public ArrayList<Patient> searchPatientsByName(String nameFragment) {
        return patientManager.searchByName(nameFragment);
    }

    public boolean registerPatient(Patient patient) {
        patientManager.register(patient);
        return true;
    }

    public boolean updatePatientWard(String patientId, String newWard) {
        patientManager.updateWard(patientId, newWard);
        return true;
    }

    public boolean updatePatientMedicalRecord(String patientId, String newMedicalRecord) {
        patientManager.updateMedicalRecord(patientId, newMedicalRecord);
        return true;
    }

    public boolean updatePatientContact(String patientId, String phoneNumber, String address) {
        patientManager.updateContact(patientId, phoneNumber, address);
        return true;
    }

    //ADMISSIONS

    /** Returns the new admission ID. Dates are written yyyy-MM-dd. */
    public String admitPatient(String patientId, String roomNumber, String ward, String admissionDate) {
        return admissionManager.admit(patientId, roomNumber, ward, admissionDate);
    }

    public boolean dischargePatient(String admissionId, String dischargeDate) {
        admissionManager.discharge(admissionId, dischargeDate);
        return true;
    }

    public boolean changePatientRoom(String admissionId, String newRoomNumber) {
        admissionManager.changeRoom(admissionId, newRoomNumber);
        return true;
    }

    public Admission findAdmission(String admissionId) {
        return admissionManager.find(admissionId);
    }

    public ArrayList<Admission> getActiveAdmissions() {
        return admissionManager.getActiveAdmissions();
    }

    //INVENTORY

    public boolean addInventoryItem(InventoryItem inventoryItem) {
        inventoryManager.addItem(inventoryItem);
        return true;
    }

    public Equipment findEquipment(String itemId) {
        return inventoryManager.findEquipment(itemId);
    }

    public Drug findDrug(String itemId) {
        return inventoryManager.findDrug(itemId);
    }

    /** Receives stock and returns the new quantity. The reason is saved in the item's history. */
    public int addStock(String itemId, int amount, String reason) {
        return inventoryManager.addStock(itemId, amount, reason);
    }

    /** Issues stock (e.g. dispensing) and returns the new quantity. */
    public int removeStock(String itemId, int amount, String reason) {
        return inventoryManager.removeStock(itemId, amount, reason);
    }

    public ArrayList<StockMovement> getStockHistory(String itemId) {
        return inventoryManager.getStockHistory(itemId);
    }

    public ArrayList<InventoryItem> getItemsNeedingRestock() {
        return inventoryManager.getItemsNeedingRestock();
    }

    public ArrayList<Drug> getDrugsExpiringWithin(int days) {
        return inventoryManager.getDrugsExpiringWithin(days);
    }

    public ArrayList<Equipment> getEquipmentDueForService() {
        return inventoryManager.getEquipmentDueForService();
    }

    public boolean updateInventoryDetails(InventoryItem item) {
        inventoryManager.updateDetails(item);
        return true;
    }

    public boolean removeInventoryItem(String itemId) {
        inventoryManager.remove(itemId);
        return true;
    }

    // Equipment life-cycle: each one applies the matching Equipment rule and saves the result.
    public void assignEquipmentToUse(String itemId) {
        inventoryManager.assignToUse(itemId);
    }

    public void returnEquipmentToStore(String itemId) {
        inventoryManager.returnToStore(itemId);
    }

    public void sendEquipmentForRepair(String itemId) {
        inventoryManager.sendForRepair(itemId);
    }

    public void completeEquipmentRepair(String itemId, LocalDate serviceDate) {
        inventoryManager.completeRepair(itemId, serviceDate);
    }

    public void recordEquipmentService(String itemId, LocalDate serviceDate) {
        inventoryManager.recordService(itemId, serviceDate);
    }

    public void retireEquipment(String itemId) {
        inventoryManager.retire(itemId);
    }

    //BILLS

    public Bill createBill(Patient patient) {
        return billingManager.create(patient);
    }

    public Bill getBillById(String billId) {
        return billingManager.find(billId);
    }

    public ArrayList<Bill> getBillsByDate(String date) {
        return billingManager.getByDate(date);
    }

    public ArrayList<Bill> getBillsByPatient(String patientId) {
        return billingManager.getByPatient(patientId);
    }

    /** Adds a charge to a saved bill and returns the updated bill. */
    public Bill addChargeToBill(String billId, String description, double amount) {
        return billingManager.addCharge(billId, description, amount);
    }

    public boolean validateBill(String billId) {
        return billingManager.validate(billId);
    }

    //APPOINTMENTS

    /** Dates are written yyyy-MM-dd and times in 24-hour format, e.g. 09:30. */
    public Appointment scheduleAppointment(String patientId, String doctorId,
                                           String date, String time, String reason) {
        return appointmentManager.schedule(patientId, doctorId, date, time, reason);
    }

    public ArrayList<Appointment> getAppointmentsByDoctor(String doctorId) {
        return appointmentManager.getByDoctor(doctorId);
    }

    public ArrayList<Appointment> getAppointmentsByPatient(String patientId) {
        return appointmentManager.getByPatient(patientId);
    }

    public boolean cancelAppointment(String appointmentId) {
        appointmentManager.cancel(appointmentId);
        return true;
    }

    public boolean rescheduleAppointment(String appointmentId, String newDate, String newTime) {
        appointmentManager.reschedule(appointmentId, newDate, newTime);
        return true;
    }
}
