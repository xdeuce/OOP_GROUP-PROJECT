import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;

/**
 *Rules for appointments.
 *
 * Double-booking is prevented twice: this class checks first (to give a friendly message), and the
 * database has a UNIQUE rule on (doctor, date, time) as the final safety net if two receptionists
 * book the same slot at the very same moment.
 *
 * Dates must be written yyyy-MM-dd and times in 24-hour format such as 09:30.
 */
public class AppointmentManager {

    private final AppointmentDAO appointmentDao;
    private final PatientDAO patientDao;
    private final PersonnelDAO personnelDao;

    public AppointmentManager() {
        this(new AppointmentDAO(), new PatientDAO(), new PersonnelDAO());
    }

    public AppointmentManager(AppointmentDAO appointmentDao, PatientDAO patientDao, PersonnelDAO personnelDao) {
        this.appointmentDao = appointmentDao;
        this.patientDao = patientDao;
        this.personnelDao = personnelDao;
    }

    public Appointment schedule(String patientId, String doctorId, String date, String time, String reason) {
        String pid = InputChecks.requireText(patientId, "Please enter a patient ID and try again.");
        String did = InputChecks.requireText(doctorId, "Please enter a doctor ID and try again.");
        LocalDate day = InputChecks.parseDate(date, "date");
        LocalTime clock = InputChecks.parseTime(time, "time");
        String why = InputChecks.requireText(reason, "Please enter a reason for the appointment.");

        try {
            return Transaction.execute("Scheduling appointment", conn -> {
                Patient patient = patientDao.findById(conn, pid);
                if (patient == null) {
                    throw new IllegalArgumentException("No patient found with ID " + pid + ". Please check the ID and try again.");
                }
                if (!personnelDao.doctorExists(conn, did)) {
                    throw new IllegalArgumentException("No doctor found with ID " + did + ". Please check the ID and try again.");
                }
                if (appointmentDao.isDoctorBusy(conn, did, day, clock, null)) {
                    throw busy(clock, day);
                }
                String id = IdGenerator.next(conn, "AP");
                Appointment appointment = new Appointment(id, patient, did, day.toString(), clock.toString(), why);
                appointmentDao.insert(conn, appointment);
                return appointment;
            });
        } catch (DuplicateRecordException e) {
            if (e.isDuplicateOn(AppointmentDAO.DOCTOR_SLOT_KEY)) {
                throw busy(clock, day);
            }
            throw e;
        }
    }

    public ArrayList<Appointment> getByDoctor(String doctorId) {
        String did = InputChecks.requireText(doctorId, "Please enter a doctor ID and try again.");
        if (!personnelDao.doctorExists(did)) {
            throw new IllegalArgumentException("No doctor found with this ID " + did + " Please check the ID and try again.");
        }
        return new ArrayList<>(appointmentDao.findByDoctor(did));
    }

    public ArrayList<Appointment> getByPatient(String patientId) {
        String pid = InputChecks.requireText(patientId, "Please enter a patient ID and try again.");
        return new ArrayList<>(appointmentDao.findByPatient(pid));
    }

    public Appointment find(String appointmentId) {
        String id = InputChecks.requireText(appointmentId, "Please enter an appointment ID and try again.");
        Appointment found = appointmentDao.findById(id);
        if (found == null) {
            throw new IllegalArgumentException("No appointment found with ID " + id + ". Please check the ID and try again.");
        }
        return found;
    }

    public void cancel(String appointmentId) {
        String id = InputChecks.requireText(appointmentId, "Please enter an appointment ID and try again.");

        Transaction.inTransaction("Cancelling appointment " + id, conn -> {
            Appointment appointment = lockAndLoad(conn, id);
            if (appointment.getStatus().equalsIgnoreCase("Cancelled")) {
                throw new IllegalArgumentException("This appointment has already been cancelled.");
            }
            appointment.cancelAppointment();
            appointmentDao.update(conn, appointment);
        });
    }

    public void reschedule(String appointmentId, String newDate, String newTime) {
        String id = InputChecks.requireText(appointmentId, "Please enter an appointment ID and try again.");
        LocalDate day = InputChecks.parseDate(newDate, "date");
        LocalTime clock = InputChecks.parseTime(newTime, "time");

        try {
            Transaction.inTransaction("Rescheduling appointment " + id, conn -> {
                Appointment appointment = lockAndLoad(conn, id);
                if (appointment.getStatus().equalsIgnoreCase("Cancelled")) {
                    throw new IllegalArgumentException("A cancelled appointment cannot be rescheduled. Please book a new one.");
                }
                // The appointment's own ID is ignored so it cannot clash with itself.
                if (appointmentDao.isDoctorBusy(conn, appointment.getDoctorId(), day, clock, id)) {
                    throw busy(clock, day);
                }
                appointment.rescheduleAppointment(day.toString(), clock.toString());
                appointmentDao.update(conn, appointment);
            });
        } catch (DuplicateRecordException e) {
            if (e.isDuplicateOn(AppointmentDAO.DOCTOR_SLOT_KEY)) {
                throw busy(clock, day);
            }
            throw e;
        }
    }

    private Appointment lockAndLoad(Connection conn, String id) throws SQLException {
        if (!appointmentDao.lockById(conn, id)) {
            throw new IllegalArgumentException("No appointment found with ID " + id + ". Please check the ID and try again.");
        }
        return appointmentDao.findById(conn, id);
    }

    private static IllegalArgumentException busy(LocalTime time, LocalDate date) {
        return new IllegalArgumentException("This doctor already has an appointment at " + time + " on " + date
                + ". Please choose another time.");
    }
}
