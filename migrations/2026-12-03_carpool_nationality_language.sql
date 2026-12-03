ALTER TABLE carpool_listing
  ADD COLUMN nationality_country_id BIGINT,
  ADD CONSTRAINT fk_carpool_listing_nationality
      FOREIGN KEY (nationality_country_id) REFERENCES country(id);

CREATE TABLE carpool_listing_language (
  listing_id BIGINT       NOT NULL,
  language   VARCHAR(30)  NOT NULL,
  CONSTRAINT pk_carpool_listing_language PRIMARY KEY (listing_id, language),
  CONSTRAINT fk_carpool_listing_language_listing
      FOREIGN KEY (listing_id) REFERENCES carpool_listing(id)
);
