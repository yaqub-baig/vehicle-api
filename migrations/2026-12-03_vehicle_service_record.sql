CREATE TABLE vehicle_service_record (
  id                     BIGINT AUTO_INCREMENT PRIMARY KEY,
  vehicle_id             BIGINT NOT NULL,
  source                 VARCHAR(30)  NOT NULL,
  external_work_order_id INT,
  service_type           VARCHAR(50),
  service_date           DATE,
  mileage_at_service     INT,
  service_description    TEXT,
  cost                   DECIMAL(10, 2),
  next_service_date      DATE,
  next_service_mileage   INT,
  service_center_name    VARCHAR(255),
  is_deleted             BOOLEAN NOT NULL DEFAULT FALSE,
  created_at             TIMESTAMP,
  updated_at             TIMESTAMP,
  INDEX idx_vsr_vehicle_id (vehicle_id)
);
