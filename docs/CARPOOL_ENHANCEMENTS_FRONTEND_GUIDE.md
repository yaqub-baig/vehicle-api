# Car Lift (Carpool) Enhancements — Frontend Integration Guide

## Overview

This guide covers four new features added to the existing carpool flow. Read it alongside `CARPOOL_FRONTEND_GUIDE.md` — the base flow (address lookups, create/update/cancel listing, connect, accept/reject) is unchanged. This document only covers what is **new**.

**What changed:**
1. **Trip frequency** — `ONE_TIME | DAILY | WEEKLY | MONTHLY` on every listing
2. **Trip direction** — `ONE_WAY | ROUND_TRIP` on every listing
3. **Driver gender declaration** (OFFER only) — driver self-declares `MALE | FEMALE`
4. **Driver gender preference** (SEEKER only) — seeker sets `ANY | FEMALE_ONLY | MALE_ONLY`
5. **Seat availability from bookings** — `availableSeats` now decrements on accept and restores on cancel
6. **Seats requested** — seeker specifies how many seats when connecting

**Breaking changes:** None. All new fields are optional on creation and default gracefully. Existing listings continue to work.

**Ratings:** riders and drivers rate each other after a shared ride, and listing cards show `posterRating` / `posterRatingCount`. See `CARPOOL_RATINGS_FRONTEND_GUIDE.md`.

---

## New Enum Reference

```javascript
// src/constants/carpoolEnums.js

export const CARPOOL_FREQUENCY = {
  ONE_TIME: 'ONE_TIME',
  DAILY:    'DAILY',
  WEEKLY:   'WEEKLY',
  MONTHLY:  'MONTHLY',
};

export const CARPOOL_TRIP_DIRECTION = {
  ONE_WAY:    'ONE_WAY',
  ROUND_TRIP: 'ROUND_TRIP',
};

export const DRIVER_GENDER = {
  MALE:   'MALE',
  FEMALE: 'FEMALE',
};

export const DRIVER_GENDER_PREFERENCE = {
  ANY:         'ANY',
  FEMALE_ONLY: 'FEMALE_ONLY',
  MALE_ONLY:   'MALE_ONLY',
};
```

---

## Updated API Service

The changes below are **updates to `carpoolService.js`** — replace the relevant functions.

```javascript
// Updated createListing — now includes frequency, tripDirection, driverGender, driverGenderPreference
export const createListing = async (userId, data) => {
  const isOffer = data.type === 'OFFER';
  const response = await fetch(LISTINGS_URL, {
    method: 'POST',
    headers: getHeaders(userId),
    body: JSON.stringify({
      type: data.type,
      originAddress: data.originAddress,
      destinationAddress: data.destinationAddress,
      travelDateTime: data.travelDateTime,
      budget: data.budget,
      frequency: data.frequency || 'ONE_TIME',
      tripDirection: data.tripDirection || 'ONE_WAY',

      // OFFER only
      availableSeats:  isOffer ? data.availableSeats  : undefined,
      carDescription:  isOffer ? data.carDescription  : undefined,
      driverGender:    isOffer ? data.driverGender     : undefined,

      // SEEKER only
      driverGenderPreference: !isOffer ? data.driverGenderPreference : undefined,
    })
  });
  return response.json();
};

// Updated browseListings — now accepts frequency, tripDirection, driverGender filters
export const browseListings = async (type, filters = {}) => {
  const params = new URLSearchParams({ type });
  if (filters.originTerritoryAreaId)      params.append('originTerritoryAreaId',      filters.originTerritoryAreaId);
  if (filters.destinationTerritoryAreaId) params.append('destinationTerritoryAreaId', filters.destinationTerritoryAreaId);
  if (filters.frequency)                  params.append('frequency',                  filters.frequency);
  if (filters.tripDirection)              params.append('tripDirection',               filters.tripDirection);
  if (filters.driverGender)              params.append('driverGender',               filters.driverGender);
  const response = await fetch(`${LISTINGS_URL}/browse?${params}`);
  return response.json();
};

// Updated connectFromListing — now accepts seatsRequested
export const connectFromListing = async (userId, requesterListingId, targetListingId, options = {}) => {
  const response = await fetch(CONNECTIONS_URL, {
    method: 'POST',
    headers: getHeaders(userId),
    body: JSON.stringify({
      requesterListingId,
      targetListingId,
      message: options.message || null,
      seatsRequested: options.seatsRequested || 1,
    })
  });
  return response.json();
};

// Updated connectDirect — now accepts seatsRequested
export const connectDirect = async (userId, targetListingId, requesterListingDetails, options = {}) => {
  const response = await fetch(CONNECTIONS_URL, {
    method: 'POST',
    headers: getHeaders(userId),
    body: JSON.stringify({
      targetListingId,
      requesterListingDetails,
      message: options.message || null,
      seatsRequested: options.seatsRequested || 1,
    })
  });
  return response.json();
};
```

