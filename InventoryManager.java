import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.function.Consumer;


public class InventoryManager {

    private final InventoryDAO dao;

    public InventoryManager() {
        this(new InventoryDAO());
    }

    public InventoryManager(InventoryDAO dao) {
        this.dao = dao;
    }

    //adding & finding

    /* Adds a new Drug or Equipment. If it starts with stock, an "Initial stock" history line is written. */
    public void addItem(InventoryItem item) {
        if (item == null) {
            throw new IllegalArgumentException("Please provide an inventory item and try again.");
        }
        if (item instanceof Equipment) {
            Equipment e = (Equipment) item;
            if (e.getEquipmentType() == null) {
                throw new IllegalArgumentException("Equipment must have an equipment type.");
            }
            if (e.getCondition() == null) {
                throw new IllegalArgumentException("Equipment must have a condition.");
            }
            if (e.getServiceIntervalDays() < 0) {
                throw new IllegalArgumentException("The service interval cannot be negative.");
            }
        }

        try {
            Transaction.inTransaction("Adding inventory item " + item.getItemId(), conn -> {
                dao.insert(conn, item);
                if (item.getQuantity() > 0) {
                    dao.insertMovement(conn, item.getItemId(), item.getQuantity(), item.getQuantity(), "Initial stock");
                }
            });
        } catch (DuplicateRecordException e) {
            throw new IllegalArgumentException(
                    "An inventory item with ID " + item.getItemId() + " already exists.", e);
        }
    }

    public InventoryItem find(String itemId) {
        String id = InputChecks.requireText(itemId, "Please enter an item ID and try again.");
        InventoryItem item = dao.findById(id);
        if (item == null) {
            throw new IllegalArgumentException("No inventory item found with ID " + id + ". Please check the ID and try again.");
        }
        return item;
    }

    public Drug findDrug(String itemId) {
        InventoryItem item = find(itemId);
        if (!(item instanceof Drug)) {
            throw new IllegalArgumentException("Item " + itemId + " is not a drug.");
        }
        return (Drug) item;
    }

    public Equipment findEquipment(String itemId) {
        InventoryItem item = find(itemId);
        if (!(item instanceof Equipment)) {
            throw new IllegalArgumentException("Item " + itemId + " is not equipment.");
        }
        return (Equipment) item;
    }

    public ArrayList<InventoryItem> getAll() {
        return new ArrayList<>(dao.findAll());
    }


    /* Items below their reorder level. */
    public ArrayList<InventoryItem> getItemsNeedingRestock() {
        return new ArrayList<>(dao.findLowStock());
    }

    /*Drugs that are already expired or will expire within the next N days. */
    public ArrayList<Drug> getDrugsExpiringWithin(int days) {
        if (days < 0) {
            throw new IllegalArgumentException("The number of days cannot be negative.");
        }
        return new ArrayList<>(dao.findDrugsExpiringOnOrBefore(LocalDate.now().plusDays(days)));
    }

    /* Equipment whose scheduled service date has passed. */
    public ArrayList<Equipment> getEquipmentDueForService() {
        return new ArrayList<>(dao.findEquipmentServiceDue(LocalDate.now()));
    }

    /* The full stock history of one item, oldest first. */
    public ArrayList<StockMovement> getStockHistory(String itemId) {
        String id = InputChecks.requireText(itemId, "Please enter an item ID and try again.");
        return new ArrayList<>(dao.findMovements(id));
    }

    // stock changes

    /* Receives stock. The reason is optional and is saved in the item's history. */
    public int addStock(String itemId, int amount, String reason) {
        String why = (reason == null || reason.isBlank()) ? "Stock added" : reason.trim();
        return changeStock(itemId, amount, why, true);
    }

    /* Issues stock (e.g. dispensing a drug). The reason is optional and is saved in the item's history. */
    public int removeStock(String itemId, int amount, String reason) {
        String why = (reason == null || reason.isBlank()) ? "Stock issued" : reason.trim();
        return changeStock(itemId, amount, why, false);
    }

    /* Returns the new quantity. */
    private int changeStock(String itemId, int amount, String reason, boolean adding) {
        String id = InputChecks.requireText(itemId, "Please enter an item ID and try again.");

        return Transaction.execute("Changing stock of " + id, conn -> {
            InventoryItem item = lockAndLoad(conn, id);
            if (adding) {
                item.addStock(amount);       // your rule: amount must be positive
            } else {
                item.removeStock(amount);    // your rule: positive, and not more than we have
            }
            int change = adding ? amount : -amount;
            dao.updateQuantity(conn, id, item.getQuantity());
            dao.insertMovement(conn, id, change, item.getQuantity(), reason);
            return item.getQuantity();
        });
    }

    // editing details

    /*
     * Saves changes to an item's details (name, price, reorder level, manufacturer, ...).
     * It never changes the quantity; use addStock/removeStock so the history stays correct.
     */
    public void updateDetails(InventoryItem item) {
        if (item == null) {
            throw new IllegalArgumentException("Please provide an inventory item and try again.");
        }
        if (!dao.update(item)) {
            throw new IllegalArgumentException("No inventory item found with ID " + item.getItemId() + ".");
        }
    }

    /* Deletes an item that has no stock history. Items that were ever stocked cannot be deleted. */
    public void remove(String itemId) {
        String id = InputChecks.requireText(itemId, "Please enter an item ID and try again.");
        try {
            if (!dao.delete(id)) {
                throw new IllegalArgumentException("No inventory item found with ID " + id + ". Please check the ID and try again.");
            }
        } catch (ReferenceViolationException e) {
            throw new IllegalArgumentException("Item " + id + " has a stock history and cannot be deleted. "
                    + "Retire it (equipment) or reduce its stock instead.", e);
        }
    }

  
    public void assignToUse(String itemId) {
        modifyEquipment(itemId, Equipment::assignToUse);
    }

    public void returnToStore(String itemId) {
        modifyEquipment(itemId, Equipment::returnToStore);
    }

    public void sendForRepair(String itemId) {
        modifyEquipment(itemId, Equipment::sendForRepair);
    }

    public void completeRepair(String itemId, LocalDate serviceDate) {
        modifyEquipment(itemId, equipment -> equipment.completeRepair(serviceDate));
    }

    public void recordService(String itemId, LocalDate serviceDate) {
        modifyEquipment(itemId, equipment -> equipment.recordService(serviceDate));
    }

    public void retire(String itemId) {
        modifyEquipment(itemId, Equipment::retire);
    }

    private void modifyEquipment(String itemId, Consumer<Equipment> action) {
        String id = InputChecks.requireText(itemId, "Please enter an item ID and try again.");

        Transaction.inTransaction("Updating equipment " + id, conn -> {
            InventoryItem item = lockAndLoad(conn, id);
            if (!(item instanceof Equipment)) {
                throw new IllegalArgumentException("Item " + id + " is not equipment.");
            }
            Equipment equipment = (Equipment) item;
            action.accept(equipment);        // may throw InvalidEquipmentOperationException -> rolls back
            dao.update(conn, equipment);
        });
    }

    private InventoryItem lockAndLoad(Connection conn, String id) throws SQLException {
        if (!dao.lockById(conn, id)) {
            throw new IllegalArgumentException("No inventory item found with ID " + id + ". Please check the ID and try again.");
        }
        return dao.findById(conn, id);
    }
}
