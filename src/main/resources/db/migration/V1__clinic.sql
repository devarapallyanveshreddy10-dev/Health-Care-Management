CREATE TABLE patients (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    version BIGINT NOT NULL,
    name VARCHAR(90) NOT NULL,
    dob DATE NOT NULL,
    gender VARCHAR(30) NOT NULL,
    phone VARCHAR(24) NOT NULL,
    email VARCHAR(160),
    notes VARCHAR(1000)
);

CREATE TABLE doctors (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    version BIGINT NOT NULL,
    name VARCHAR(90) NOT NULL,
    specialty VARCHAR(80) NOT NULL,
    phone VARCHAR(24) NOT NULL,
    email VARCHAR(160) NOT NULL UNIQUE
);

CREATE TABLE appointments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    version BIGINT NOT NULL,
    doctor_id BIGINT NOT NULL,
    patient_id BIGINT NOT NULL,
    starts_at DATETIME(0) NOT NULL,
    reason VARCHAR(160) NOT NULL,
    status VARCHAR(16) NOT NULL,
    -- NULL allows more than one cancelled visit in a slot in MySQL and H2.
    occupied INT,
    CONSTRAINT fk_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(id),
    CONSTRAINT fk_patient FOREIGN KEY (patient_id) REFERENCES patients(id),
    CONSTRAINT valid_booking CHECK (
        (status = 'CANCELLED' AND occupied IS NULL) OR
        (status IN ('SCHEDULED', 'COMPLETED') AND occupied IS NOT NULL AND occupied = 1)
    ),
    CONSTRAINT doctor_slot UNIQUE (doctor_id, starts_at, occupied),
    CONSTRAINT patient_slot UNIQUE (patient_id, starts_at, occupied)
);
CREATE INDEX appointments_date ON appointments (starts_at);
