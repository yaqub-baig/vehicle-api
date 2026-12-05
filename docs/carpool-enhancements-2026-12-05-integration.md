# Carpool Listing Enhancements — Integration Guide

*2026-12-05*

Three new capabilities were added to the carpool listing flow today:

1. **Landmark** — a free-text pin description on both origin and destination addresses (e.g. "Near Dubai Mall Gate 1")
2. **Return time** — an optional `returnDateTime` for round-trip listings
3. **Images** — attach existing `MediaFile` records as photos on a listing
4. **Vehicle link** — optionally link a registered `VehicleDetails` record to an OFFER listing

All changes are backwards-compatible. Existing clients that omit the new fields continue to work without modification.

---

## Prerequisites

| Requirement | Detail |
| --- | --- |
| vehicle-api | Running and connected to its database |
| Auth header | `X-Auto-Adda-Id: <userId>` on every request |
| DB migrations | Run both migration files below before first use |

**Migrations to run (in order):**
```
migrations/2026-12-05_carpool_landmark_return_time.sql
migrations/2026-12-05_carpool_vehicle_and_images.sql
```

---

## Changed Request Shape — `CarpoolListingRequest`

Applies to `POST /carpool-listings` and `PUT /carpool-listings/{id}`.

```json
{
  "type": "OFFER",
  "originAddress": {
    "countryId": 1,
    "stateTerritoryId": 2,
    "territoryAreaId": 10,
    "streetId": null,
    "googleMapsUrl": "https://maps.google.com/...",
    "landmark": "Near Dubai Mall Gate 1"
  },
  "destinationAddress": {
    "countryId": 1,
    "stateTerritoryId": 2,
    "territoryAreaId": 15,
    "landmark": "Opposite Carrefour, JLT"
  },
  "travelDateTime": "2026-12-10T07:30:00",
  "returnDateTime": "2026-12-10T18:00:00",
  "budget": 25.00,
  "availableSeats": 2,
  "vehicleDetailsId": 101,
  "imageIds": [45, 46],
  "tripDirection": "ROUND_TRIP",
  "frequency": "DAILY"
}
```

| New field | Location | Type | Required | Notes |
| --- | --- | --- | --- | --- |
| `originAddress.landmark` | AddressRequest | String | No | Free text, max 500 chars |
| `destinationAddress.landmark` | AddressRequest | String | No | Free text, max 500 chars |
| `returnDateTime` | CarpoolListingRequest | LocalDateTime | No | Only meaningful when `tripDirection = ROUND_TRIP` |
| `vehicleDetailsId` | CarpoolListingRequest | Integer | No | Must be an existing VehicleDetails id; 404 if not found |
| `imageIds` | CarpoolListingRequest | List\<Long\> | No | Must be existing MediaFile ids; silently ignored if id not found |

---

## Changed Response Shape — `CarpoolListingResponse`

```json
{
  "id": 55,
  "userId": 12,
  "posterName": "Ahmed Al-Mansoori",
  "type": "OFFER",
  "originAddress": {
    "country": { "id": 1, "name": "UAE" },
    "territoryArea": { "id": 10, "name": "Downtown Dubai" },
    "googleMapsUrl": "https://maps.google.com/...",
    "landmark": "Near Dubai Mall Gate 1"
  },
  "destinationAddress": {
    "country": { "id": 1, "name": "UAE" },
    "territoryArea": { "id": 15, "name": "JLT" },
    "landmark": "Opposite Carrefour, JLT"
  },
  "travelDateTime": "2026-12-10T07:30:00",
  "returnDateTime": "2026-12-10T18:00:00",
  "budget": 25.00,
  "availableSeats": 2,
  "vehicleDetails": {
    "id": 101,
    "brand": "Toyota",
    "model": "Camry",
    "year": "2023",
    "vehicleColor": "White",
    "nickName": "My Daily",
    "mainImageId": 88
  },
  "images": [
    {
      "id": 45,
      "fileName": "car-front.jpg",
      "filePath": "uploads/carpool/car-front.jpg",
      "mediaType": "image/jpeg",
      "size": 204800,
      "fileUrl": null,
      "createdAt": "2026-12-05T10:00:00"
    }
  ],
  "tripDirection": "ROUND_TRIP",
  "frequency": "DAILY",
  "status": "ACTIVE"
}
```

