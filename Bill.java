import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Bill {
    private String billId;
    private Patient patient;
    private String date;
    private ArrayList<String> descriptions;
    private ArrayList<Double> amounts;
    private boolean validated;

    public Bill(String billId, Patient patient, String date) {
        if (billId == null || billId.isBlank()) {
            throw new IllegalArgumentException("Bill ID cannot be empty.");
        }
        if (patient == null) {
            throw new IllegalArgumentException("A bill must belong to a patient.");
        }
        if (date == null || date.isBlank()) {
            throw new IllegalArgumentException("Bill date cannot be empty.");
        }
        this.billId = billId;
        this.patient = patient;
        this.date = date;
        this.descriptions = new ArrayList<>();
        this.amounts = new ArrayList<>();
        this.validated = false;
    }

    public String getBillId(){
        return billId;
    }

    public Patient patient(){
        return patient;
    }
    
    public String getDate(){
        return date;
    }

    public boolean validated(){
        return validated;
    }

    public List<Double> getAmount(){
        return Collections.unmodifiableList(this.amounts);
    }

    public List<String> getDescriptions(){
        return Collections.unmodifiableList(this.descriptions);
    }



    public void addCharge(String description, double amount) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Please enter a description for the charge.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("The amount must be greater than zero.");
        }
        // a validated bill is locked
        if (validated) {
            throw new IllegalArgumentException("This bill has been validated and cannot be changed.");
        }
        // both lists are updated together so their positions always match
        descriptions.add(description.trim());
        amounts.add(amount);
    }

    public double getTotal() {
        double total = 0;
        for (double charge : amounts) {
            total += charge;
        }
        return total;
    }

    // Plain getter: is this bill already validated? (Changes nothing.)
    public boolean isValidated(){
        return validated;
    }

    // Locks the bill. Hospital.validateBill() calls this. It used to be named isValidated(),
    // which looked like a getter but actually changed the bill.
    public boolean validate(){
        if (validated ){
            throw new IllegalArgumentException("Error: this bill has already been validated.");

        }

        if (amounts.isEmpty()){
            throw new IllegalArgumentException("Add at least one charge before validating this bill.");
        }

        if (getTotal() <= 0){
            throw new IllegalArgumentException("The bull total cannot be less then or equal to 0.");
        }

        validated =true;
        return true;


    }

    












}