---

## Updated Endpoint Reference

### `POST /carpool-listings` — new fields

| Field | Type | Who sends it | Required? | Default |
|---|---|---|---|---|
| `frequency` | `CarpoolFrequency` | OFFER + SEEKER | No | `ONE_TIME` |
| `recurrenceEndDate` | `LocalDate` (`"2027-03-31"`) | OFFER + SEEKER, repeating only | No | `null` (repeats until cancelled) |
| `tripDirection` | `CarpoolTripDirection` | OFFER + SEEKER | No | `ONE_WAY` |
| `driverGender` | `DriverGender` | **OFFER only** | No | `null` |
| `driverGenderPreference` | `DriverGenderPreference` | **SEEKER only** | No | `null` |

> Server automatically strips `driverGender` from SEEKER requests and `driverGenderPreference` from OFFER requests — no need to guard on the client, but good practice to do so anyway.

### `POST /carpool-connections` — new field

| Field | Type | Notes |
|---|---|---|
| `seatsRequested` | Integer | How many seats the seeker wants. Default `1`. Must be ≤ offer's current `availableSeats` or the request returns 400. |

### `GET /carpool-listings/browse` — new query params

| Param | Type | Notes |
|---|---|---|
| `frequency` | `CarpoolFrequency` | Optional — filter by trip repeat pattern |
| `tripDirection` | `CarpoolTripDirection` | Optional — `ONE_WAY` or `ROUND_TRIP` |
| `driverGender` | `DriverGender` | Optional — filter OFFER listings by driver's declared gender |

### `PUT /carpool-connections/{id}/cancel`

**Changed behaviour:** cancel now works on both `PENDING` **and `ACCEPTED`** connections (not just PENDING).
- Cancelling a `PENDING` connection: no seat change.
- Cancelling an `ACCEPTED` connection: seats are restored on the offer listing automatically.

---

## New Fields in Listing Response

Every listing response now includes:

```json
{
  "id": 1,
  "type": "OFFER",
  "frequency": "DAILY",
  "tripDirection": "ONE_WAY",
  "driverGender": "FEMALE",
  "driverGenderPreference": null,
  "availableSeats": 2,
  "status": "ACTIVE",
  "..."
}
```

| Field | OFFER | SEEKER |
|---|---|---|
| `frequency` | always present | always present |
| `tripDirection` | always present | always present |
| `driverGender` | present if driver declared it | always `null` |
| `driverGenderPreference` | always `null` | present if seeker set a preference |
| `availableSeats` | live count (decrements on booking) | always `null` |

---

## Repeating Trips (DAILY / WEEKLY / MONTHLY)

A repeating listing is **one listing that moves forward** to its next trip. It doesn't expire after the first trip.

- `travelDateTime` is always the **next** trip. About 30 minutes after a trip's time passes (the expiry sweep
  interval), the server moves it on by 1 day, 1 week or 1 month at the same time of day. `returnDateTime`
  moves by the same amount.
- The listing stays `ACTIVE`, so it keeps showing in browse and matching.
- **Seats are standing bookings.** An accepted passenger keeps their seat on every trip, and `availableSeats`
  doesn't reset. A fully booked repeating ride stays `COMPLETED` but its `travelDateTime` still moves forward.
  A seat frees up only when a connection is cancelled.
- `recurrenceEndDate` (optional) is the last date a trip may fall on, and it's included. After the last trip
  the listing becomes `EXPIRED`. `null` means it repeats until the poster cancels it.
- `ONE_TIME` listings work as before: they expire once `travelDateTime` passes.
- A repeating listing that was paused while its vehicle was lent or rented out also moves on to its next trip
  when it resumes, instead of expiring.
- Repeating listings that were expired before this change (for example a `DAILY` offer showing `EXPIRED` with
  an old `travelDateTime`) come back on their own at the next sweep. They move to their next trip and become
  `ACTIVE`, or `PAUSED` with a `pausedReason` if the vehicle is currently lent or rented out. A repeating
  listing whose `recurrenceEndDate` has passed stays `EXPIRED`. No frontend change is needed: refetch
  `my-listings` and the status updates.

```
DAILY offer, travelDateTime 12 Dec 08:00, recurrenceEndDate 14 Dec
12 Dec ~08:30 → travelDateTime 13 Dec 08:00, ACTIVE
13 Dec ~08:30 → travelDateTime 14 Dec 08:00, ACTIVE
14 Dec ~08:30 → no trip after 14 Dec → EXPIRED
```

