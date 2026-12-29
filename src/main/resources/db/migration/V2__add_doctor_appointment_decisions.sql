-- Allow doctors to accept or reject appointments.
ALTER TABLE appointments
DROP INDEX uk_doctor_booked_slot;

ALTER TABLE appointments
MODIFY COLUMN status ENUM(
    'BOOKED',
    'ACCEPTED',
    'REJECTED',
    'CANCELLED',
    'COMPLETED'
) NOT NULL;

-- Reserve slots for booked and accepted appointments.
ALTER TABLE appointments
DROP COLUMN booked_slot_key;

ALTER TABLE appointments
ADD COLUMN booked_slot_key TIME
GENERATED ALWAYS AS (
    CASE
        WHEN status IN ('BOOKED', 'ACCEPTED') THEN start_time
        ELSE NULL
    END
) STORED;

-- Prevent duplicate active appointments.
ALTER TABLE appointments
ADD CONSTRAINT uk_doctor_booked_slot
UNIQUE (doctor_id, appointment_date, booked_slot_key);