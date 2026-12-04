
--  Hospital Management System 
--
--  Run once:   mysql -u root -p < schema.sql
--  Safe to re-run: every statement is "IF NOT EXISTS" / "INSERT IGNORE".
--
--  Design notes
--  * Inheritance uses "joined tables": one parent table for shared columns and
--    one child table per subclass, linked by the same ID.
--        personnel       -> doctor | sub_medical_staff | non_medical_staff
--        inventory_item  -> drug   | equipment
--  * Relationships are foreign keys (never embedded objects).
--  * Business rules from the Java classes are repeated here as CHECK / UNIQUE
--    constraints, so bad data is rejected even if some code path forgets them.
--  * ID columns use utf8mb4_bin so the database compares IDs exactly like
--    Java's String.equals() ("D001" and "d001" are different IDs).
--  * Tables are created parents-first because of the foreign keys.


CREATE DATABASE IF NOT EXISTS hospital_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE hospital_db;


CREATE TABLE IF NOT EXISTS id_sequence (
    seq_name    VARCHAR(10)     NOT NULL,
    current_value  BIGINT UNSIGNED NOT NULL DEFAULT 0,
    PRIMARY KEY (seq_name)
) ENGINE=InnoDB;

INSERT IGNORE INTO id_sequence (seq_name, current_value) VALUES
    ('AD', 0),   -- admissions
    ('AP', 0),   -- appointments
    ('BL', 0);   -- bills

--  PERSONNEL  (Personnel -> Doctor / SubMedicalStaff / NonMedicalStaff)

