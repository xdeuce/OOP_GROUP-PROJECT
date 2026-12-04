import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * All SQL for inventory. A Drug or Equipment is stored as ONE row in "inventory_item" (name,
 * quantity, price, reorder level) plus ONE row in "drug" or "equipment" (the extra fields).
 */
public class InventoryDAO implements DAO<InventoryItem> {

    private static final String SELECT =
            "SELECT i.item_id, i.category, i.name, i.quantity, i.unit_price, i.reorder_level, "
            + "d.expiry_date, d.manufacturer_name AS drug_manufacturer, d.batch_number, d.strength, "
            + "d.prescription_drug, d.dosage_form, d.storage_condition, "
            + "e.equipment_type, e.manufacturer_name AS equipment_manufacturer, e.equipment_condition, "
            + "e.last_service_date, e.service_interval_days "
            + "FROM inventory_item i "
            + "LEFT JOIN drug d ON d.item_id = i.item_id "
            + "LEFT JOIN equipment e ON e.item_id = i.item_id ";

    // ---------- public API ----------

    @Override
    public void save(InventoryItem item) {
        Transaction.inTransaction("Saving inventory item " + item.getItemId(), conn -> insert(conn, item));
    }

    @Override
    public InventoryItem findById(String id) {
        return Transaction.read("Finding inventory item " + id, conn -> findById(conn, id));
    }

    @Override
    public List<InventoryItem> findAll() {
        return Transaction.read("Listing inventory", conn -> query(conn, SELECT + "ORDER BY i.item_id"));
    }

    @Override
    public boolean update(InventoryItem item) {
        return Transaction.execute("Updating inventory item " + item.getItemId(), conn -> update(conn, item));
    }

