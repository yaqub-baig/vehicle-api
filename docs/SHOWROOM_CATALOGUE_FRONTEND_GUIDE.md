# Showroom Catalogue & Quote Requests - Frontend Integration Guide

## Overview

This guide covers the `NEW_CAR_SHOWROOM` catalogue: a showroom publishes **offerings**
(brand / model / trim / indicative price / photos), buyers browse them and **request a quote**.
It follows the same conventions as `NUMBER_PLATE_FRONTEND_GUIDE.md` — reuse
`src/config/api.js` (`API_BASE_URL`, `getHeaders(userId)`).

```
Showroom owner                     Buyer
--------------                     -----
POST   /companies/{id}/catalogue-offerings
PUT    .../catalogue-offerings/{oid}
PUT    .../catalogue-offerings/{oid}/status?value=INACTIVE
                                   GET  /catalogue-offerings/browse   (public, paginated)
                                   GET  /catalogue-offerings/{id}     (public)
                                   POST /catalogue-quote-requests     -> PENDING
PUT  /catalogue-quote-requests/{id}/accept  (quotedPrice, responseMessage)  -> ACCEPTED (contacts shared)
PUT  /catalogue-quote-requests/{id}/reject
                                   PUT  /catalogue-quote-requests/{id}/cancel  (while PENDING)
```

Key rules:

- A company must be a **`NEW_CAR_SHOWROOM`** (see `COMPANY_TYPES_FRONTEND_GUIDE.md`) and the
  caller must be its owner to create/update offerings or respond to quotes.
- Offering `status`: `ACTIVE` (browsable), `INACTIVE` (hidden), `ARCHIVED` (retired).
- Only `ACTIVE` offerings appear in `/browse` and accept new quote requests.
- **Accepting a quote does not deactivate the offering** — a showroom can field several buyers.
  It only sets that request to `ACCEPTED` and shares contact details on that request.
