ALTER TABLE carpool_listing
  ADD COLUMN frequency                VARCHAR(20) NOT NULL DEFAULT 'ONE_TIME',
  ADD COLUMN trip_direction           VARCHAR(20) NOT NULL DEFAULT 'ONE_WAY',
  ADD COLUMN driver_gender            VARCHAR(10),
  ADD COLUMN driver_gender_preference VARCHAR(20);

ALTER TABLE carpool_connection
  ADD COLUMN seats_requested INTEGER NOT NULL DEFAULT 1;
