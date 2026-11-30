public class Main {

    static void expectError(String label, Runnable action) {
    try {
        action.run();
        System.out.println(label + " -> NO ERROR (unexpected)");
    } catch (IllegalArgumentException e) {
        System.out.println(label + " -> " + e.getMessage());
    }
}
    public static void main(String[] args) {
        
        Patient patient = new Patient("PA-0001", "Jane Doe", 45, "Female", "0123456789", "22 Broadway Street");

        SubMedicalStaff s1 = new SubMedicalStaff("Oncology" , "Oncologist nurse", "Morning");



        NonMedicalStaff nS2 = new NonMedicalStaff("ST-0001", "John doe", 23, "Male", "0951865674", 24567.00, "Mango street", "Receptionist", "admin", "Evening"); 

       
        Hospital hospital = new Hospital("Korle Bu", "Accra");

        Doctor doctor = new Doctor(
                "D001",                  
                "Dr. Kwame Mensah",      
                45,                      
                "Male",                  
                "0244123456",            
                "Accra",                 
                8500.00,                 
                "Cardiology",            
                300.00,                  
                "Mon-Fri 8am-4pm"        
            );

        System.out.println(hospital.addDoctor(doctor));    // true

        Doctor duplicate = new Doctor("D001", "Dr. Ama Boateng", 38, "Female", "0551234567",
                "Kumasi", 9000.00, "Pediatrics", 250.00, "Tue-Sat 9am-5pm");
        
        // Bill tests
        Bill bill = new Bill("BL-1", patient, "2026-11-30");
        System.out.println(bill.getTotal());                  

        bill.addCharge("Consultation", 150.0);
        bill.addCharge("Malaria drugs", 50.5);
        System.out.println(bill.getTotal());                

        expectError("zero amount", () -> bill.addCharge("Lab test", 0));
        expectError("negative amount", () -> bill.addCharge("Lab test", -20));
        expectError("blank description", () -> bill.addCharge("  ", 30.0));

        Bill emptyBill = new Bill("BL-2", patient, "2026-11-30");
        //expectError("validate empty bill", () -> emptyBill.validate());

        //System.out.println(bill.validate());              
        System.out.println(bill.isValidated());               
        //expectError("validate twice", () -> bill.validate());
        expectError("charge after validation", () -> bill.addCharge("Ward fee", 80.0));
        expectError("bill with no patient", () -> new Bill("BL-3", null, "2026-11-30"));
        expectError("bill with blank ID", () -> new Bill(" ", patient, "2026-11-30"));
              
        Bill b = hospital.createBill(patient);
        expectError("validate empty bill", () -> hospital.validateBill(b.getBillId()));
        b.addCharge("Consultation", 150.0);
        System.out.println(hospital.validateBill(b.getBillId()));   
        expectError("validate twice", () -> hospital.validateBill(b.getBillId()));
        expectError("unknown bill", () -> hospital.validateBill("BL-99"));

        try {
            System.out.println(hospital.addDoctor(doctor));
            System.out.println(hospital.addDoctor(doctor));
            System.out.println(hospital.registerPatient(patient));
            

        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }

        try {
            System.out.println(hospital.registerPatient(patient));
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }

        try {
            System.out.println(hospital.findPatient("PA-0001"));
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }

        try {
            System.out.println(hospital.findPatient("PA-001"));
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }


            
        }         
}
