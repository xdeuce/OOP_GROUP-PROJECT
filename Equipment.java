import java.time.LocalDate;

public  class Equipment extends InventoryItem {
    private final EquipmentType equipmentType;
    private String manufacturerName;
    private EquipmentCondition condition;
    private LocalDate lastServiceDate ;
    private int serviceIntervalDays;

    public Equipment(String name, String itemId, int quantity, double unitPrice, EquipmentType equipmentType,
            String manufacutername, EquipmentCondition condition, LocalDate lastserviceDate,
            int serviceIntervalDays) {
        super(name, itemId, quantity, unitPrice);
        this.equipmentType = equipmentType;
        this.manufacturerName = manufacutername;
        this.condition = condition;
        this.lastServiceDate = lastserviceDate;
        this.serviceIntervalDays = serviceIntervalDays;
    }
    public Equipment(String name, String itemId, int quantity, double unitPrice, int reorderLevel,
            EquipmentType equipmentType, String manufacutername, EquipmentCondition condition,
            LocalDate lastserviceDate, int serviceIntervalDays) {
        super(name, itemId, quantity, unitPrice, reorderLevel);
        this.equipmentType = equipmentType;
        this.manufacturerName = manufacutername;
        this.condition = condition;
        this.lastServiceDate = lastserviceDate;
        this.serviceIntervalDays = serviceIntervalDays;
    }

    public Equipment(String name, String itemId, int quantity, double unitPrice, int reorderLevel,
            EquipmentType equipmentType, String manufacutername, EquipmentCondition condition) {
        super(name, itemId, quantity, unitPrice, reorderLevel);
        this.equipmentType = equipmentType;
        this.manufacturerName = manufacutername;
        this.condition = condition;
    }
    public EquipmentType getEquipmentType() {
        return equipmentType;
    }
    public String getManufacturerName() { //Should allow null and blank manufacturer names.     `
        return manufacturerName;
    }
    public void setManufacturerName(String manufacturerName) {
        this.manufacturerName = manufacturerName;
    }
    public EquipmentCondition getCondition() {
        return condition;
    }
    public LocalDate getLastserviceDate() {
        return lastServiceDate;
    }
    public void setLastserviceDate(LocalDate lastserviceDate) {
        this.lastServiceDate = lastserviceDate;
    }
    public int getServiceIntervalDays() {
        return serviceIntervalDays;
    }
    public void setServiceIntervalDays(int serviceIntervalDays) {
        this.serviceIntervalDays = serviceIntervalDays;
    }
    

     @Override 
    public String getCategory(){
        return("EQUIPMENT");
    }
    
     @Override
    public boolean isUsable(){
        if(LocalDate.now().isAfter(lastServiceDate.plusDays(serviceIntervalDays))){
            return true;
        }
        return false;
    }
    public boolean requiresServicing() {
    return serviceIntervalDays > 0 && lastServiceDate != null;
}

public LocalDate getNextServiceDate() {
    if (!requiresServicing()) {
        return null; 
    }
    return lastServiceDate.plusDays(serviceIntervalDays);
}

public boolean isServiceDue() {
    return isServiceDue(LocalDate.now());
}

// Version that takes the date, so tests can use fixed dates
public boolean isServiceDue(LocalDate today) {
    if (!requiresServicing()) {
        return false;
    }
    return today.isAfter(getNextServiceDate());
}

public void assignToUse() {
    if (condition != EquipmentCondition.AVAILABLE) {
        throw new InvalidEquipmentOperationException(
            "Only available equipment can be assigned to use. Current condition: " + condition);
    }
    if (isServiceDue()) {
        throw new InvalidEquipmentOperationException(
            "This equipment is overdue for servicing and cannot be assigned to use");
    }
    condition = EquipmentCondition.IN_USE;
}

public void returnToStore() {
    if (condition != EquipmentCondition.IN_USE) {
        throw new InvalidEquipmentOperationException(
            "Only equipment in use can be returned to store. Current condition: " + condition);
    }
    condition = EquipmentCondition.AVAILABLE;
}

public void sendForRepair() {
    if (condition != EquipmentCondition.AVAILABLE && condition != EquipmentCondition.IN_USE) {
        throw new InvalidEquipmentOperationException(
            "Only available or in-use equipment can be sent for repair. Current condition: " + condition);
    }
    condition = EquipmentCondition.UNDER_REPAIR;
}

public void completeRepair(LocalDate serviceDate) {
    if (condition != EquipmentCondition.UNDER_REPAIR) {
        throw new InvalidEquipmentOperationException(
            "Only equipment under repair can have a repair completed. Current condition: " + condition);
    }
    validateServiceDate(serviceDate);

    if (requiresServicing()) {
        lastServiceDate = serviceDate;
    }
    condition = EquipmentCondition.AVAILABLE;
}

public void recordService(LocalDate serviceDate) {
    if (!requiresServicing()) {
        throw new InvalidEquipmentOperationException(
            "This equipment does not have a service schedule");
    }
    if (condition == EquipmentCondition.RETIRED || condition == EquipmentCondition.UNDER_REPAIR) {
        throw new InvalidEquipmentOperationException(
            "Service cannot be recorded for equipment that is " + condition);
    }
    validateServiceDate(serviceDate);

    lastServiceDate = serviceDate;
}

public void retire() {
    if (condition == EquipmentCondition.RETIRED) {
        throw new InvalidEquipmentOperationException("This equipment is already retired");
    }
    condition = EquipmentCondition.RETIRED;
}

// Private helper method to validate all date rules
private void validateServiceDate(LocalDate serviceDate) {
    if (serviceDate == null) {
        throw new InvalidEquipmentOperationException("The service date cannot be null");
    }
    if (serviceDate.isAfter(LocalDate.now())) {
        throw new InvalidEquipmentOperationException("The service date cannot be in the future");
    }
    if (lastServiceDate != null && serviceDate.isBefore(lastServiceDate)) {
        throw new InvalidEquipmentOperationException(
            "The service date cannot be before the last recorded service date");
    }
}
    
}