**UI rules:**
- Show the schedule from `frequency` + the time of `travelDateTime`, e.g. "Daily at 08:00 · next trip 13 Dec".
- Show "until 31 Mar" when `recurrenceEndDate` is set.
- In the create/edit form, show the optional end-date picker only for `DAILY` / `WEEKLY` / `MONTHLY`.
- Monthly trips on the 29th–31st move to the last day of shorter months, and stay on that earlier day afterwards.

| Error | code | message |
|---|---|---|
| `recurrenceEndDate` before the first trip's date | 400 | Recurrence end date can't be before the first trip date |

---

## Seat Availability — What to Show in UI

`availableSeats` is now **live** — it reflects how many seats remain after accepted bookings.

```
3 seats set on creation
→ 1 connection accepted (1 seat) → availableSeats = 2
→ 1 connection accepted (2 seats) → availableSeats = 0, status = COMPLETED
→ 1 accepted connection cancelled → availableSeats = 2, status = ACTIVE
```

**UI rules:**
- Show `availableSeats` prominently on OFFER cards (e.g. "2 seats left")
- When `availableSeats === 0` or `status === "COMPLETED"`, show "Fully booked" and disable the Connect button
- When a seeker connects, let them pick how many seats they want (1 up to `availableSeats`)
- If a seeker cancels an ACCEPTED connection, their seats come back — the listing may flip from COMPLETED back to ACTIVE

---

## UI Form Checklist

### Create / Edit Listing form

**New fields to add for OFFER:**

```jsx
// Trip Frequency
<select name="frequency" defaultValue="ONE_TIME">
  <option value="ONE_TIME">One-time trip</option>
  <option value="DAILY">Daily</option>
  <option value="WEEKLY">Weekly</option>
  <option value="MONTHLY">Monthly</option>
</select>

// Trip Direction
<select name="tripDirection" defaultValue="ONE_WAY">
  <option value="ONE_WAY">One way</option>
  <option value="ROUND_TRIP">Round trip</option>
</select>

// Driver Gender (optional)
<select name="driverGender">
  <option value="">Prefer not to say</option>
  <option value="MALE">Male driver</option>
  <option value="FEMALE">Female driver</option>
</select>
```

**New fields to add for SEEKER:**

```jsx
// Trip Frequency (same as OFFER)

// Trip Direction (same as OFFER)

// Gender Preference
<select name="driverGenderPreference" defaultValue="ANY">
  <option value="ANY">No preference</option>
  <option value="FEMALE_ONLY">Female driver only</option>
  <option value="MALE_ONLY">Male driver only</option>
</select>
```

### Browse / Filter panel — new filters

```jsx
// Frequency filter
<select onChange={v => setFilter('frequency', v)}>
  <option value="">Any frequency</option>
  <option value="ONE_TIME">One-time</option>
  <option value="DAILY">Daily</option>
  <option value="WEEKLY">Weekly</option>
  <option value="MONTHLY">Monthly</option>
</select>

// Direction filter
<select onChange={v => setFilter('tripDirection', v)}>
  <option value="">Any direction</option>
  <option value="ONE_WAY">One way</option>
  <option value="ROUND_TRIP">Round trip</option>
</select>

// Driver gender filter (useful when browsing OFFER listings)
<select onChange={v => setFilter('driverGender', v)}>
  <option value="">Any driver</option>
  <option value="FEMALE">Female driver</option>
  <option value="MALE">Male driver</option>
</select>
```

### Connection request — seats picker

```jsx
// Show this when a seeker is about to connect to an offer
<label>How many seats do you need?</label>
<input
  type="number"
  min={1}
  max={offerListing.availableSeats}
  defaultValue={1}
  name="seatsRequested"
/>
<p>{offerListing.availableSeats} seat(s) available</p>
```

---

## Examples

### Create a daily round-trip OFFER with female driver

**Request** — `POST /carpool-listings`, header `X-Auto-Adda-Id: 101`
```json
{
  "type": "OFFER",
  "originAddress": { "countryId": 1, "stateTerritoryId": 2, "territoryAreaId": 15 },
  "destinationAddress": { "countryId": 1, "stateTerritoryId": 2, "territoryAreaId": 22 },
  "travelDateTime": "2026-12-10T08:00:00",
  "budget": 1500,
  "availableSeats": 3,
  "carDescription": "White Toyota Corolla",
  "frequency": "DAILY",
  "tripDirection": "ROUND_TRIP",
  "driverGender": "FEMALE"
}
```

**Response** (`body` excerpt)
```json
{
  "id": 42,
  "type": "OFFER",
  "availableSeats": 3,
  "frequency": "DAILY",
  "tripDirection": "ROUND_TRIP",
  "driverGender": "FEMALE",
  "driverGenderPreference": null,
  "status": "ACTIVE"
}
```