    /** Fails with ReferenceViolationException if the item already has stock history. */
    @Override
    public boolean delete(String id) {
        return Transaction.execute("Deleting inventory item " + id, conn -> {
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM inventory_item WHERE item_id = ?")) {
                ps.setString(1, id);
                return ps.executeUpdate() > 0;
            }
        });
    }

    /** Items whose quantity is below their reorder level (same rule as InventoryItem.needsRestocking). */
    public List<InventoryItem> findLowStock() {
        return Transaction.read("Finding low-stock items",
                conn -> query(conn, SELECT + "WHERE i.quantity < i.reorder_level ORDER BY i.item_id"));
    }

    /** Drugs that expire on or before the cutoff date (so already-expired drugs are included). */
    public List<Drug> findDrugsExpiringOnOrBefore(LocalDate cutoff) {
        return Transaction.read("Finding expiring drugs", conn -> {
            try (PreparedStatement ps = conn.prepareStatement(
                    SELECT + "WHERE d.expiry_date <= ? ORDER BY d.expiry_date, i.item_id")) {
                Jdbc.setDate(ps, 1, cutoff);
                try (ResultSet rs = ps.executeQuery()) {
                    List<Drug> drugs = new ArrayList<>();
                    while (rs.next()) {
                        drugs.add((Drug) mapRow(rs));
                    }
                    return drugs;
                }
            }
        });
    }

    /**
     * Equipment with a service schedule whose next service date is before "today"
     * (same rule as Equipment.isServiceDue). Retired equipment is ignored.
     */
    public List<Equipment> findEquipmentServiceDue(LocalDate today) {
        return Transaction.read("Finding equipment due for service", conn -> {
            String where = "WHERE e.service_interval_days > 0 AND e.last_service_date IS NOT NULL "
                    + "AND e.equipment_condition <> 'RETIRED' "
                    + "AND DATE_ADD(e.last_service_date, INTERVAL e.service_interval_days DAY) < ? "
                    + "ORDER BY i.item_id";
            try (PreparedStatement ps = conn.prepareStatement(SELECT + where)) {
                Jdbc.setDate(ps, 1, today);
                try (ResultSet rs = ps.executeQuery()) {
                    List<Equipment> list = new ArrayList<>();
                    while (rs.next()) {
                        list.add((Equipment) mapRow(rs));
                    }
                    return list;
                }
            }
        });
    }

    /** The full stock history of one item, oldest first. */
    public List<StockMovement> findMovements(String itemId) {
        return Transaction.read("Reading stock history of " + itemId, conn -> {
            String sql = "SELECT movement_id, item_id, change_qty, quantity_after, reason, created_at "
                    + "FROM stock_movement WHERE item_id = ? ORDER BY movement_id";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, itemId);
                try (ResultSet rs = ps.executeQuery()) {
                    List<StockMovement> list = new ArrayList<>();
                    while (rs.next()) {
                        list.add(new StockMovement(rs.getLong("movement_id"), rs.getString("item_id"),
                                rs.getInt("change_qty"), rs.getInt("quantity_after"), rs.getString("reason"),
                                Jdbc.getDateTime(rs, "created_at")));
                    }
                    return list;
                }
            }
        });
    }

    // ---------- Connection-aware versions ----------

    void insert(Connection conn, InventoryItem item) throws SQLException {
        String category = categoryOf(item);

        String sql = "INSERT INTO inventory_item (item_id, category, name, quantity, unit_price, reorder_level) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, item.getItemId());
            ps.setString(2, category);
            ps.setString(3, item.getName());
            ps.setInt(4, item.getQuantity());
            ps.setBigDecimal(5, Jdbc.money(item.getUnitPrice()));
            ps.setInt(6, item.getReorderLevel());
            ps.executeUpdate();
        }

        if (item instanceof Drug) {
            Drug d = (Drug) item;
            String drugSql = "INSERT INTO drug (item_id, expiry_date, manufacturer_name, batch_number, strength, "
                    + "prescription_drug, dosage_form, storage_condition) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(drugSql)) {
                ps.setString(1, d.getItemId());
                Jdbc.setDate(ps, 2, d.getExpiryDate());
                ps.setString(3, d.getManufacturerName());
                ps.setString(4, d.getBatchNumber());
                ps.setString(5, d.getStrength());
                ps.setBoolean(6, d.isPrescriptionDrug());
                ps.setString(7, Jdbc.name(d.getDosageForm()));
                ps.setString(8, Jdbc.name(d.getStorageCondition()));
                ps.executeUpdate();
            }
        } else {
            Equipment e = (Equipment) item;
            String eqSql = "INSERT INTO equipment (item_id, equipment_type, manufacturer_name, equipment_condition, "
                    + "last_service_date, service_interval_days) VALUES (?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(eqSql)) {
                ps.setString(1, e.getItemId());
                ps.setString(2, Jdbc.name(e.getEquipmentType()));
                ps.setString(3, e.getManufacturerName());
                ps.setString(4, Jdbc.name(e.getCondition()));
                Jdbc.setDate(ps, 5, e.getLastserviceDate());
                ps.setInt(6, e.getServiceIntervalDays());
                ps.executeUpdate();
            }
        }
    }

    /** Saves everything EXCEPT quantity (see class comment). */
    boolean update(Connection conn, InventoryItem item) throws SQLException {
        categoryOf(item);

        String sql = "UPDATE inventory_item SET name = ?, unit_price = ?, reorder_level = ? WHERE item_id = ?";
        boolean found;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, item.getName());
            ps.setBigDecimal(2, Jdbc.money(item.getUnitPrice()));
            ps.setInt(3, item.getReorderLevel());
            ps.setString(4, item.getItemId());
            found = ps.executeUpdate() > 0;
        }
        if (!found) {
            return false;
        }

        if (item instanceof Drug) {
            Drug d = (Drug) item;
            String drugSql = "UPDATE drug SET manufacturer_name = ?, strength = ?, prescription_drug = ? WHERE item_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(drugSql)) {
                ps.setString(1, d.getManufacturerName());
                ps.setString(2, d.getStrength());
                ps.setBoolean(3, d.isPrescriptionDrug());
                ps.setString(4, d.getItemId());
                ps.executeUpdate();
            }
        } else {
            Equipment e = (Equipment) item;
            String eqSql = "UPDATE equipment SET manufacturer_name = ?, equipment_condition = ?, "
                    + "last_service_date = ?, service_interval_days = ? WHERE item_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(eqSql)) {
                ps.setString(1, e.getManufacturerName());
                ps.setString(2, Jdbc.name(e.getCondition()));
                Jdbc.setDate(ps, 3, e.getLastserviceDate());
                ps.setInt(4, e.getServiceIntervalDays());
                ps.setString(5, e.getItemId());
                ps.executeUpdate();
            }
        }
        return true;
    }

    InventoryItem findById(Connection conn, String id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SELECT + "WHERE i.item_id = ?")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    /** Locks the item's row until the transaction ends, so two people cannot issue the same stock at once. */
    boolean lockById(Connection conn, String id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT 1 FROM inventory_item WHERE item_id = ? FOR UPDATE")) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    void updateQuantity(Connection conn, String itemId, int newQuantity) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE inventory_item SET quantity = ? WHERE item_id = ?")) {
            ps.setInt(1, newQuantity);
            ps.setString(2, itemId);
            ps.executeUpdate();
        }
    }

    void insertMovement(Connection conn, String itemId, int change, int quantityAfter, String reason)
            throws SQLException {
        String sql = "INSERT INTO stock_movement (item_id, change_qty, quantity_after, reason) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, itemId);
            ps.setInt(2, change);
            ps.setInt(3, quantityAfter);
            ps.setString(4, reason);
            ps.executeUpdate();
        }
    }

    // ---------- mapping ----------

    private static String categoryOf(InventoryItem item) {
        if (item instanceof Drug) {
            return "DRUG";
        } else if (item instanceof Equipment) {
            return "EQUIPMENT";
        }
        throw new IllegalArgumentException("Unsupported inventory type: " + item.getClass().getSimpleName()
                + ". Add it to the schema and to InventoryDAO first.");
    }

    private static List<InventoryItem> query(Connection conn, String sql) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<InventoryItem> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        }
    }

    private static InventoryItem mapRow(ResultSet rs) throws SQLException {
        String category = rs.getString("category");
        String id = rs.getString("item_id");
        String name = rs.getString("name");
        int quantity = rs.getInt("quantity");
        double price = Jdbc.getMoney(rs, "unit_price");
        int reorderLevel = rs.getInt("reorder_level");

        if ("DRUG".equals(category)) {
            return new Drug(name, id, quantity, price, reorderLevel,
                    Jdbc.getDate(rs, "expiry_date"),
                    rs.getString("drug_manufacturer"),
                    rs.getString("batch_number"),
                    rs.getString("strength"),
                    rs.getBoolean("prescription_drug"),
                    DosageForm.valueOf(rs.getString("dosage_form")),
                    StorageCondition.valueOf(rs.getString("storage_condition")));
        }
        if ("EQUIPMENT".equals(category)) {
            return new Equipment(name, id, quantity, price, reorderLevel,
                    EquipmentType.valueOf(rs.getString("equipment_type")),
                    rs.getString("equipment_manufacturer"),
                    EquipmentCondition.valueOf(rs.getString("equipment_condition")),
                    Jdbc.getDate(rs, "last_service_date"),
                    rs.getInt("service_interval_days"));
        }
        throw new SQLException("Unknown category '" + category + "' for item " + id);
    }
}
