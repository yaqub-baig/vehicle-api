-- Add landmark to both address halves and optional return time for round-trip listings.
ALTER TABLE carpool_listing
    ADD COLUMN origin_landmark      VARCHAR(500) NULL AFTER origin_google_maps_url,
    ADD COLUMN destination_landmark VARCHAR(500) NULL AFTER destination_google_maps_url,
    ADD COLUMN return_date_time     DATETIME     NULL AFTER travel_date_time;