- `buyerContact*` / `showroomContact*` on a quote response are `null` until `status == ACCEPTED`.
- All offering/quote endpoints except the two public GETs require `X-Auto-Adda-Id`.
- **Detect errors by `status !== 'success'`** (or by `code`). Most errors come back with
  `status: "error"`, but some come back with `status: "failed"`: owner/type checks, unknown
  company, invalid status value, and request-body validation. See [Error Responses](#error-responses).

---

## API Service

```javascript
// src/services/catalogueService.js
import API_BASE_URL, { getHeaders } from '../config/api';

// ============================================
// CATALOGUE OFFERINGS
// ============================================

// Upload photos first via POST /mediafiles/upload, then pass the MediaFile ids as imageIds.
export const createOffering = async (userId, companyId, data) => {
  const response = await fetch(`${API_BASE_URL}/companies/${companyId}/catalogue-offerings`, {
    method: 'POST',
    headers: getHeaders(userId),
    body: JSON.stringify({
      brand: data.brand,
      model: data.model,
      trimName: data.trimName || null,
      modelYear: data.modelYear,
      indicativePrice: data.indicativePrice,
      description: data.description || null,
      imageIds: data.imageIds || [],
      // Vehicle details: all optional, see "Vehicle details" below for allowed values.
      bodyType: data.bodyType,               // 'SUV'
      seats: data.seats,                     // 5
      doors: data.doors,                     // 5
      regionalSpec: data.regionalSpec,       // 'GCC'
      condition: data.condition,             // 'NEW' (default) | 'DEMO'
      fuelType: data.fuelType,               // 'PLUG_IN_HYBRID'
      engineSizeLitres: data.engineSizeLitres, // 3.0
      cylinders: data.cylinders,             // 6
      horsepower: data.horsepower,           // 489
      torqueNm: data.torqueNm,               // 700
      transmission: data.transmission,       // 'AUTOMATIC'
      drivetrain: data.drivetrain,           // 'AWD'
      topSpeedKmh: data.topSpeedKmh,         // 250
      acceleration0To100: data.acceleration0To100, // 4.8
      fuelEconomyL100km: data.fuelEconomyL100km,   // 1.7
      electricRangeKm: data.electricRangeKm, // 94
      batteryKwh: data.batteryKwh,           // 25.7
      exteriorColours: data.exteriorColours, // ['Carbon Black', 'Mineral White']
      interiorColours: data.interiorColours, // ['Cognac leather']
      features: data.features,               // ['PANORAMIC_ROOF', 'LEATHER_SEATS', 'CAMERA_360']
      stockStatus: data.stockStatus,         // 'IN_STOCK'
      deliveryWeeks: data.deliveryWeeks,     // 0
      unitsAvailable: data.unitsAvailable    // 3
    })
  });
  return response.json();
};

// PUT needs the full form: brand, model, modelYear and indicativePrice are required here too.
// imageIds: leave it out to keep the current photos, [] removes them all, a list replaces them.
// status is optional ('ACTIVE' | 'INACTIVE' | 'ARCHIVED').
// Vehicle details are different: a detail you leave out keeps its stored value (so send only
// what changed, or the whole form, either works). For exteriorColours / interiorColours /
// features: leave out = keep, [] = clear, a list = replace.
export const updateOffering = async (userId, companyId, offeringId, data) => {
  const response = await fetch(`${API_BASE_URL}/companies/${companyId}/catalogue-offerings/${offeringId}`, {
    method: 'PUT',
    headers: getHeaders(userId),
    body: JSON.stringify(data)
  });
  return response.json();
};

// value: 'ACTIVE' | 'INACTIVE' | 'ARCHIVED'
export const setOfferingStatus = async (userId, companyId, offeringId, value) => {
  const response = await fetch(
    `${API_BASE_URL}/companies/${companyId}/catalogue-offerings/${offeringId}/status?value=${value}`,
    { method: 'PUT', headers: getHeaders(userId) }
  );
  return response.json();
};

export const getOfferingsForCompany = async (companyId) => {
  const response = await fetch(`${API_BASE_URL}/companies/${companyId}/catalogue-offerings`);
  return response.json();
};

export const getOfferingById = async (offeringId) => {
  const response = await fetch(`${API_BASE_URL}/catalogue-offerings/${offeringId}`);
  return response.json();
};

// Public, paginated. All filters optional, BUT price and year are ranges sent in pairs:
// minPrice + maxPrice together (both > 0, min <= max), fromYear + toYear together (from <= to).
// Sending only one side of a pair is a 400. For a "min only" filter, send a high max
// (and for "max only", send a min such as 1).
// bodyType / fuelType / transmission / regionalSpec / stockStatus: exact match on one value.
// sortBy can also be 'horsepower'.
export const browseOfferings = async ({
  brand, model, minPrice, maxPrice, fromYear, toYear, companyId,
  bodyType, fuelType, transmission, regionalSpec, stockStatus,
  page = 0, size = 10, sortBy = 'createdAt', sortDirection = 'DESC'
} = {}) => {
  const params = new URLSearchParams();
  if (brand) params.set('brand', brand);
  if (model) params.set('model', model);
  if (minPrice != null && maxPrice != null) {
    params.set('minPrice', minPrice);
    params.set('maxPrice', maxPrice);
  }
  if (fromYear != null && toYear != null) {
    params.set('fromYear', fromYear);
    params.set('toYear', toYear);
  }
  if (companyId != null) params.set('companyId', companyId);
  if (bodyType) params.set('bodyType', bodyType);
  if (fuelType) params.set('fuelType', fuelType);
  if (transmission) params.set('transmission', transmission);
  if (regionalSpec) params.set('regionalSpec', regionalSpec);
  if (stockStatus) params.set('stockStatus', stockStatus);
  params.set('page', page);
  params.set('size', size);
  params.set('sortBy', sortBy);
  params.set('sortDirection', sortDirection);
  const response = await fetch(`${API_BASE_URL}/catalogue-offerings/browse?${params}`);
  return response.json();
};

// ============================================
// QUOTE REQUESTS
// ============================================

export const requestQuote = async (userId, offeringId, message = null) => {
  const response = await fetch(`${API_BASE_URL}/catalogue-quote-requests`, {
    method: 'POST',
    headers: getHeaders(userId),
    body: JSON.stringify({ offeringId, message })
  });
  return response.json();
};

// Showroom accepts: optional quotedPrice + responseMessage
export const acceptQuote = async (userId, quoteId, { quotedPrice, responseMessage } = {}) => {
  const response = await fetch(`${API_BASE_URL}/catalogue-quote-requests/${quoteId}/accept`, {
    method: 'PUT',
    headers: getHeaders(userId),
    body: JSON.stringify({ quotedPrice: quotedPrice ?? null, responseMessage: responseMessage ?? null })
  });
  return response.json();
};

export const rejectQuote = async (userId, quoteId, rejectionReason = null) => {
  const response = await fetch(`${API_BASE_URL}/catalogue-quote-requests/${quoteId}/reject`, {
    method: 'PUT',
    headers: getHeaders(userId),
    body: JSON.stringify({ rejectionReason })
  });
  return response.json();
};

export const cancelQuote = async (userId, quoteId) => {
  const response = await fetch(`${API_BASE_URL}/catalogue-quote-requests/${quoteId}/cancel`, {
    method: 'PUT',
    headers: getHeaders(userId)
  });
  return response.json();
};

export const getQuoteById = async (userId, quoteId) => {
  const response = await fetch(`${API_BASE_URL}/catalogue-quote-requests/${quoteId}`, {
    headers: getHeaders(userId)
  });
  return response.json();
};

export const getMyQuotes = async (userId, status = null) => {
  const query = status ? `?status=${status}` : '';
  const response = await fetch(`${API_BASE_URL}/catalogue-quote-requests/my${query}`, {
    headers: getHeaders(userId)
  });
  return response.json();
};

export const getQuotesForOffering = async (userId, offeringId) => {
  const response = await fetch(`${API_BASE_URL}/catalogue-quote-requests/offering/${offeringId}`, {
    headers: getHeaders(userId)
  });
  return response.json();
};

// Showroom inbox: every quote request across the company's catalogue
export const getQuotesForCompany = async (userId, companyId) => {
  const response = await fetch(`${API_BASE_URL}/catalogue-quote-requests/company/${companyId}`, {
    headers: getHeaders(userId)
  });
  return response.json();
};
```

---

## Status & Type Constants

```javascript
export const CatalogueOfferingStatus = {
  ACTIVE: 'ACTIVE',
  INACTIVE: 'INACTIVE',
  ARCHIVED: 'ARCHIVED'
};

export const CatalogueQuoteRequestStatus = {
  PENDING: 'PENDING',
  ACCEPTED: 'ACCEPTED',
  REJECTED: 'REJECTED',
  CANCELLED: 'CANCELLED'
};

// Vehicle details (values are case-insensitive on input, always upper-case in responses)
export const BodyType = ['SEDAN', 'SUV', 'HATCHBACK', 'COUPE', 'CONVERTIBLE', 'PICKUP', 'VAN', 'WAGON'];
export const RegionalSpec = ['GCC', 'US', 'EUROPEAN', 'JAPANESE', 'OTHER'];
export const OfferingCondition = ['NEW', 'DEMO'];
export const FuelType = ['PETROL', 'DIESEL', 'HYBRID', 'PLUG_IN_HYBRID', 'ELECTRIC'];
export const Transmission = ['AUTOMATIC', 'MANUAL', 'CVT', 'DCT'];
export const Drivetrain = ['FWD', 'RWD', 'AWD', 'FOUR_WD'];
export const StockStatus = ['IN_STOCK', 'ARRIVING_SOON', 'ON_ORDER'];
```

---

## Vehicle details

Every detail is **optional**: an offering with none of them still works, and older offerings
simply have them empty (`null`, or `[]` for lists).

| Field | Type | Allowed / range |
|---|---|---|
| `bodyType` | text | SEDAN, SUV, HATCHBACK, COUPE, CONVERTIBLE, PICKUP, VAN, WAGON |
| `seats` | integer | 1–60 |
| `doors` | integer | 1–6 |
| `regionalSpec` | text | GCC, US, EUROPEAN, JAPANESE, OTHER |
| `condition` | text | NEW, DEMO (NEW when not given on create) |
| `fuelType` | text | PETROL, DIESEL, HYBRID, PLUG_IN_HYBRID, ELECTRIC |
| `engineSizeLitres` | decimal | 0.1–10.0 |
| `cylinders` | integer | 0–16 (0 for electric) |
| `horsepower` | integer | 1–2000 |
| `torqueNm` | integer | 1–3000 |
| `transmission` | text | AUTOMATIC, MANUAL, CVT, DCT |
| `drivetrain` | text | FWD, RWD, AWD, FOUR_WD |
| `topSpeedKmh` | integer | 1–500 |
| `acceleration0To100` | decimal (seconds) | 1.0–30.0 |
| `fuelEconomyL100km` | decimal | 0.0–50.0 |
| `electricRangeKm` | integer | 1–2000 (EV / plug-in) |
| `batteryKwh` | decimal | 1.0–300.0 (EV / plug-in) |
| `exteriorColours` | list of text | up to 20, each up to 50 characters |
| `interiorColours` | list of text | up to 20, each up to 50 characters |
| `features` | list of codes | from `GET /vehicles/feature-options`, **Interior / Exterior / Features sections only** |
| `stockStatus` | text | IN_STOCK, ARRIVING_SOON, ON_ORDER |
| `deliveryWeeks` | integer | 0–104 |
| `unitsAvailable` | integer | 0–10000 |

- **Choice fields** accept any case, with spaces or dashes for underscores
  (`"plug-in hybrid"` = `PLUG_IN_HYBRID`), and always come back upper-case.
- **Colours** are trimmed. Blanks and repeats are dropped (case-insensitive), and the order you
  send is kept.
- **Features** use the same checklist as vehicles (see `VEHICLE_FEATURES_FRONTEND_GUIDE.md`).
  Load it from `GET /vehicles/feature-options` and **hide the Modified section**, since a
  showroom car is stock; a Modified code is refused. Radio groups (seat material, headlights)
  allow one choice each.
- **On update** a detail you leave out keeps its stored value. Lists: leave out = keep,
  `[]` = clear, a list = replace.

---

## Endpoint Reference

### Offerings

| Method | Path | Auth header | Notes |
|---|---|---|---|
| POST | `/companies/{companyId}/catalogue-offerings` | required, owner of a `NEW_CAR_SHOWROOM` | 201 on success |
| PUT | `/companies/{companyId}/catalogue-offerings/{offeringId}` | required, showroom owner | full form: `brand`, `model`, `modelYear`, `indicativePrice` required; `imageIds` omitted = keep photos, `[]` = remove all; `status` optional |
| PUT | `/companies/{companyId}/catalogue-offerings/{offeringId}/status?value=` | required, showroom owner | `ACTIVE` / `INACTIVE` / `ARCHIVED` |
| GET | `/companies/{companyId}/catalogue-offerings` | none | that showroom's offerings |
| GET | `/catalogue-offerings/{id}` | none | single offering |
| GET | `/catalogue-offerings/browse?brand=&model=&minPrice=&maxPrice=&fromYear=&toYear=&companyId=&bodyType=&fuelType=&transmission=&regionalSpec=&stockStatus=&page=&size=&sortBy=&sortDirection=` | none | `ACTIVE` offerings only; brand/model are exact, case-insensitive matches; `minPrice`+`maxPrice` and `fromYear`+`toYear` must be sent in pairs; `bodyType`/`fuelType`/`transmission`/`regionalSpec`/`stockStatus` match one value each; `page` default 0, `size` default 10 (max 100); `sortBy` ∈ `id,indicativePrice,modelYear,createdAt,horsepower` (default `createdAt`); `sortDirection` `ASC`/`DESC` (default `DESC`) |

### Quote requests — `/catalogue-quote-requests`

| Method | Path | Auth header | Notes |
|---|---|---|---|
| POST | `/` | required | buyer only; blocked on own showroom or a duplicate PENDING/ACCEPTED request |
| PUT | `/{id}/accept` | required, showroom owner | body `{ quotedPrice?, responseMessage? }`; reveals contacts; does not deactivate the offering |
| PUT | `/{id}/reject` | required, showroom owner | body `{ rejectionReason? }` |
| PUT | `/{id}/cancel` | required, buyer | only while `PENDING` |
| GET | `/{id}` | required, participant | contact fields only if `ACCEPTED` |
| GET | `/my?status=` | required | buyer's own requests; `status` optional |
| GET | `/offering/{offeringId}` | required, company owner | all requests on one offering (ownership checked, not company type) |
| GET | `/company/{companyId}` | required, company owner | inbox across the whole catalogue (ownership checked, not company type) |

---

## Example: browse response

`GET /catalogue-offerings/browse?brand=BMW&page=0&size=2`
```json
{
  "status": "success",
  "code": "200",
  "message": "Catalogue offerings retrieved successfully",
  "body": {
    "content": [
      {
        "id": 31,
        "companyId": 12,
        "companyName": "AGMC",
        "companyAddress": "Sheikh Zayed Road, Al Quoz 1, Dubai",
        "brand": "BMW",
        "model": "X5",
        "trimName": "xDrive40i M Sport",
        "modelYear": 2026,
        "indicativePrice": 450000.00,
        "description": "In stock, Carbon Black.",
        "images": [{
          "id": 90,
          "fileName": "a1b2c3.jpg",
          "originalFileName": "x5-front.jpg",
          "filePath": "...",
          "mediaType": "image/jpeg",
          "size": 245678,
          "createdAt": "2026-09-08T08:55:00"
        }],
        "status": "ACTIVE",
        "bodyType": "SUV",
        "seats": 5,
        "doors": 5,
        "regionalSpec": "GCC",
        "condition": "NEW",
        "fuelType": "PETROL",
        "engineSizeLitres": 3.0,
        "cylinders": 6,
        "horsepower": 381,
        "torqueNm": 540,
        "transmission": "AUTOMATIC",
        "drivetrain": "AWD",
        "topSpeedKmh": 250,
        "acceleration0To100": 5.4,
        "fuelEconomyL100km": 9.1,
        "electricRangeKm": null,
        "batteryKwh": null,
        "exteriorColours": ["Carbon Black", "Mineral White"],
        "interiorColours": ["Cognac leather"],
        "features": {
          "interior": [{ "code": "LEATHER_SEATS", "label": "Leather seats", "group": "SEATS" }],
          "exterior": [{ "code": "PANORAMIC_ROOF", "label": "Panoramic roof", "group": null }],
          "features": [{ "code": "CAMERA_360", "label": "360° camera", "group": null }],
          "modified": []
        },
        "stockStatus": "IN_STOCK",
        "deliveryWeeks": 0,
        "unitsAvailable": 3,
        "createdAt": "2026-09-08T09:00:00",
        "updatedAt": "2026-09-08T09:00:00"
      }
    ],
    "pageNumber": 0, "pageSize": 2, "totalElements": 1, "totalPages": 1,
    "first": true, "last": true, "empty": false, "numberOfElements": 1
  }
}
```

## Example: quote request before vs. after acceptance

**Before** (`GET /catalogue-quote-requests/100` as the buyer, `status: "PENDING"`):
```json
{
  "id": 100,
  "offeringId": 31,
  "companyId": 12,
  "buyerUserId": 202,
  "status": "PENDING",
  "message": "Best price on this trim?",
  "responseMessage": null,
  "quotedPrice": null,
  "rejectionReason": null,
  "respondedAt": null,
  "createdAt": "2026-09-08T10:00:00",
  "updatedAt": "2026-09-08T10:00:00",
  "offering": { "id": 31, "brand": "BMW", "model": "X5", "...": "..." },
  "buyerName": "Sara K",
  "buyerContactEmail": null,
  "buyerContactPhone": null,
  "showroomContactEmail": null,
  "showroomContactPhone": null
}
```

**After** the showroom `PUT /catalogue-quote-requests/100/accept` with
`{ "quotedPrice": 440000, "responseMessage": "AED 440,000 all-in, ready for delivery" }`:
```json
{
  "id": 100,
  "status": "ACCEPTED",
  "responseMessage": "AED 440,000 all-in, ready for delivery",
  "quotedPrice": 440000.00,
  "respondedAt": "2026-09-08T11:30:00",
  "buyerContactEmail": "sara@example.com",
  "buyerContactPhone": "0501112222",
  "showroomContactEmail": "sales@agmc.example.com",
  "showroomContactPhone": "0504445555"
}
```

---

## Error Responses

Errors come back with **HTTP 200**; check `status` and `code`. There are two shapes:

- **Business errors from the services:** `status: "error"`, with the specific message.
- **Errors raised as exceptions:** `status: "failed"`, handled by the global exception handler.

So treat any `status` other than `"success"` as an error.

> **Owner and showroom-type checks** return `code: "401"`, `status: "failed"` with a specific
> message: *"Only the company owner can perform this action"* when the caller doesn't own the
> company, *"This company is not a NEW_CAR_SHOWROOM"* when the company isn't a showroom.

### Offerings

| Scenario | status | code | message |
|---|---|---|---|
| Offering not found | error | 404 | Catalogue offering not found |
| Company not found (create, or inbox by company) | failed | 404 | Company not found |
| Caller isn't the company owner | failed | 401 | Only the company owner can perform this action |
| Company isn't a `NEW_CAR_SHOWROOM` | failed | 401 | This company is not a NEW_CAR_SHOWROOM |
| Invalid offering status value | failed | 400 | Invalid catalogue offering status: `<value>` |
| Missing/invalid field on create **or update** | failed | 400 | Validation failed for one or more fields.: `brand: Brand is required` (one `field: message` per error, joined by `; `) |

Field validation messages:
- `Brand is required`
- `Model is required`
- `Model year is required`
- `Model year is not valid` (if below 1900)
- `Indicative price is required`
- `Indicative price must be greater than zero`
- Vehicle details out of range, for example `horsepower: Horsepower must be between 1 and 2000`,
  `seats: Seats must be between 1 and 60`, `exteriorColours: At most 20 exterior colours`
  (each number field's message names its range from the [Vehicle details](#vehicle-details) table)

Vehicle detail values (`status: "failed"`, `code: "400"`):

| Scenario | message |
|---|---|
| Unknown choice value | Invalid body type: `TRUCK`. Allowed: SEDAN, SUV, HATCHBACK, COUPE, CONVERTIBLE, PICKUP, VAN, WAGON (same pattern for regional spec, condition, fuel type, transmission, drivetrain, stock status) |
| A colour over 50 characters | Exterior colour can be at most 50 characters: `<value>` |
| Unknown feature code | Unknown feature: `<code>` |
| Two options from one radio group | Choose only one of: Leather seats, Fabric seats |
| A Modified feature code | Modified options don't apply to a showroom offering: `<codes>` |

A bad value changes nothing: the whole create/update is refused.

### Browse

All of these return `status: "error"` with `code: "400"`.

| Scenario | message |
|---|---|
| Only one of `minPrice` / `maxPrice` | Both minPrice and maxPrice must be provided together, or neither should be provided |
| A price of zero or less | Price values must be positive numbers |
| `minPrice` greater than `maxPrice` | minPrice (`<min>`) cannot be greater than maxPrice (`<max>`) |
| Only one of `fromYear` / `toYear` | Both fromYear and toYear must be provided together, or neither should be provided |
| `fromYear` greater than `toYear` | fromYear (`<from>`) cannot be greater than toYear (`<to>`) |
| Unknown `sortBy` | Invalid sort field: `<value>`. Valid fields are: [...] |
| `sortDirection` not ASC/DESC | Invalid sort direction: `<value>`. Must be ASC or DESC |
| Unknown `bodyType` / `fuelType` / `transmission` / `regionalSpec` / `stockStatus` | Invalid body type: `<value>`. Allowed: ... (names the filter and lists its values) |

### Quote requests

| Scenario | status | code | message |
|---|---|---|---|
| Quote request not found | error | 404 | Quote request not found |
| Offering not found (create, or inbox by offering) | error | 404 | Catalogue offering not found |
| Quote on an inactive offering | error | 400 | This offering is no longer active |
| Quote on your own showroom | error | 400 | You cannot request a quote on your own showroom |
| Duplicate active (PENDING/ACCEPTED) quote request | error | 400 | You already have an active quote request for this offering |
| Non-showroom accepting/rejecting a quote | error | 403 | Only the showroom can respond to this quote request |
| Accepting/rejecting a quote that isn't PENDING | error | 400 | This quote request has already been responded to |
| Non-buyer cancelling | error | 403 | Only the buyer can cancel this quote request |
| Cancelling a quote that isn't PENDING | error | 400 | Only pending quote requests can be cancelled |
| Non-participant reading a quote | error | 403 | You are not a participant in this quote request |
| Non-owner reading an inbox (`/offering/{id}`, `/company/{id}`) | failed | 401 | Only the company owner can perform this action |
| `offeringId` missing, or a message over 1000 characters | failed | 400 | Validation failed for one or more fields.: `offeringId: Offering id is required` / `message: Message must be at most 1000 characters` |
| `responseMessage` over 1000 characters on accept | failed | 400 | Validation failed for one or more fields.: `responseMessage: Response message must be at most 1000 characters` |

---

## UI Notes

- **Catalogue management** (showroom owner): list `getOfferingsForCompany`, with add/edit
  forms and an ACTIVE/INACTIVE/ARCHIVED toggle. Photo upload is the same
  `POST /mediafiles/upload` flow used elsewhere.
- **Browse page** (any user): `browseOfferings` with brand/model/price/year filters; render as
  a paginated grid. Each card links to the offering detail page. Price and year filters are
  range pickers: send both ends or neither (fill the open end with a sensible bound).
- **Edit offering form**: pre-fill every field from the offering and send the whole form back.
  Only send `imageIds` when the photos were changed. Group the vehicle details in sections
  (Body, Engine & performance, Colours, Features, Availability); show `electricRangeKm` /
  `batteryKwh` only for ELECTRIC / PLUG_IN_HYBRID, and `deliveryWeeks` for ARRIVING_SOON / ON_ORDER.
- **Browse filters**: chips for body type, fuel, transmission, GCC spec and "In stock".
  Cards can show `bodyType` · `fuelType` · `horsepower` hp and a stock badge.
- **Offering detail** (any user): specs + photos + `companyName` and `companyAddress` (the
  showroom's address, so buyers know where to visit; `null` if the showroom has none); a "Request a quote" button
  for signed-in users who don't own the showroom. Disable it if `getMyQuotes` already shows a
  `PENDING`/`ACCEPTED` request on this offering.
- **Showroom inbox**: `getQuotesForCompany` — one list, filter by status; accept opens a small
  form for `quotedPrice` + `responseMessage`.
- **Buyer's "My enquiries"**: `getMyQuotes`; once `ACCEPTED`, surface `showroomContact*` and the
  `quotedPrice` prominently.