| New field | Type | Notes |
| --- | --- | --- |
| `originAddress.landmark` | String \| null | Null if not set |
| `destinationAddress.landmark` | String \| null | Null if not set |
| `returnDateTime` | LocalDateTime \| null | Null for ONE_WAY listings |
| `vehicleDetails` | CarpoolVehicleResponse \| null | Null if no vehicle linked |
| `images` | List\<MediaFileResponse\> | Empty list if no images attached |

---

## `CarpoolVehicleResponse` shape

```json
{
  "id": 101,
  "brand": "Toyota",
  "model": "Camry",
  "year": "2023",
  "vehicleColor": "White",
  "nickName": "My Daily",
  "mainImageId": 88
}
```

To display the main vehicle image, use the existing media file endpoint with `mainImageId`.

---

## DB Changes

### `carpool_listing` — new columns

| Column | Type | Nullable | Notes |
| --- | --- | --- | --- |
| `origin_landmark` | VARCHAR(500) | YES | Free-text landmark for origin |
| `destination_landmark` | VARCHAR(500) | YES | Free-text landmark for destination |
| `return_date_time` | DATETIME | YES | Return leg of a round trip |
| `vehicle_details_id` | INT | YES | FK-style ref to `vehicle_details.id` (no hard FK) |

### New join table — `carpool_listing_image`

```sql
carpool_listing_image (
  listing_id    BIGINT  NOT NULL,
  media_file_id BIGINT  NOT NULL,
  PRIMARY KEY (listing_id, media_file_id)
)
```

---

## Usage Examples

### Create a round-trip OFFER with landmark, vehicle, and photos

```http
POST /carpool-listings
X-Auto-Adda-Id: 12
Content-Type: application/json

{
  "type": "OFFER",
  "originAddress": {
    "countryId": 1,
    "stateTerritoryId": 2,
    "territoryAreaId": 10,
    "landmark": "Near Dubai Mall Gate 1"
  },
  "destinationAddress": {
    "countryId": 1,
    "stateTerritoryId": 2,
    "territoryAreaId": 15,
    "landmark": "Opposite Carrefour, JLT"
  },
  "travelDateTime": "2026-12-10T07:30:00",
  "returnDateTime": "2026-12-10T18:00:00",
  "budget": 25.00,
  "availableSeats": 2,
  "tripDirection": "ROUND_TRIP",
  "vehicleDetailsId": 101,
  "imageIds": [45, 46]
}
```

Returns `201` with the full listing response including `vehicleDetails` and `images`.

### Create a simple ONE_WAY listing (no new fields needed)

Existing payloads without `landmark`, `returnDateTime`, `vehicleDetailsId`, or `imageIds` continue to work — all new fields default to null / empty list.

### Update images on an existing listing

```http
PUT /carpool-listings/55
X-Auto-Adda-Id: 12
Content-Type: application/json

{
  "type": "OFFER",
  "originAddress": { ... },
  "destinationAddress": { ... },
  "travelDateTime": "2026-12-10T07:30:00",
  "budget": 25.00,
  "availableSeats": 2,
  "imageIds": [45, 47, 48]
}
```

The image list is replaced in full on every update — pass the complete desired set.

---

## Notes for Frontend

- **Landmark display**: show inline below the territory area name in address components. Keep it subtle — it supplements, not replaces, the structured address.
- **Return time**: only show the return time field in the create/edit form when `tripDirection == ROUND_TRIP`.
- **Vehicle link**: on OFFER listings, show `vehicleDetails.brand + model + year` and load the main image using `mainImageId`. Show nothing if `vehicleDetails` is null.
- **Images**: render as a horizontal scroll strip on the listing card. The `fileUrl` field is currently null — construct the URL from `filePath` using your CDN base URL.
