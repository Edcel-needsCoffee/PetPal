CREATE DATABASE IF NOT EXISTS pet_vaccination_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_0900_ai_ci;

USE pet_vaccination_db;

CREATE TABLE IF NOT EXISTS staff (
    staff_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    username VARCHAR(60) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('ADMIN', 'STAFF') NOT NULL DEFAULT 'STAFF',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (staff_id),
    UNIQUE KEY uq_staff_username (username)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS clients (
    client_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    contact_number VARCHAR(30) NOT NULL,
    address VARCHAR(255) NOT NULL,
    email VARCHAR(160) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (client_id),
    KEY idx_clients_full_name (full_name),
    KEY idx_clients_contact_number (contact_number)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS pets (
    pet_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    client_id INT UNSIGNED NOT NULL,
    pet_name VARCHAR(100) NOT NULL,
    species VARCHAR(60) NOT NULL,
    breed VARCHAR(100) NOT NULL,
    sex ENUM('MALE', 'FEMALE', 'UNKNOWN') NOT NULL DEFAULT 'UNKNOWN',
    birth_date DATE NULL,
    color VARCHAR(80) NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (pet_id),
    KEY idx_pets_client_id (client_id),
    KEY idx_pets_pet_name (pet_name),
    CONSTRAINT fk_pets_client
        FOREIGN KEY (client_id) REFERENCES clients (client_id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS vaccine_types (
    vaccine_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    vaccine_name VARCHAR(100) NOT NULL,
    description VARCHAR(500) NULL,
    default_required_doses INT NOT NULL,
    default_interval_days INT NOT NULL,
    PRIMARY KEY (vaccine_id),
    UNIQUE KEY uq_vaccine_types_name (vaccine_name),
    CONSTRAINT chk_vaccine_types_doses CHECK (default_required_doses >= 1),
    CONSTRAINT chk_vaccine_types_interval CHECK (default_interval_days >= 0)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS vaccination_schedules (
    schedule_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    pet_id INT UNSIGNED NOT NULL,
    vaccine_id INT UNSIGNED NOT NULL,
    required_doses INT NOT NULL,
    status ENUM('ONGOING', 'COMPLETED', 'CANCELLED') NOT NULL DEFAULT 'ONGOING',
    card_issued BOOLEAN NOT NULL DEFAULT FALSE,
    created_by INT UNSIGNED NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL DEFAULT NULL,
    PRIMARY KEY (schedule_id),
    KEY idx_schedules_pet_status (pet_id, status),
    KEY idx_schedules_vaccine_id (vaccine_id),
    KEY idx_schedules_created_by (created_by),
    KEY idx_schedules_status_created (status, created_at),
    CONSTRAINT chk_schedules_required_doses CHECK (required_doses >= 1),
    CONSTRAINT fk_schedules_pet
        FOREIGN KEY (pet_id) REFERENCES pets (pet_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_schedules_vaccine
        FOREIGN KEY (vaccine_id) REFERENCES vaccine_types (vaccine_id)
        ON UPDATE CASCADE ON DELETE RESTRICT,
    CONSTRAINT fk_schedules_created_by
        FOREIGN KEY (created_by) REFERENCES staff (staff_id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS vaccination_doses (
    dose_id INT UNSIGNED NOT NULL AUTO_INCREMENT,
    schedule_id INT UNSIGNED NOT NULL,
    dose_number INT NOT NULL,
    date_given DATE NOT NULL,
    next_appointment_date DATE NULL,
    remarks VARCHAR(500) NULL,
    administered_by INT UNSIGNED NOT NULL,
    status ENUM('DONE', 'MISSED') NOT NULL DEFAULT 'DONE',
    PRIMARY KEY (dose_id),
    UNIQUE KEY uq_doses_schedule_number (schedule_id, dose_number),
    KEY idx_doses_next_appointment (next_appointment_date),
    KEY idx_doses_given_status_schedule (date_given, status, schedule_id),
    KEY idx_doses_administered_by (administered_by),
    CONSTRAINT chk_doses_number CHECK (dose_number >= 1),
    CONSTRAINT chk_doses_appointment_after_given
        CHECK (next_appointment_date IS NULL OR next_appointment_date > date_given),
    CONSTRAINT fk_doses_schedule
        FOREIGN KEY (schedule_id) REFERENCES vaccination_schedules (schedule_id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_doses_administered_by
        FOREIGN KEY (administered_by) REFERENCES staff (staff_id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS activity_log (
    log_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
    staff_id INT UNSIGNED NOT NULL,
    action VARCHAR(100) NOT NULL,
    details TEXT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (log_id),
    KEY idx_activity_staff_id (staff_id),
    KEY idx_activity_created_at (created_at),
    CONSTRAINT fk_activity_staff
        FOREIGN KEY (staff_id) REFERENCES staff (staff_id)
        ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB;

-- Temporary setup account: username admin, password Admin@123.
-- Format: pbkdf2_sha256$iterations$base64-salt$base64-derived-key.
INSERT INTO staff (full_name, username, password_hash, role)
SELECT 'PetPal Administrator', 'admin',
       'pbkdf2_sha256$600000$WUwWC0qBkwZAWZM/UtZWUQ==$/uuis30i+E/Jg2s5e4brHuW11oUNGsQKw0FApalDRhw=',
       'ADMIN'
WHERE NOT EXISTS (SELECT 1 FROM staff WHERE username = 'admin');

INSERT INTO vaccine_types (vaccine_name, description, default_required_doses, default_interval_days)
SELECT seed.vaccine_name, seed.description, seed.default_required_doses, seed.default_interval_days
FROM (
    SELECT 'Rabies' AS vaccine_name, 'Rabies vaccination' AS description, 1 AS default_required_doses, 365 AS default_interval_days
    UNION ALL SELECT '5-in-1 DHPP', 'Canine distemper, adenovirus, parvovirus, and parainfluenza combination', 3, 21
    UNION ALL SELECT '6-in-1', 'Six-way canine combination vaccine', 3, 21
    UNION ALL SELECT 'Bordetella', 'Bordetella bronchiseptica vaccination', 1, 365
    UNION ALL SELECT 'Anti-Parvo', 'Canine parvovirus vaccination', 2, 21
) AS seed
WHERE NOT EXISTS (
    SELECT 1 FROM vaccine_types existing WHERE existing.vaccine_name = seed.vaccine_name
);

INSERT INTO clients (full_name, contact_number, address, email)
SELECT seed.full_name, seed.contact_number, seed.address, seed.email
FROM (
    SELECT 'Maria Santos' AS full_name, '09171234567' AS contact_number,
           'Makati City' AS address, 'maria.santos@example.com' AS email
    UNION ALL SELECT 'Jose Reyes', '09182345678', 'Quezon City', 'jose.reyes@example.com'
    UNION ALL SELECT 'Ana Cruz', '09193456789', 'Pasig City', 'ana.cruz@example.com'
) AS seed
WHERE NOT EXISTS (
    SELECT 1 FROM clients existing WHERE existing.email = seed.email
);

INSERT INTO pets (client_id, pet_name, species, breed, sex, birth_date, color)
SELECT c.client_id, 'Mochi', 'Dog', 'Shih Tzu', 'FEMALE', '2022-03-14', 'White and brown'
FROM clients c
WHERE c.email = 'maria.santos@example.com'
  AND NOT EXISTS (SELECT 1 FROM pets p WHERE p.client_id = c.client_id AND p.pet_name = 'Mochi');

INSERT INTO pets (client_id, pet_name, species, breed, sex, birth_date, color)
SELECT c.client_id, 'Bruno', 'Dog', 'Labrador Retriever', 'MALE', '2021-08-02', 'Black'
FROM clients c
WHERE c.email = 'jose.reyes@example.com'
  AND NOT EXISTS (SELECT 1 FROM pets p WHERE p.client_id = c.client_id AND p.pet_name = 'Bruno');

INSERT INTO pets (client_id, pet_name, species, breed, sex, birth_date, color)
SELECT c.client_id, 'Luna', 'Cat', 'Domestic Shorthair', 'FEMALE', '2023-01-19', 'Gray'
FROM clients c
WHERE c.email = 'ana.cruz@example.com'
  AND NOT EXISTS (SELECT 1 FROM pets p WHERE p.client_id = c.client_id AND p.pet_name = 'Luna');
