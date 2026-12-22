-- =====================================================================================
-- Clean ALL marketplace data: used cars for sale, carpool / car lift, number plates for sale
-- =====================================================================================
--
-- WHAT IT DELETES (hard delete, every row, cannot be undone):
--   Used car for sale : vehicle_sale_invoice, vehicle_sale, vehicle_listing
--                       + resets vehicle_details.is_for_sale to false on every vehicle
--   Carpool / lift    : carpool_rating, carpool_connection, carpool_listing_image,
--                       carpool_listing_language, carpool_listing
--   Number plates     : number_plate_interest, number_plate_listing
--   Photos            : media_file rows of carpool and number-plate listings
--
-- WHAT IT KEEPS:
--   - Vehicles and their current owners. Sales already completed stay transferred to the buyer;
--     only the listing / sale / invoice records go.
--   - Carpool photos that are also used anywhere else (a vehicle, borrowing, catalogue, ...).
--   - Master data: countries, states, areas, streets, plate sources / types / codes.
--   - The image FILES in storage. SQL can't reach them; only the media_file rows are removed.
--
-- HOW TO RUN:
--   1. BACK UP FIRST, e.g.
--        mysqldump -u <user> -p <db> vehicle_listing vehicle_sale vehicle_sale_invoice \
--          carpool_listing carpool_listing_image carpool_listing_language carpool_connection \
--          carpool_rating number_plate_listing number_plate_interest media_file vehicle_details \
--          > marketplace_backup_$(date +%F).sql
--   2. Run STEP 1 alone and check the counts are what you expect.
--   3. Run the whole file. Everything in STEP 2 runs in one transaction; if any statement fails,
--      run ROLLBACK; and nothing is deleted.
--   4. STEP 3 should show 0 for every table.
--
--   Run it against one database at a time (local, then dev, then prod).
-- =====================================================================================


-- -------------------------------------------------------------------------------------
-- STEP 1: preview. What will be deleted.
-- -------------------------------------------------------------------------------------
SELECT 'vehicle_sale_invoice'      AS table_name, COUNT(*) AS rows_now FROM vehicle_sale_invoice
UNION ALL SELECT 'vehicle_sale',             COUNT(*) FROM vehicle_sale
UNION ALL SELECT 'vehicle_listing',          COUNT(*) FROM vehicle_listing
UNION ALL SELECT 'vehicle_details (is_for_sale = true)', COUNT(*) FROM vehicle_details WHERE is_for_sale = 1
UNION ALL SELECT 'carpool_rating',           COUNT(*) FROM carpool_rating
UNION ALL SELECT 'carpool_connection',       COUNT(*) FROM carpool_connection
UNION ALL SELECT 'carpool_listing_image',    COUNT(*) FROM carpool_listing_image
UNION ALL SELECT 'carpool_listing_language', COUNT(*) FROM carpool_listing_language
UNION ALL SELECT 'carpool_listing',          COUNT(*) FROM carpool_listing
UNION ALL SELECT 'number_plate_interest',    COUNT(*) FROM number_plate_interest
UNION ALL SELECT 'number_plate_listing',     COUNT(*) FROM number_plate_listing
UNION ALL SELECT 'media_file (number plate photos)', COUNT(*) FROM media_file WHERE number_plate_listing_images_id IS NOT NULL;


-- -------------------------------------------------------------------------------------
-- STEP 2: delete, children before parents, in one transaction.
-- -------------------------------------------------------------------------------------
START TRANSACTION;

-- Used car for sale --------------------------------------------------------------------
DELETE FROM vehicle_sale_invoice;
DELETE FROM vehicle_sale;
DELETE FROM vehicle_listing;
UPDATE vehicle_details SET is_for_sale = 0 WHERE is_for_sale = 1;

-- Carpool / car lift -------------------------------------------------------------------
-- Remember the carpool photos before their links are deleted. Keep only photos that nothing
-- else points at, so a photo shared with a vehicle (or anything else) is never removed.
DROP TEMPORARY TABLE IF EXISTS tmp_carpool_media;
CREATE TEMPORARY TABLE tmp_carpool_media (id BIGINT PRIMARY KEY);
INSERT INTO tmp_carpool_media (id)
SELECT DISTINCT cli.media_file_id
FROM carpool_listing_image cli
JOIN media_file m ON m.id = cli.media_file_id
WHERE m.vehicle_images_id            IS NULL
  AND m.number_plate_listing_images_id IS NULL
  AND m.catalogue_offering_images_id IS NULL
  AND m.accident_report_id           IS NULL
  AND m.borrowing_images_id          IS NULL
  AND m.return_images_id             IS NULL
  AND NOT EXISTS (SELECT 1 FROM vehicle_details v
                  WHERE v.mulkia_image_id_front = m.id OR v.mulkia_image_id_back = m.id)
  AND NOT EXISTS (SELECT 1 FROM borrowing_transfer bt WHERE bt.transfer_image_id = m.id)
  AND NOT EXISTS (SELECT 1 FROM plate_code pc   WHERE pc.image_id = m.id)
  AND NOT EXISTS (SELECT 1 FROM plate_source ps WHERE ps.image_id = m.id);

DELETE FROM carpool_rating;
DELETE FROM carpool_connection;
DELETE FROM carpool_listing_image;
DELETE FROM carpool_listing_language;
DELETE FROM carpool_listing;
DELETE FROM media_file WHERE id IN (SELECT id FROM tmp_carpool_media);
DROP TEMPORARY TABLE tmp_carpool_media;

-- Number plates for sale ---------------------------------------------------------------
DELETE FROM number_plate_interest;
DELETE FROM media_file WHERE number_plate_listing_images_id IS NOT NULL;
DELETE FROM number_plate_listing;

COMMIT;


-- -------------------------------------------------------------------------------------
-- STEP 3: check. Every count should be 0.
-- -------------------------------------------------------------------------------------
SELECT 'vehicle_sale_invoice'      AS table_name, COUNT(*) AS rows_left FROM vehicle_sale_invoice
UNION ALL SELECT 'vehicle_sale',             COUNT(*) FROM vehicle_sale
UNION ALL SELECT 'vehicle_listing',          COUNT(*) FROM vehicle_listing
UNION ALL SELECT 'vehicle_details (is_for_sale = true)', COUNT(*) FROM vehicle_details WHERE is_for_sale = 1
UNION ALL SELECT 'carpool_rating',           COUNT(*) FROM carpool_rating
UNION ALL SELECT 'carpool_connection',       COUNT(*) FROM carpool_connection
UNION ALL SELECT 'carpool_listing_image',    COUNT(*) FROM carpool_listing_image
UNION ALL SELECT 'carpool_listing_language', COUNT(*) FROM carpool_listing_language
UNION ALL SELECT 'carpool_listing',          COUNT(*) FROM carpool_listing
UNION ALL SELECT 'number_plate_interest',    COUNT(*) FROM number_plate_interest
UNION ALL SELECT 'number_plate_listing',     COUNT(*) FROM number_plate_listing
UNION ALL SELECT 'media_file (number plate photos)', COUNT(*) FROM media_file WHERE number_plate_listing_images_id IS NOT NULL;
