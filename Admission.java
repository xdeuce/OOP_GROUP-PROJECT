public class Admission {

    // Text used while a patient has not been discharge
    public static final String NOT_DISCHARGED = "Not Discharged";

    // Instance Variables
    private String admissionId;
    private Patient patient;
    private String roomNumber;
    private String ward;
    private String admissionDate;
    private String dischargeDate;
    private String status;

    // Constructor
    public Admission(String admissionId, Patient patient,
                     String roomNumber, String ward,
                     String admissionDate) {

        this.admissionId = admissionId;
        this.patient = patient;
        this.roomNumber = roomNumber;
        this.ward = ward;
        this.admissionDate = admissionDate;
        this.dischargeDate = NOT_DISCHARGED;
        this.status = "Admitted";

        patient.setWard(ward);
    }

    // Used ONLY by the database layer (package-private) to rebuild a saved admission exactly as
    // it was stored. Unlike the public constructor it does NOT change the patient's ward, which
    // matters for admissions that were discharged long ago.
    Admission(String admissionId, Patient patient, String roomNumber, String ward,
              String admissionDate, String dischargeDate, String status) {

        this.admissionId = admissionId;
        this.patient = patient;
        this.roomNumber = roomNumber;
        this.ward = ward;
        this.admissionDate = admissionDate;
        this.dischargeDate = dischargeDate;
        this.status = status;
    }

    // Getters
    public String getAdmissionId() {
        return admissionId;
    }

    public Patient getPatient() {
        return patient;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public String getWard() {
        return ward;
    }

    public String getAdmissionDate() {
        return admissionDate;
    }

    public String getDischargeDate() {
        return dischargeDate;
    }

    public String getStatus() {
        return status;
    }

    // Setters
    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public void setWard(String ward) {
        this.ward = ward;
        patient.setWard(ward);
    }

    // Admit Patient
    public void admitPatient() {
        if (status.equals("Admitted")) {
            System.out.println("Patient is already admitted.");
        } else {
            status = "Admitted";
            System.out.println("Patient admitted successfully.");
        }
    }

    // Discharge Patient
    public void dischargePatient(String dischargeDate) {

        if (status.equals("Discharged")) {
            System.out.println("Patient is already discharged.");
        } else {
            this.dischargeDate = dischargeDate;
            status = "Discharged";

            System.out.println("Patient discharged successfully.");
        }
    }

    // Change Room
    public void changeRoom(String newRoomNumber) {
        roomNumber = newRoomNumber;

        System.out.println("Room changed to " + newRoomNumber);
    }

    //Is Active
    public boolean isActive() {
        return status.equals("Admitted");
    }   

    // Display Admission Information
    public void displayAdmission() {
        System.out.println("Admission ID: " + admissionId);
        System.out.println("Patient Name: " + patient.getFullName());
        System.out.println("Patient ID: " + patient.getPatientId());
        System.out.println("Room Number: " + roomNumber);
        System.out.println("Ward: " + ward);
        System.out.println("Admission Date: " + admissionDate);
        System.out.println("Discharge Date: " + dischargeDate);
        System.out.println("Status: " + status);
    }
}