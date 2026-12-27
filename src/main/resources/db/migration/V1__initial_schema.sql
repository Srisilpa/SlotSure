
-- V1: Initial SlotSure database schema

-- 1. Users
CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    created_at DATETIME(6) NOT NULL,
    email VARCHAR(150) NOT NULL,
    email_verified BIT(1) NOT NULL,
    enabled BIT(1) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role ENUM('ADMIN', 'DOCTOR', 'PATIENT') NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY UK6dotkott2kjsp8vw4d0m25fb7 (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;


-- 2. Patients
CREATE TABLE patients (
    id BIGINT NOT NULL AUTO_INCREMENT,
    phone_number VARCHAR(20) DEFAULT NULL,
    user_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY UK9tbsl3fmey0eofbm2xj69v4qs (user_id),
    CONSTRAINT FKuwca24wcd1tg6pjex8lmc0y7
        FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;


-- 3. Doctors
CREATE TABLE doctors (
    id BIGINT NOT NULL AUTO_INCREMENT,
    active BIT(1) NOT NULL,
    consultation_fee DECIMAL(10,2) NOT NULL,
    experience INT NOT NULL,
    qualification VARCHAR(150) NOT NULL,
    specialization VARCHAR(100) NOT NULL,
    user_id BIGINT NOT NULL,
    status ENUM('APPROVED', 'PENDING', 'REJECTED') NOT NULL,
    PRIMARY KEY (id),
    UNIQUE KEY UKt1f6cueqyjwx5ghew9ar1exe3 (user_id),
    CONSTRAINT FKe9pf5qtxxkdyrwibaevo9frtk
        FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;


-- 4. Doctor availabilities
CREATE TABLE doctor_availabilities (
    id BIGINT NOT NULL AUTO_INCREMENT,
    available_date DATE NOT NULL,
    created_at DATETIME(6) NOT NULL,
    end_time TIME NOT NULL,
    slot_duration_minutes INT NOT NULL,
    start_time TIME NOT NULL,
    doctor_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    KEY idx_doctor_availability_doctor_date
        (doctor_id, available_date),
    CONSTRAINT FKol2460vhuyiy2wjjy62cc4uxo
        FOREIGN KEY (doctor_id) REFERENCES doctors (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;


-- 5. Appointments
CREATE TABLE appointments (
    id BIGINT NOT NULL AUTO_INCREMENT,
    appointment_date DATE NOT NULL,
    consultation_fee DECIMAL(10,2) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    end_time TIME NOT NULL,
    start_time TIME NOT NULL,
    status ENUM('BOOKED', 'CANCELLED', 'COMPLETED') NOT NULL,
    doctor_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,

    booked_slot_key TIME
        GENERATED ALWAYS AS (
            CASE
                WHEN status = 'BOOKED' THEN start_time
                ELSE NULL
            END
        ) STORED,

    PRIMARY KEY (id),

    UNIQUE KEY uk_doctor_booked_slot
        (doctor_id, appointment_date, booked_slot_key),

    KEY idx_appointment_doctor_date_time
        (doctor_id, appointment_date, start_time),

    KEY idx_appointment_patient (patient_id),

    CONSTRAINT FK8exap5wmg8kmb1g1rx3by21yt
        FOREIGN KEY (patient_id) REFERENCES patients (id),

    CONSTRAINT FKmujeo4tymoo98cmf7uj3vsv76
        FOREIGN KEY (doctor_id) REFERENCES doctors (id)

) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_0900_ai_ci;