---

### Create a SEEKER listing requesting a female driver

**Request** — `POST /carpool-listings`, header `X-Auto-Adda-Id: 202`
```json
{
  "type": "SEEKER",
  "originAddress": { "countryId": 1, "stateTerritoryId": 2, "territoryAreaId": 15 },
  "destinationAddress": { "countryId": 1, "stateTerritoryId": 2, "territoryAreaId": 22 },
  "travelDateTime": "2026-12-10T08:00:00",
  "budget": 2000,
  "frequency": "DAILY",
  "tripDirection": "ROUND_TRIP",
  "driverGenderPreference": "FEMALE_ONLY"
}
```

**Response** (`body` excerpt)
```json
{
  "id": 43,
  "type": "SEEKER",
  "availableSeats": null,
  "frequency": "DAILY",
  "tripDirection": "ROUND_TRIP",
  "driverGender": null,
  "driverGenderPreference": "FEMALE_ONLY",
  "status": "ACTIVE"
}
```

---

### Browse OFFER listings — female driver, round trip, daily

**Request** — `GET /carpool-listings/browse?type=OFFER&tripDirection=ROUND_TRIP&frequency=DAILY&driverGender=FEMALE`

---

### Connect to an offer requesting 2 seats

**Request** — `POST /carpool-connections`, header `X-Auto-Adda-Id: 202`
```json
{
  "requesterListingId": 43,
  "targetListingId": 42,
  "seatsRequested": 2
}
```

**Success response**
```json
{
  "status": "success",
  "code": "201",
  "message": "Connection request sent",
  "body": { "id": 7, "status": "PENDING", "seatsRequested": 2, "..." }
}
```

**Not enough seats (offer has 1 seat left, seeker asks for 2)**
```json
{
  "status": "error",
  "code": "400",
  "message": "Not enough seats available on this offer (available: 1, requested: 2)"
}
```

---

### Accept a connection — seats decrement automatically

After driver (userId 101) calls `PUT /carpool-connections/7/accept`:
- Offer listing `availableSeats` goes from `3` → `1` (2 seats taken)
- If `availableSeats` reaches `0`, listing `status` flips to `COMPLETED` automatically

---

### Cancel an ACCEPTED connection — seats restored

Seeker (userId 202) calls `PUT /carpool-connections/7/cancel`:
- Works even though the connection was `ACCEPTED`
- Offer listing `availableSeats` goes from `1` → `3`
- If listing was `COMPLETED` (fully booked), `status` flips back to `ACTIVE`

---

## Nationality — ISO Country Code

`nationality` on carpool listings is an **ISO 3166-1 alpha-2 code** (e.g. `"AE"`, `"IN"`), the same value
stored on the user's identity profile. Send it straight from the profile; no country-id lookup is needed.

| Where | Before | Now |
|---|---|---|
| Create / update listing, implicit listing (`requesterListingDetails`) | `nationalityCountryId: 5` | `nationality: "AE"` |
| Listing response | `nationality: { id, code, name, ... }` | `nationality: "AE"` |
| Browse filter | `?nationalityCountryId=5` | `?nationality=AE` |

The code is trimmed and upper-cased (`" ae "` → `"AE"`). An invalid code such as `UAE` returns 400.
To show a name, use `new Intl.DisplayNames(['en'], { type: 'region' }).of('AE')`.

---

## Error Responses — New Cases

| Scenario | code | message |
|---|---|---|
| `seatsRequested` > `availableSeats` | 400 | Not enough seats available on this offer (available: X, requested: Y) |
| Listings have different `tripDirection` | 400 | These listings are not compatible for connecting |
| Seeker wants female-only but offer has no declared gender | 400 | These listings are not compatible for connecting |
| Seeker wants female-only but offer declares MALE gender | 400 | These listings are not compatible for connecting |
| Cancelling a COMPLETED or REJECTED connection | 400 | Only pending or accepted connections can be cancelled |

---

## Matching Logic — What the Server Checks

When `GET /{id}/matches` is called, the server now filters compatible listings by:

1. **Route** — same `territoryArea` both ends (unchanged)
2. **Budget** — seeker budget ≥ offer price per seat (unchanged)
3. **Trip direction** — must match exactly (new)
4. **Seat availability** — offer must have `availableSeats > 0` (new)
5. **Gender preference** — if seeker set `FEMALE_ONLY`/`MALE_ONLY`, only offers whose `driverGender` matches are returned (new)

A seeker listing with `driverGenderPreference: ANY` or `null` will match offers regardless of their `driverGender`.
