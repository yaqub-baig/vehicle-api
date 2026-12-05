-- Link carpool listings to a registered vehicle and attach photos.
ALTER TABLE carpool_listing
    ADD COLUMN vehicle_details_id INT NULL AFTER car_description;

CREATE TABLE carpool_listing_image (
    listing_id    BIGINT NOT NULL,
    media_file_id BIGINT NOT NULL,
    PRIMARY KEY (listing_id, media_file_id),
    INDEX idx_cli_listing   (listing_id),
    INDEX idx_cli_media_file (media_file_id)
);
