public class Appointment {
    

    // Instance Variables
    private String appointmentId;
    private Patient patient;
    private String doctorId;
    private String appointmentDate;
    private String appointmentTime;
    private String reason;
    private String status;

    // Constructor
    public Appointment(String appointmentId, Patient patient,
                       String doctorId, String appointmentDate,
                       String appointmentTime, String reason) {

        this.appointmentId = appointmentId;
        this.patient = patient;
        this.doctorId = doctorId;
        this.appointmentDate = appointmentDate;
        this.appointmentTime = appointmentTime;
        this.reason = reason;
        this.status = "Scheduled";
    }

    // Used ONLY by the database layer (package-private) to rebuild an appointment exactly as it
    // was saved, including its status, without printing anything or changing other objects.
    Appointment(String appointmentId, Patient patient, String doctorId, String appointmentDate,
                String appointmentTime, String reason, String status) {

        this.appointmentId = appointmentId;
        this.patient = patient;
        this.doctorId = doctorId;
        this.appointmentDate = appointmentDate;
        this.appointmentTime = appointmentTime;
        this.reason = reason;
        this.status = status;
    }

    // Getters
    public String getAppointmentId() {
        return appointmentId;
    }

    public Patient getPatient() {
        return patient;
    }

    public String getDoctorId() {
        return doctorId;
    }

    public String getAppointmentDate() {
        return appointmentDate;
    }

    public String getAppointmentTime() {
        return appointmentTime;
    }

    public String getReason() {
        return reason;
    }

    public String getStatus() {
        return status;
    }

    // Setters
    public void setReason(String reason) {
        this.reason = reason;
    }

    // Schedule Appointment
    public void scheduleAppointment() {
        status = "Scheduled";
        System.out.println("Appointment scheduled successfully.");
    }

    // Cancel Appointment
    public void cancelAppointment() {

        if (status.equals("Cancelled")) {
            System.out.println("Appointment already cancelled.");
        } else {
            status = "Cancelled";
            System.out.println("Appointment cancelled successfully.");
        }
    }

    // Reschedule Appointment
    public void rescheduleAppointment(String newDate, String newTime) {

        if (status.equals("Cancelled")) {
            System.out.println("Cannot reschedule a cancelled appointment.");
        } else {
            appointmentDate = newDate;
            appointmentTime = newTime;
            status = "Rescheduled";

            System.out.println("Appointment rescheduled successfully.");
        }
    }

    // Display Appointment Information
    public void displayAppointment() {

        System.out.println("Appointment ID: " + appointmentId);
        System.out.println("Patient Name: " + patient.getFullName());
        System.out.println("Patient ID: " + patient.getPatientId());
        System.out.println("Doctor ID: " + doctorId);
        System.out.println("Appointment Date: " + appointmentDate);
        System.out.println("Appointment Time: " + appointmentTime);
        System.out.println("Reason: " + reason);
        System.out.println("Status: " + status);
    }

    
}
