import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Scanner;

public class Menu {

    private static final Scanner INPUT = new Scanner(System.in);
    private static Hospital hospital;

    public static void main(String[] args) {
        if (!DatabaseConnection.isReachable()) {
            System.out.println("Cannot connect to the database at " + DatabaseConnection.url());
            System.out.println("Check that MySQL is running, schema.sql has been run, and db.properties is correct.");
            return;
        }

        hospital = new Hospital("Korle Bu", "Accra");
        boolean running = true;
        while (running) {
            int c = choose("=== " + hospital.getHospitalName() + ", " + hospital.getLocation() + " ===",
                    "Staff", "Patients", "Admissions", "Appointments", "Billing", "Inventory");
            switch (c) {
                case 1: staffMenu(); break;
                case 2: patientMenu(); break;
                case 3: admissionMenu(); break;
                case 4: appointmentMenu(); break;
                case 5: billingMenu(); break;
                case 6: inventoryMenu(); break;
                default: running = false;
            }
        }
        System.out.println("Goodbye.");
    }

    //Staff menu

    private static void staffMenu() {
        while (true) {
            int c = choose("--- Staff ---", "Add doctor", "Add nurse / sub-medical staff", "Add non-medical staff",
                    "List all staff", "Find staff by ID", "Remove staff");
            if (c == 0) return;
            attempt(() -> {
                switch (c) {
                    case 1: addDoctor(); break;
                    case 2: addSubMedical(); break;
                    case 3: addNonMedical(); break;
                    case 4: printList(hospital.getPersonnels()); break;
                    case 5: System.out.println(orNotFound(hospital.findPersonnel(text("Staff ID")))); break;
                    case 6: System.out.println(hospital.removePersonnel(text("Staff ID")) ? "Staff removed." : "Nothing removed."); break;
                }
            });
        }
    }

    private static void addDoctor() {
        String id = text("Staff ID");
        String name = text("Full name");
        int age = integer("Age");
        String gender = text("Gender");
        String phone = text("Phone");
        String address = text("Address");
        double salary = decimal("Salary");
        String specialty = text("Specialty");
        double fee = decimal("Consultation fee");
        String schedule = text("Schedule (e.g. Mon-Fri 8am-4pm)");
        System.out.println(hospital.addDoctor(new Doctor(id, name, age, gender, phone, address, salary,
                specialty, fee, schedule)) ? "Doctor added." : "Doctor was not added.");
    }

    private static void addSubMedical() {
        String id = text("Staff ID");
        String name = text("Full name");
        int age = integer("Age");
        String gender = text("Gender");
        String phone = text("Phone");
        double salary = decimal("Salary");
        String address = text("Address");
        String dept = text("Department");
        String role = text("Role (e.g. Oncology nurse)");
        String shift = text("Shift");
        System.out.println(hospital.addSubMedicalStaff(new SubMedicalStaff(id, name, age, gender, phone,
                salary, address, dept, role, shift)) ? "Staff added." : "Staff was not added.");
    }

    private static void addNonMedical() {
        String id = text("Staff ID");
        String name = text("Full name");
        int age = integer("Age");
        String gender = text("Gender");
        String phone = text("Phone");
        double salary = decimal("Salary");
        String address = text("Address");
        String job = text("Job title (e.g. Receptionist)");
        String dept = text("Department");
        String shift = text("Shift");
        System.out.println(hospital.addNonMedicalStaff(new NonMedicalStaff(id, name, age, gender, phone,
                salary, address, job, dept, shift)) ? "Staff added." : "Staff was not added.");
    }

    // Patient
    private static void patientMenu() {
        while (true) {
            int c = choose("--- Patients ---", "Register patient", "Find by ID", "Search by name", "List all patients",
                    "Update ward", "Update medical record", "Update contact details");
            if (c == 0) return;
            attempt(() -> {
                switch (c) {
                    case 1: 
                        registerPatient(); 
                        break;
                    case 2: 
                        printPatient(hospital.findPatient(text("Patient ID"))); 
                        break;
                    case 3: 
                        for (Patient p : hospital.searchPatientsByName(text("Name (or part of it)"))) printPatient(p); 
                        break;
                    case 4: 
                        for (Patient p : hospital.getPatients()) printPatient(p); 
                        break;
                    case 5: 
                        System.out.println(hospital.updatePatientWard(text("Patient ID"), text("New ward")) ? "Ward updated." : "Not updated."); 
                        break;
                    case 6: 
                        System.out.println(hospital.updatePatientMedicalRecord(text("Patient ID"), text("New medical record")) ? "Record updated." : "Not updated."); 
                        break;
                    case 7: 
                        System.out.println(hospital.updatePatientContact(text("Patient ID"), text("New phone"), text("New address")) ? "Contact updated." : "Not updated."); 
                        break;
                }
            });
        }
    }

