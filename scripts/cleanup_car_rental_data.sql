-- =====================================================================================
-- Clean ALL car rental data
-- =====================================================================================
--
-- WHAT IT DELETES (hard delete, every row, cannot be undone):
--   rental_cycle        every rental trip (awaiting start, active, completed, cancelled)
--   rental_request      every renter request
--   car_rental_listing  every rental listing
--
-- WHAT IT ALSO FIXES:
--   While a car is rented out, the owner's carpool listings for that car are PAUSED with the
--   reason "This vehicle is currently rented out...". With the rentals gone they would stay
--   paused forever, so they are set back to ACTIVE. If a trip's time passed meanwhile, the
--   carpool expiry job (every 30 min) moves a repeating trip to its next date or expires a
--   one-time trip. Listings paused because the car is LENT OUT (borrowing) are not touched.
--
-- WHAT IT KEEPS:
--   - Vehicles, their owners and their photos. Rental listings have no photos of their own;
--     they show the vehicle's photos.
--   - Borrowings, carpool, sale and number-plate data (see cleanup_marketplace_data.sql).
--
-- HOW TO RUN:
--   1. BACK UP FIRST:
--        mysqldump -u <user> -p <db> car_rental_listing rental_request rental_cycle carpool_listing \
--          > car_rental_backup_$(date +%F).sql
--   2. Run STEP 1 alone and check the counts are what you expect.
--   3. Run the whole file. STEP 2 runs in one transaction; if any statement fails, run
--      ROLLBACK; and nothing is deleted.
--   4. STEP 3 should show 0 for every row.
--
--   Run it against one database at a time (local, then dev, then prod).
-- =====================================================================================


-- -------------------------------------------------------------------------------------
-- STEP 1: preview. What will be deleted / resumed.
-- -------------------------------------------------------------------------------------
SELECT 'rental_cycle'       AS table_name, COUNT(*) AS rows_now FROM rental_cycle
UNION ALL SELECT 'rental_request',      COUNT(*) FROM rental_request
UNION ALL SELECT 'car_rental_listing',  COUNT(*) FROM car_rental_listing
UNION ALL SELECT 'carpool_listing paused by a rental (will be resumed)', COUNT(*)
          FROM carpool_listing
          WHERE status = 'PAUSED'
            AND paused_reason = 'This vehicle is currently rented out. It is unavailable until it is returned.';


-- -------------------------------------------------------------------------------------
-- STEP 2: delete, children before parents, in one transaction.
-- -------------------------------------------------------------------------------------
START TRANSACTION;

-- Carpool listings the rental paused come back (borrowing pauses stay as they are).
UPDATE carpool_listing
SET status = 'ACTIVE', paused_reason = NULL
WHERE status = 'PAUSED'
  AND paused_reason = 'This vehicle is currently rented out. It is unavailable until it is returned.';

DELETE FROM rental_cycle;
DELETE FROM rental_request;
DELETE FROM car_rental_listing;

COMMIT;


-- -------------------------------------------------------------------------------------
-- STEP 3: check. Every count should be 0.
-- -------------------------------------------------------------------------------------
SELECT 'rental_cycle'       AS table_name, COUNT(*) AS rows_left FROM rental_cycle
UNION ALL SELECT 'rental_request',      COUNT(*) FROM rental_request
UNION ALL SELECT 'car_rental_listing',  COUNT(*) FROM car_rental_listing
UNION ALL SELECT 'carpool_listing still paused by a rental', COUNT(*)
          FROM carpool_listing
          WHERE status = 'PAUSED'
            AND paused_reason = 'This vehicle is currently rented out. It is unavailable until it is returned.';
