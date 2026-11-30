import java.util.ArrayList;
import java.time.LocalDate;

public class Hospital{
    private String hospitalName;
    private String location;
    private ArrayList<Patient> patients = new ArrayList<>();
    private ArrayList<Personnel> personnels = new ArrayList<>();
    private ArrayList<InventoryItem> inventoryItems = new ArrayList<>();
    private ArrayList<Admission> admissions = new ArrayList<>();
    private ArrayList<Bill> bills = new ArrayList<>();



    public Hospital(String hospitalName, String location){
        //will probably put seeters here later

        this.hospitalName = hospitalName;
        this.location = location;

    }

    public String getHospitalName() {
        return hospitalName;
    }

    public String getLocation() {
        return location;
    }

    public ArrayList<Patient> getPatients() {
        return patients;
    }

    public ArrayList<Personnel> getPersonnels() {
        return personnels;
    }

    public ArrayList<InventoryItem> getInventoryItems() {
        return inventoryItems;
    }

    public void setHospitalName(String hospitalName) {
        this.hospitalName = hospitalName;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public void setPatients(ArrayList<Patient> patients) {
        this.patients = patients;
    }

    public void setPersonnels(ArrayList<Personnel> personnels) {
        this.personnels = personnels;
    }

    public void setInventoryItems(ArrayList<InventoryItem> inventoryItems) {
        this.inventoryItems = inventoryItems;
    }

    private boolean isPersonnelIdUnique(String personnelId) {
        for (Personnel staff : personnels) {
            if (staff.getPersonnelID().equals(personnelId)) {
                return false;
            }
        }
        return true;
    }
    
    public boolean addDoctor(Doctor doctor) {

        if (doctor == null) {
            throw new IllegalArgumentException("Error: Doctor cannot be null.");
        }

        for (Personnel staff : personnels) {

            if (staff.getPersonnelID().equals(doctor.getPersonnelID())) {
                throw new IllegalArgumentException("Error: A staff member with this ID already exists.");
            }
        }

        personnels.add(doctor);

        System.out.println("Doctor successfully added!");

        return true;
    }        
        
 

    public boolean addSubMedicalStaff (SubMedicalStaff subMedicalStaff){
         
        if (subMedicalStaff == null) {
            throw new IllegalArgumentException("Error: field cannot be null.");
        }

        for (Personnel staff: personnels ){

            if (staff.getPersonnelID().equals(subMedicalStaff.getPersonnelID())){
                throw new IllegalArgumentException("Error: A staff member with this ID already exists.");
            }       

        }
        
        System.out.println("Staff successfully added!");
       
        personnels.add(subMedicalStaff);
        return true;

    }

    public boolean addNonmedicalStaff(NonMedicalStaff nonMedicalStaff){
         
        if (nonMedicalStaff == null) {
            throw new IllegalArgumentException("Error: field cannot be null.");
        }

        for (Personnel staff: personnels ){

            if (staff.getPersonnelID().equals(nonMedicalStaff.getPersonnelID())){
                throw new IllegalArgumentException("Error: A staff member with this ID already exists.");
            }       

        }
        

        System.out.println("Staff successfully added!");
       
        personnels.add(nonMedicalStaff);
        return true;

    }
    
    
  
   private Patient searchPatient(String patientId) {
        for (Patient existing : patients) {
            if (existing.getPatientId().equals(patientId)) {
                return existing;
            }
        }
        return null;
    }

    public Patient findPatient(String patientId) {
        Patient found = searchPatient(patientId);
        if (found == null) {
            throw new IllegalArgumentException("No patient found with ID " + patientId + ". Please check the ID and try again.");
        }
        return found;
    }

    public boolean registerPatient(Patient patient) {
        if (patient == null) {
            throw new IllegalArgumentException("Patient cannot be null");
        }
        // duplicate IDs are not allowed
        if (searchPatient(patient.getPatientId()) != null) {
            throw new IllegalArgumentException("A patient with ID " + patient.getPatientId() + " is already registered.");
        }
        return patients.add(patient);
    }

    public boolean updatePatientWard(String patientId, String newWard){

        if (patientId == null || patientId.isBlank()) {
            throw new IllegalArgumentException("Invalid patient ID.");
        }

        if (newWard == null || newWard.isBlank()) {
            throw new IllegalArgumentException("Invalid ward.");
        }

    
        Patient found = findPatient(patientId);

        
        found.setWard(newWard.trim());
        System.out.println("Patient's ward has been succeffuly changed.");
        return true;
    }

    public boolean updatePatientMedicalRecord(String patientId, String newMedicalRecord){

        if (patientId == null || patientId.isBlank()) {
            throw new IllegalArgumentException("Invalid patient ID.");
        }

        if (newMedicalRecord == null || newMedicalRecord.isBlank()) {
            throw new IllegalArgumentException("Invalid medical record.");
        }

    
        Patient found = findPatient(patientId);

        
        found.setMedicalRecord(newMedicalRecord.trim());
        System.out.println("Patient's medical record has been succeffuly changed.");
        return true;

    }

    private Admission searchAdmission(String admissionId) {
        for (Admission existing : admissions) {
            if (existing.getAdmissionId().equals(admissionId)) {
                return existing;
            }
        } 
        return null;
    }

    public boolean admitPatient(String patientId, String roomNumber, String ward, String admissionDate) {
        
        if (roomNumber == null || roomNumber.isBlank()) {
            throw new IllegalArgumentException("Please enter a room number and try again.");
        }
        if (ward == null || ward.isBlank()) {
            throw new IllegalArgumentException("Please enter a ward and try again.");
        }
        if (admissionDate == null || admissionDate.isBlank()) {
            throw new IllegalArgumentException("Please enter an admission date and try again.");
        }

        Patient patient = findPatient(patientId);
        for (Admission existing : admissions) {
            if (existing.getPatient().getPatientId().equals(patientId) && existing.isActive()) {
                throw new IllegalArgumentException("This patient is already admitted.");
            }
        }
        
        String admissionId = "AD-" + (admissions.size() + 1);
        admissions.add(new Admission(admissionId, patient, roomNumber.trim(), ward.trim(), admissionDate.trim()));
        return true;
    }

    public boolean dischargePatient(String admissionId, String dischargeDate) {
        
        if (admissionId == null || admissionId.isBlank()) {
            throw new IllegalArgumentException("Please enter an admission ID and try again.");
        }
        if (dischargeDate == null || dischargeDate.isBlank()) {
            throw new IllegalArgumentException("Please enter a discharge date and try again.");
        }

        Admission admission = searchAdmission(admissionId);
        if (admission == null) {
            throw new IllegalArgumentException("No admission found with ID " + admissionId + ". Please check the ID and try again.");
        }
        admission.dischargePatient(dischargeDate);
        System.out.println("Patient discharged successfully.");
        return true;
    }

    public boolean changePatientRoom(String admissionId, String newRoomNumber) {
        if (admissionId == null || admissionId.isBlank()) {
            throw new IllegalArgumentException("Please enter an admission ID and try again.");
        }
        if (newRoomNumber == null || newRoomNumber.isBlank()) {
            throw new IllegalArgumentException("Please enter a new room number and try again.");
        }
        Admission admission = searchAdmission(admissionId);
        if (admission == null) {
            throw new IllegalArgumentException("No admission found with ID " + admissionId + ". Please check the ID and try again.");
        }
        if (!admission.isActive()) {
            throw new IllegalArgumentException("This patient has already been discharged, so the room cannot be changed.");
        }
        admission.changeRoom(newRoomNumber.trim());
        return true;
    }

    private InventoryItem searchInventoryItem(String itemId){
        for (InventoryItem existing: inventoryItems){
            if (existing.getItemId().equals(itemId)){
                return existing;
            }
                
        }
        return null; 
    }


    private Bill searchBill(String billId) {
    for (Bill existing : bills) {
        if (existing.getBillId().equals(billId)) {
            return existing;
        }
    }
    return null;
}

    public boolean addInventoryItem(InventoryItem inventoryItem){
        if(inventoryItem == null){
            throw new IllegalArgumentException("Error: Please provide an inventory item and try again works better..");
        }

        for (InventoryItem item: inventoryItems){

            if (searchInventoryItem(inventoryItem.getItemId()) != null){
                throw new IllegalArgumentException("Error: An Item with this ID already exists.");
            }       

        }


         
        
        return inventoryItems.add(inventoryItem);
        
            


    }

    public boolean createBill(Patient patient){
         if (patient == null) {
            throw new IllegalArgumentException("Please select a patient before creating a bill.");
        }
        
        Patient registered = findPatient(patient.getPatientId());
        String billId = "BL-" + (bills.size() + 1);
        Bill bill = new Bill(billId, registered, LocalDate.now().toString());
        bills.add(bill);
        return bill;


    }

    public Bill getBillById(String billId){

        Bill bill = searchBill(billId);

        if (bill == null){
            throw new IllegalArgumentException("This Bill Id does not exist");
        }

        return bill;
    }

    public ArrayList<Bill> getBillsByDate(String date){
        if (date == null || date.isBlank()) {
            throw new IllegalArgumentException("Please enter a date and try again.");
        }

        ArrayList<Bill> matches = new ArrayList<>();
        for (Bill bill : bills) {
            if (bill.getDate().equals(date.trim())) {
                matches.add(bill);
            }
        }
        return matches;

    }

    public void validateBill(String billId){
        Bill bill = getBillById(billId);
        return bill.validate();
        
    }

    









    
    
    

    



}