    private static void registerPatient() {
        String id = text("Patient ID");
        String name = text("Full name");
        int age = integer("Age");
        String gender = text("Gender");
        String phone = text("Phone");
        String address = text("Address");
        System.out.println(hospital.registerPatient(new Patient(id, name, age, gender, phone, address))
                ? "Patient registered." : "Patient was not registered.");
    }

    private static void printPatient(Patient p) {
        if (p == null) {
            System.out.println("Not found.");
            return;
        }
        System.out.println("  " + p.getPatientId() + " | " + p.getFullName() + " | ward: " + p.getWard()
                + " | record: " + p.getMedicalRecord());
    }

    //ADMISSIONS

    private static void admissionMenu() {
        while (true) {
            int c = choose("--- Admissions ---", "Admit patient", "Change room", "Discharge patient",
                    "Find admission", "List active admissions");
            if (c == 0) return;
            attempt(() -> {
                switch (c) {
                    case 1:
                        String id = hospital.admitPatient(text("Patient ID"), text("Room number"), text("Ward"),
                                date("Admission date (yyyy-mm-dd, blank = today)"));
                        System.out.println("Admitted. Admission ID: " + id);
                        break;
                    case 2: 
                        System.out.println(hospital.changePatientRoom(text("Admission ID"), text("New room")) ? "Room changed." : "Not changed."); 
                        break;
                    case 3: 
                        System.out.println(hospital.dischargePatient(text("Admission ID"), date("Discharge date (yyyy-mm-dd, blank = today)")) ? "Discharged." : "Not discharged."); 
                        break;
                    case 4: 
                        System.out.println(orNotFound(hospital.findAdmission(text("Admission ID")))); 
                        break;
                    case 5: 
                        printList(hospital.getActiveAdmissions()); 
                        break;
                }
            });
        }
    }

    //APPOINTMENTS

     private static void appointmentMenu() {
        while (true) {
            int c = choose("--- Appointments ---", "Schedule appointment", "Reschedule", "Cancel",
                    "Appointments for a doctor", "Appointments for a patient");
            if (c == 0) return;
            attempt(() -> {
                switch (c) {
                    case 1:
                        Appointment a = hospital.scheduleAppointment(text("Patient ID"), text("Doctor ID"),
                                date("Date (yyyy-mm-dd, blank = today)"), time("Time (HH:mm, e.g. 09:30)"), text("Reason"));
                        System.out.println("Booked " + a.getAppointmentId() + " at " + a.getAppointmentTime());
                        break;
                    case 2: 
                        System.out.println(hospital.rescheduleAppointment(text("Appointment ID"), date("New date (yyyy-mm-dd)"), time("New time (HH:mm)")) ? "Rescheduled." : "Not rescheduled."); 
                        break;
                    case 3: 
                        System.out.println(hospital.cancelAppointment(text("Appointment ID")) ? "Cancelled." : "Not cancelled."); 
                        break;
                    case 4: 
                        printList(hospital.getAppointmentsByDoctor(text("Doctor ID"))); 
                        break;
                    case 5: 
                        printList(hospital.getAppointmentsByPatient(text("Patient ID"))); 
                        break;
                }
            });
        }
    }

    //BILLINGS

