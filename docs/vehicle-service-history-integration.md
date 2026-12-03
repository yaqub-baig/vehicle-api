# Vehicle Service History — Integration Guide

*2026-12-03*

vehicle-api is the single source of truth for a vehicle's service timeline. Records can be entered manually, bulk-imported from historical data, or linked to live garage work orders — all surfaced through one unified endpoint.

The feature adds five REST endpoints under `/vehicle-service-records` and one new DB table. Garage work orders are stored as a lightweight reference (`externalWorkOrderId`) rather than duplicated; their live status is fetched from garage-api on read.

---

## Prerequisites

| Requirement | Detail |
| --- | --- |
| vehicle-api | Running and connected to its database |
| garage-api | Running on `localhost:8020` (fail-open if down) |
| Auth header | `X-Auto-Adda-Id: <userId>` on every request |
| DB migration | Run `migrations/2026-12-03_vehicle_service_record.sql` before first use |

---

## Endpoints

### POST /vehicle-service-records
Create a single MANUAL record.

**Request body**
```json
{
  "vehicleId": 42,
  "serviceType": "OIL_CHANGE",
  "serviceDate": "2026-11-15",
  "mileageAtService": 45000,
  "serviceDescription": "Full synthetic oil change",
  "cost": 85.00,
  "nextServiceDate": "2027-05-15",
  "nextServiceMileage": 50000,
  "serviceCenterName": "AutoCare Dubai"
}
```
**Response** `201` — `GenericResponse` with the saved record in `body`.

---

### POST /vehicle-service-records/bulk
Import up to 50 records at once (source tagged `IMPORTED`).

**Request body**
```json
{
  "vehicleId": 42,
  "records": [
    { "serviceType": "BRAKE_SERVICE", "serviceDate": "2025-03-10", "cost": 320.00 },
    { "serviceType": "TYRE_ROTATION", "serviceDate": "2025-07-22" }
  ]
}
```
**Response** `201` — list of all saved records.

---

### GET /vehicle-service-records/vehicle/{vehicleId}
Return all non-deleted records for a vehicle, sorted by `serviceDate DESC`. GARAGE_WORK_ORDER records are enriched with live `garageStatus`.

**Response** `200` — list of `VehicleServiceRecordResponse`.

---

### PUT /vehicle-service-records/{id}
Update a MANUAL, IMPORTED, or EXTRACTED record. GARAGE_WORK_ORDER records cannot be edited here.

**Response** `200` — updated record, or `400` if the record is a garage work order.

---

### DELETE /vehicle-service-records/{id}
Soft-delete a record (`isDeleted = true`). No longer appears in GET results.

**Response** `200` confirmation, or `404` if not found.

---

## Record Sources

| Source | Set by | Editable | Notes |
| --- | --- | --- | --- |
| `MANUAL` | `POST /vehicle-service-records` | Yes | Owner-entered, single record |
| `IMPORTED` | `POST /vehicle-service-records/bulk` | Yes | Batch history import, up to 50 per call |
| `EXTRACTED` | Reserved (e.g., OCR from receipts) | Yes | Not yet produced by any endpoint |
| `GARAGE_WORK_ORDER` | Future: garage-api push or linking endpoint | No | Stored as `externalWorkOrderId`; details fetched live |

Only `MANUAL`, `IMPORTED`, and `EXTRACTED` records can be updated via PUT. Editing a `GARAGE_WORK_ORDER` record returns `400`.

---

## Garage Work Order Enrichment

On `GET /vehicle-service-records/vehicle/{vehicleId}`, records with `source = GARAGE_WORK_ORDER` have `garageStatus` populated from a single garage-api call:

```
GET http://localhost:8020/work-orders/vehicle/{vehicleId}
```

**Fail-open** — if garage-api is down, the exception is logged as a warning and records are returned with `garageStatus = null`. No 5xx is propagated to the caller.

---

## Bulk Import

- Max **50 records** per request (`@Size(max = 50)`). Exceeding returns `400`.
- `vehicleId` on the wrapper applies to every record in the batch.
- Entire batch is rolled back on any save failure (single `@Transactional`).
- All fields except `vehicleId` on the wrapper are optional.

---

## Migration SQL

File: `migrations/2026-12-03_vehicle_service_record.sql`

```sql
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
```

No FK on `vehicle_id` — consistent with the pattern used throughout vehicle-api.

---

## End-to-End Example

**1. Run the migration**
```bash
mysql -u root -p vehicle_db < migrations/2026-12-03_vehicle_service_record.sql
```

**2. Bulk-import historical records**
```http
POST /vehicle-service-records/bulk
X-Auto-Adda-Id: 101

{
  "vehicleId": 42,
  "records": [
    { "serviceType": "OIL_CHANGE", "serviceDate": "2024-06-10", "mileageAtService": 30000, "cost": 75.00 },
    { "serviceType": "BRAKE_SERVICE", "serviceDate": "2025-01-20", "mileageAtService": 38000, "cost": 420.00 }
  ]
}
```
Returns `201`, `source = IMPORTED`.

**3. Add a manual record**
```http
POST /vehicle-service-records
X-Auto-Adda-Id: 101

{ "vehicleId": 42, "serviceType": "GENERAL_INSPECTION", "serviceDate": "2026-11-30", "mileageAtService": 47500, "cost": 150.00 }
```
Returns `201`, `source = MANUAL`.

**4. Fetch the full timeline**
```http
GET /vehicle-service-records/vehicle/42
X-Auto-Adda-Id: 101
```
Returns all records newest first, with live `garageStatus` on any work-order records.

**5. Correct a field**
```http
PUT /vehicle-service-records/2
X-Auto-Adda-Id: 101

{ "vehicleId": 42, "serviceType": "BRAKE_SERVICE", "serviceDate": "2025-01-20", "mileageAtService": 38500, "cost": 420.00 }
```
Returns `200` with the corrected record.
