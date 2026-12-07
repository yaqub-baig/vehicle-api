-- Preserve the original user-entered service type when it doesn't match a known enum value.
ALTER TABLE vehicle_service_record
    ADD COLUMN custom_service_type VARCHAR(255) NULL AFTER service_type;