    private static void billingMenu() {
        while (true) {
            int c = choose("--- Billing ---", "Create bill for a patient", "Add charge", "Validate bill",
                    "Find bill by ID", "Bills for a patient", "Bills on a date");
            if (c == 0) return;
            attempt(() -> {
                switch (c) {
                    case 1:
                        Patient p = hospital.findPatient(text("Patient ID"));
                        if (p == null) {
                            System.out.println("Patient not found.");
                        } else {
                            Bill b = hospital.createBill(p);
                            System.out.println("Bill created: " + b.getBillId());
                        }
                        break;
                    case 2:
                        Bill b2 = hospital.addChargeToBill(text("Bill ID"), text("Description"), decimal("Amount"));
                        System.out.println("Charge added. Total now: " + b2.getTotal());
                        break;
                    case 3: 
                        System.out.println(hospital.validateBill(text("Bill ID")) ? "Bill validated." : "Not validated."); 
                        break;
                    case 4:
                        Bill b3 = hospital.getBillById(text("Bill ID"));
                        System.out.println(b3 == null ? "Not found." : b3.getBillId() + " | total: " + b3.getTotal());
                        break;
                    case 5: 
                        printList(hospital.getBillsByPatient(text("Patient ID"))); 
                        break;
                    case 6: 
                        printList(hospital.getBillsByDate(date("Date (yyyy-mm-dd, blank = today)"))); 
                        break;
                }
            });
        }
    }

    //INVENTORY

    private static void inventoryMenu() {
        while (true) {
            int c = choose("--- Inventory ---", "Add drug", "Add equipment", "Add stock", "Remove stock",
                    "Stock history of an item", "List all items", "Items needing restock",
                    "Drugs expiring soon", "Equipment due for service", "Equipment actions...", "Delete an item");
            if (c == 0) return;
            attempt(() -> {
                switch (c) {
                    case 1: 
                        addDrug(); 
                        break;
                    case 2: 
                        addEquipment();     
                        break;
                    case 3: 
                        System.out.println("Quantity now: " + hospital.addStock(text("Item ID"), integer("Amount"), text("Reason"))); 
                        break;
                    case 4: 
                        System.out.println("Quantity now: " + hospital.removeStock(text("Item ID"), integer("Amount"), text("Reason"))); 
                        break;
                    case 5: 
                        printList(hospital.getStockHistory(text("Item ID"))); 
                        break;
                    case 6: 
                        printList(hospital.getInventoryItems()); 
                        break;
                    case 7: 
                        printList(hospital.getItemsNeedingRestock()); 
                        break;
                    case 8: 
                        printList(hospital.getDrugsExpiringWithin(integer("Within how many days"))); 
                        break;
                    case 9: 
                        printList(hospital.getEquipmentDueForService()); 
                        break;
                    case 10: 
                        equipmentMenu(); break;
                    case 11: 
                        System.out.println(hospital.removeInventoryItem(text("Item ID")) ? "Item removed." : "Nothing removed."); 
                        break;
                }
            });
        }
    }

     private static void addDrug() {
        String name = text("Drug name");
        String id = text("Item ID");
        int qty = integer("Quantity");
        double price = decimal("Unit price");
        int reorder = integer("Reorder level");
        LocalDate expiry = LocalDate.parse(text("Expiry date (yyyy-mm-dd)"));
        String supplier = text("Supplier");
        String batch = text("Batch number");
        String strength = text("Strength (e.g. 500mg)");
        boolean flag = yesNo("Prescription-only / controlled?");
        DosageForm form = pickEnum("Dosage form", DosageForm.class);
        StorageCondition storage = pickEnum("Storage condition", StorageCondition.class);
        System.out.println(hospital.addInventoryItem(new Drug(name, id, qty, price, reorder, expiry, supplier,
                batch, strength, flag, form, storage)) ? "Drug added." : "Drug was not added.");
    }

    private static void addEquipment() {
        String name = text("Equipment name");
        String id = text("Item ID");
        int qty = integer("Quantity");
        double price = decimal("Unit price");
        int reorder = integer("Reorder level");
        EquipmentType type = pickEnum("Equipment type", EquipmentType.class);
        String maker = text("Manufacturer");
        EquipmentCondition cond = pickEnum("Condition", EquipmentCondition.class);
        LocalDate lastService = LocalDate.parse(text("Last service date (yyyy-mm-dd)"));
        int interval = integer("Service interval (days)");
        System.out.println(hospital.addInventoryItem(new Equipment(name, id, qty, price, reorder, type, maker,
                cond, lastService, interval)) ? "Equipment added." : "Equipment was not added.");
    }

