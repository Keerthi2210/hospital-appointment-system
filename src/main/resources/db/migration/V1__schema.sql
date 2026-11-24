CREATE TABLE users (
  user_id         BIGINT AUTO_INCREMENT PRIMARY KEY,
  email           VARCHAR(100) NOT NULL,
  password_hash   VARCHAR(255) NOT NULL,
  role            VARCHAR(10)  NOT NULL,
  account_status  VARCHAR(10)  NOT NULL DEFAULT 'ACTIVE',
  created_at      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_users_email UNIQUE (email),
  CONSTRAINT ck_users_role   CHECK (role IN ('PATIENT','DOCTOR','ADMIN')),
  CONSTRAINT ck_users_status CHECK (account_status IN ('ACTIVE','INACTIVE'))
);

CREATE TABLE patients (
  patient_id     BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id        BIGINT       NOT NULL,
  full_name      VARCHAR(100) NOT NULL,
  phone          VARCHAR(15),
  date_of_birth  DATE,
  gender         VARCHAR(10),
  CONSTRAINT uq_patients_user UNIQUE (user_id),
  CONSTRAINT fk_patients_user FOREIGN KEY (user_id) REFERENCES users(user_id),
  CONSTRAINT ck_patients_gender CHECK (gender IN ('MALE','FEMALE','OTHER'))
);

CREATE TABLE specializations (
  specialization_id    BIGINT AUTO_INCREMENT PRIMARY KEY,
  specialization_name  VARCHAR(60) NOT NULL,
  CONSTRAINT uq_spec_name UNIQUE (specialization_name)
);

CREATE TABLE doctors (
  doctor_id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id            BIGINT        NOT NULL,
  full_name          VARCHAR(100)  NOT NULL,
  specialization_id  BIGINT        NOT NULL,
  qualification      VARCHAR(150),
  experience_years   INT           NOT NULL DEFAULT 0,
  consultation_fee   DECIMAL(10,2) NOT NULL,
  CONSTRAINT uq_doctors_user UNIQUE (user_id),
  CONSTRAINT fk_doctors_user FOREIGN KEY (user_id) REFERENCES users(user_id),
  CONSTRAINT fk_doctors_spec FOREIGN KEY (specialization_id) REFERENCES specializations(specialization_id),
  CONSTRAINT ck_doctors_exp CHECK (experience_years >= 0),
  CONSTRAINT ck_doctors_fee CHECK (consultation_fee >= 0),
  INDEX idx_doctors_name (full_name)
);

CREATE TABLE doctor_availability (
  availability_id        BIGINT AUTO_INCREMENT PRIMARY KEY,
  doctor_id              BIGINT     NOT NULL,
  day_of_week            VARCHAR(9) NOT NULL,   -- matches java.time.DayOfWeek names
  start_time             TIME       NOT NULL,
  end_time               TIME       NOT NULL,
  slot_duration_minutes  INT        NOT NULL,
  CONSTRAINT uq_avail_doctor_day UNIQUE (doctor_id, day_of_week),
  CONSTRAINT fk_avail_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id),
  CONSTRAINT ck_avail_day CHECK (day_of_week IN ('MONDAY','TUESDAY','WEDNESDAY','THURSDAY','FRIDAY','SATURDAY','SUNDAY')),
  CONSTRAINT ck_avail_times CHECK (end_time > start_time),
  CONSTRAINT ck_avail_duration CHECK (slot_duration_minutes IN (10,15,20,30,45,60))
);

CREATE TABLE blocked_dates (
  block_id      BIGINT AUTO_INCREMENT PRIMARY KEY,
  doctor_id     BIGINT NOT NULL,
  blocked_date  DATE   NOT NULL,
  reason        VARCHAR(200),
  CONSTRAINT uq_block_doctor_date UNIQUE (doctor_id, blocked_date),
  CONSTRAINT fk_block_doctor FOREIGN KEY (doctor_id) REFERENCES doctors(doctor_id)
);

CREATE TABLE appointments (
  appointment_id    BIGINT AUTO_INCREMENT PRIMARY KEY,
  appointment_code  VARCHAR(20)  NOT NULL,
  patient_id        BIGINT       NOT NULL,
  doctor_id         BIGINT       NOT NULL,
  appointment_date  DATE         NOT NULL,
  start_time        TIME         NOT NULL,
  end_time          TIME         NOT NULL,
  status            VARCHAR(10)  NOT NULL DEFAULT 'CONFIRMED',
  reason            VARCHAR(255),
  reschedule_count  INT          NOT NULL DEFAULT 0,
  created_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  -- 1 while CONFIRMED, NULL otherwise: cancelled rows never block the slot
  slot_lock TINYINT GENERATED ALWAYS AS (CASE WHEN status = 'CONFIRMED' THEN 1 ELSE NULL END) STORED,
  CONSTRAINT uq_appt_code UNIQUE (appointment_code),
  CONSTRAINT uq_doctor_slot UNIQUE (doctor_id, appointment_date, start_time, slot_lock),
  CONSTRAINT fk_appt_patient FOREIGN KEY (patient_id) REFERENCES patients(patient_id),
  CONSTRAINT fk_appt_doctor  FOREIGN KEY (doctor_id)  REFERENCES doctors(doctor_id),
  CONSTRAINT ck_appt_status CHECK (status IN ('CONFIRMED','CANCELLED','COMPLETED','NO_SHOW')),
  CONSTRAINT ck_appt_times  CHECK (end_time > start_time),
  INDEX idx_appt_patient_date (patient_id, appointment_date),
  INDEX idx_appt_date_status  (appointment_date, status)
);

CREATE TABLE notifications (
  notification_id    BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id            BIGINT       NOT NULL,
  appointment_id     BIGINT,
  message            VARCHAR(500) NOT NULL,
  notification_type  VARCHAR(25)  NOT NULL,
  sent_status        VARCHAR(10)  NOT NULL DEFAULT 'PENDING',
  is_read            BOOLEAN      NOT NULL DEFAULT FALSE,
  created_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  sent_at            DATETIME,
  CONSTRAINT fk_notif_user FOREIGN KEY (user_id) REFERENCES users(user_id),
  CONSTRAINT fk_notif_appt FOREIGN KEY (appointment_id) REFERENCES appointments(appointment_id),
  CONSTRAINT ck_notif_type CHECK (notification_type IN ('BOOKING_CONFIRMED','APPOINTMENT_CANCELLED','APPOINTMENT_RESCHEDULED','REMINDER')),
  CONSTRAINT ck_notif_sent CHECK (sent_status IN ('PENDING','SENT','FAILED')),
  INDEX idx_notif_user_created (user_id, created_at)
);