CREATE TABLE IF NOT EXISTS personnel (
    staff_id      VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    staff_type    ENUM('DOCTOR','SUB_MEDICAL','NON_MEDICAL') NOT NULL,
    name          VARCHAR(100)  NOT NULL,
    age           INT           NOT NULL,
    gender        VARCHAR(20)   NULL,
    phone_number  VARCHAR(30)   NULL,
    address       VARCHAR(255)  NULL,
    salary        DECIMAL(12,2) NOT NULL,
    created_at    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (staff_id),
    INDEX idx_personnel_type (staff_type),
    INDEX idx_personnel_name (name),
    CONSTRAINT chk_personnel_age    CHECK (age BETWEEN 0 AND 150),
    CONSTRAINT chk_personnel_salary CHECK (salary >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS doctor (
    staff_id        VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    specialization  VARCHAR(100)  NOT NULL,
    consult_fee     DECIMAL(10,2) NOT NULL DEFAULT 0,
    schedule        VARCHAR(255)  NULL,
    PRIMARY KEY (staff_id),
    CONSTRAINT fk_doctor_personnel FOREIGN KEY (staff_id)
        REFERENCES personnel (staff_id) ON DELETE CASCADE,
    CONSTRAINT chk_doctor_fee CHECK (consult_fee >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS sub_medical_staff (
    staff_id       VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    department     VARCHAR(100) NOT NULL,
    qualification  VARCHAR(100) NULL,
    shift          VARCHAR(50)  NULL,
    PRIMARY KEY (staff_id),
    CONSTRAINT fk_submedical_personnel FOREIGN KEY (staff_id)
        REFERENCES personnel (staff_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS non_medical_staff (
    staff_id    VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    job_title   VARCHAR(100) NOT NULL,
    department  VARCHAR(100) NULL,
    shift       VARCHAR(50)  NULL,
    PRIMARY KEY (staff_id),
    CONSTRAINT fk_nonmedical_personnel FOREIGN KEY (staff_id)
        REFERENCES personnel (staff_id) ON DELETE CASCADE
) ENGINE=InnoDB;


--  PATIENT

CREATE TABLE IF NOT EXISTS patient (
    patient_id      VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    full_name       VARCHAR(100) NOT NULL,
    age             INT          NOT NULL,
    gender          VARCHAR(20)  NULL,
    phone_number    VARCHAR(30)  NULL,
    address         VARCHAR(255) NULL,
    medical_record  TEXT         NULL,
    ward            VARCHAR(100) NOT NULL DEFAULT 'Not Assigned',
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (patient_id),
    INDEX idx_patient_name (full_name),
    CONSTRAINT chk_patient_age CHECK (age BETWEEN 0 AND 150)
) ENGINE=InnoDB;

--  ADMISSION

CREATE TABLE IF NOT EXISTS admission (
    admission_id   VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    patient_id     VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    room_number    VARCHAR(20)  NOT NULL,
    ward           VARCHAR(100) NOT NULL,
    admission_date DATE         NOT NULL,
    discharge_date DATE         NULL,
    status         ENUM('Admitted','Discharged') NOT NULL DEFAULT 'Admitted',
    active_patient_id VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin
        GENERATED ALWAYS AS (IF(status = 'Admitted', patient_id, NULL)) STORED,
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (admission_id),
    UNIQUE KEY uq_one_active_admission (active_patient_id),
    INDEX idx_admission_patient (patient_id),
    INDEX idx_admission_status (status),
    CONSTRAINT fk_admission_patient FOREIGN KEY (patient_id)
        REFERENCES patient (patient_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT chk_admission_dates CHECK (discharge_date IS NULL OR discharge_date >= admission_date),
    CONSTRAINT chk_admission_status CHECK (
        (status = 'Admitted'   AND discharge_date IS NULL) OR
        (status = 'Discharged' AND discharge_date IS NOT NULL))
) ENGINE=InnoDB;


--  APPOINTMENT

CREATE TABLE IF NOT EXISTS appointment (
    appointment_id   VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    patient_id       VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    doctor_id        VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    appointment_date DATE         NOT NULL,
    appointment_time TIME         NOT NULL,
    reason           VARCHAR(255) NOT NULL,
    status           ENUM('Scheduled','Rescheduled','Cancelled') NOT NULL DEFAULT 'Scheduled',
    active_slot VARCHAR(80) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin
        GENERATED ALWAYS AS (
            IF(status = 'Cancelled', NULL,
               CONCAT(doctor_id, '|', appointment_date, '|', appointment_time))) STORED,
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (appointment_id),
    UNIQUE KEY uq_doctor_slot (active_slot),
    INDEX idx_appointment_doctor_date (doctor_id, appointment_date),
    INDEX idx_appointment_patient (patient_id),
    INDEX idx_appointment_date (appointment_date),
    CONSTRAINT fk_appointment_patient FOREIGN KEY (patient_id)
        REFERENCES patient (patient_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_appointment_doctor FOREIGN KEY (doctor_id)
        REFERENCES doctor (staff_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;


--  BILL  +  BILL_CHARGE

CREATE TABLE IF NOT EXISTS bill (
    bill_id     VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    patient_id  VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    bill_date   DATE       NOT NULL,
    validated   TINYINT(1) NOT NULL DEFAULT 0,
    created_at  TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (bill_id),
    INDEX idx_bill_patient (patient_id),
    INDEX idx_bill_date (bill_date),
    CONSTRAINT fk_bill_patient FOREIGN KEY (patient_id)
        REFERENCES patient (patient_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS bill_charge (
    charge_id    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    bill_id      VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    description  VARCHAR(255)  NOT NULL,
    amount       DECIMAL(12,2) NOT NULL,
    created_at   TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (charge_id),
    INDEX idx_charge_bill (bill_id),
    CONSTRAINT fk_charge_bill FOREIGN KEY (bill_id)
        REFERENCES bill (bill_id) ON DELETE CASCADE,
    CONSTRAINT chk_charge_amount CHECK (amount > 0)
) ENGINE=InnoDB;


--  INVENTORY  (InventoryItem -> Drug / Equipment)

CREATE TABLE IF NOT EXISTS inventory_item (
    item_id        VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    category       ENUM('DRUG','EQUIPMENT') NOT NULL,
    name           VARCHAR(150)  NOT NULL,
    quantity       INT           NOT NULL DEFAULT 0,
    unit_price     DECIMAL(12,2) NOT NULL DEFAULT 0,
    reorder_level  INT           NOT NULL DEFAULT 10,
    created_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (item_id),
    INDEX idx_item_name (name),
    INDEX idx_item_category (category),
    CONSTRAINT chk_item_quantity CHECK (quantity >= 0),
    CONSTRAINT chk_item_price    CHECK (unit_price >= 0),
    CONSTRAINT chk_item_reorder  CHECK (reorder_level >= 1)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS drug (
    item_id            VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    expiry_date        DATE         NOT NULL,
    manufacturer_name  VARCHAR(150) NULL,
    batch_number       VARCHAR(60)  NOT NULL,
    strength           VARCHAR(60)  NOT NULL,
    prescription_drug  TINYINT(1)   NOT NULL DEFAULT 0,
    dosage_form        ENUM('TABLET','CAPSULE','SYRUP','INJECTION','CREAM') NOT NULL,
    storage_condition  ENUM('ROOM_TEMPERATURE','REFRIGERATED','FROZEN')     NOT NULL,
    PRIMARY KEY (item_id),
    INDEX idx_drug_expiry (expiry_date),
    CONSTRAINT fk_drug_item FOREIGN KEY (item_id)
        REFERENCES inventory_item (item_id) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS equipment (
    item_id               VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    equipment_type        ENUM('PPE','PATIENT_EQUIPMENT','CLEANING_EQUIPMENT',
                               'DIAGNOSTIC_EQUIPMENT','SURGICAL_EQUIPMENT','OTHER') NOT NULL,
    manufacturer_name     VARCHAR(150) NULL,
    equipment_condition   ENUM('AVAILABLE','IN_USE','UNDER_REPAIR','RETIRED') NOT NULL,
    last_service_date     DATE NULL,            -- NULL = no service schedule
    service_interval_days INT  NOT NULL DEFAULT 0,   -- 0 = never needs servicing
    PRIMARY KEY (item_id),
    INDEX idx_equipment_condition (equipment_condition),
    CONSTRAINT fk_equipment_item FOREIGN KEY (item_id)
        REFERENCES inventory_item (item_id) ON DELETE CASCADE,
    CONSTRAINT chk_equipment_interval CHECK (service_interval_days >= 0)
) ENGINE=InnoDB;


--  STOCK_MOVEMENT: audit trail. One row for every change in quantity.
--  RESTRICT on purpose: an item with history cannot be deleted by accident.
CREATE TABLE IF NOT EXISTS stock_movement (
    movement_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    item_id         VARCHAR(30) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
    change_qty      INT          NOT NULL,         -- +10 received, -3 issued
    quantity_after  INT          NOT NULL,
    reason          VARCHAR(255) NOT NULL,
    created_at      TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (movement_id),
    INDEX idx_movement_item_time (item_id, created_at),
    CONSTRAINT fk_movement_item FOREIGN KEY (item_id)
        REFERENCES inventory_item (item_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB;