    private static void equipmentMenu() {
        while (true) {
            int c = choose("--- Equipment actions ---", "Assign to use", "Return to store", "Send for repair",
                    "Complete repair", "Record service", "Retire equipment", "Check condition");
            if (c == 0) return;
            attempt(() -> {
                String id = text("Equipment ID");
                switch (c) {
                    case 1: hospital.assignEquipmentToUse(id); System.out.println("Assigned to use."); break;
                    case 2: hospital.returnEquipmentToStore(id); System.out.println("Returned to store."); break;
                    case 3: hospital.sendEquipmentForRepair(id); System.out.println("Sent for repair."); break;
                    case 4: hospital.completeEquipmentRepair(id, LocalDate.parse(date("Service date (yyyy-mm-dd)"))); System.out.println("Repair completed."); break;
                    case 5: hospital.recordEquipmentService(id, LocalDate.parse(date("Service date (yyyy-mm-dd)"))); System.out.println("Service recorded."); break;
                    case 6: hospital.retireEquipment(id); System.out.println("Equipment retired."); break;
                    case 7:
                        Equipment e = hospital.findEquipment(id);
                        System.out.println(e == null ? "Not found." : "Condition: " + e.getCondition());
                        break;
                }
            });
        }
    }





















     //The following helpers were used to validate input by the user. It prevents duplicate code for every input

    
    private static int choose(String title, String... options) {
        while (true) {
            System.out.println("\n" + title);
            for (int i = 0; i < options.length; i++) {
                System.out.println("  " + (i + 1) + ". " + options[i]);
            }
            System.out.println("  0. Back / Exit");
            int n = integer("Choose");
            if (n >= 0 && n <= options.length) {
                return n;
            }
            System.out.println("Please pick a number from the list.");
        }
    }

    
    private static void attempt(Runnable action) {
        try {

            action.run();
        } catch (RuntimeException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private static String text(String prompt) {
        while (true) {
            System.out.print(prompt + ": ");
            String s = INPUT.nextLine().trim();
            if (!s.isEmpty()) {
                return s;
            }
            System.out.println("This cannot be empty.");
        }
    }

    private static int integer(String prompt) {
        while (true) {
            System.out.print(prompt + ": ");
            try {
                return Integer.parseInt(INPUT.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }

    private static double decimal(String prompt) {
        while (true) {
            System.out.print(prompt + ": ");
            try {
                return Double.parseDouble(INPUT.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number, e.g. 150.50");
            }
        }
    }

    
    private static String date(String prompt) {
        while (true) {
            System.out.print(prompt + ": ");
            String s = INPUT.nextLine().trim();
            if (s.isEmpty()) {
                return LocalDate.now().toString();
            }
            try {
                return LocalDate.parse(s).toString();
            } catch (Exception e) {
                System.out.println("Use the format yyyy-mm-dd, e.g. 2026-12-25");
            }
        }
    }

    
    private static String time(String prompt) {
        while (true) {
            System.out.print(prompt + ": ");
            try {
                return LocalTime.parse(INPUT.nextLine().trim()).toString();
            } catch (Exception e) {
                System.out.println("Use the format HH:mm, e.g. 09:30");
            }
        }
    }

    private static boolean yesNo(String prompt) {
        while (true) {
            System.out.print(prompt + " (y/n): ");
            String s = INPUT.nextLine().trim().toLowerCase();
            if (s.equals("y") || s.equals("yes")) return true;
            if (s.equals("n") || s.equals("no")) return false;
        }
    }

    private static <E extends Enum<E>> E pickEnum(String prompt, Class<E> type) {
        E[] values = type.getEnumConstants();
        System.out.println(prompt + ":");
        for (int i = 0; i < values.length; i++) {
            System.out.println("  " + (i + 1) + ". " + values[i]);
        }
        while (true) {
            int n = integer("Choose");
            if (n >= 1 && n <= values.length) {
                return values[n - 1];
            }
            System.out.println("Please pick a number from the list.");
        }
    }

    private static void printList(List<?> items) {
        if (items == null || items.isEmpty()) {
            System.out.println("  (none)");
            return;
        }
        for (Object o : items) {
            System.out.println("  " + o);
        }
    }

    private static Object orNotFound(Object o) {
        return o == null ? "Not found." : o;
    }
    
}
