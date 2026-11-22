public class Patient {

    // Instance Variables
    private String patientId;
    private String fullName;
    private int age;
    private String gender;
    private String phoneNumber;
    private String address;
    private String medicalRecord;
    private String ward;

    // Constructor
    public Patient(String patientId, String fullName, int age,
                   String gender, String phoneNumber, String address) {

        this.patientId = patientId;
        this.fullName = fullName;
        this.age = age;
        this.gender = gender;
        this.phoneNumber = phoneNumber;
        this.address = address;
        this.medicalRecord = "";
        this.ward = "Not Assigned";
    }

    // Getters
    public String getPatientId() {
        return patientId;
    }

    public String getFullName() {
        return fullName;
    }

    public int getAge() {
        return age;
    }

    public String getGender() {
        return gender;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getAddress() {
        return address;
    }

    public String getMedicalRecord() {
        return medicalRecord;
    }

    public String getWard() {
        return ward;
    }

    // Setters
    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public void setMedicalRecord(String medicalRecord) {
        this.medicalRecord = medicalRecord;
    }

    public void setWard(String ward) {
        this.ward = ward;
    }

    // Update Medical Record
    public void updateMedicalRecord(String newRecord) {
        medicalRecord = newRecord;
        System.out.println("Medical record updated successfully.");
    }

    // Assign Ward
    public void assignWard(String ward) {
        this.ward = ward;
        System.out.println("Patient assigned to " + ward);
    }

    // Display Patient Information
    public void displayPatient() {
        System.out.println("Patient ID: " + patientId);
        System.out.println("Full Name: " + fullName);
        System.out.println("Age: " + age);
        System.out.println("Gender: " + gender);
        System.out.println("Phone Number: " + phoneNumber);
        System.out.println("Address: " + address);
        System.out.println("Medical Record: " + medicalRecord);
        System.out.println("Ward: " + ward);
    }
}