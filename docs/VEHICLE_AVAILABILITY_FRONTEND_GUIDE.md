# Vehicle Availability (Lent / Rented Out) - Frontend Guide

A vehicle can only be in one place at a time. While it is **lent out** (borrowing) or **rented out**
(rental), the person who has it is the only one who can use it, and the owner's listings for it are
paused automatically.

Related guides: [Car Rental](CAR_RENTAL_FRONTEND_GUIDE.md), [Vehicle Borrowing](VEHICLE_BORROWING_FRONTEND_GUIDE.md),
[Car Pooling](CARPOOL_FRONTEND_GUIDE.md).

All errors follow the usual pattern: HTTP 200 with `status: "error"`. Check `code` and show `message`.

---

## 1. When is a vehicle "out"?

| Flow | Out from | Back when |
|---|---|---|
| Borrowing | `APPROVED` (also `ACTIVE`, `TRANSFER_REQUESTED`, `RETURN_INITIATED`) | `RETURNED` or `CANCELLED` |
| Rental | Cycle `AWAITING_START` (request accepted) or `ACTIVE` | Cycle `COMPLETED` or `CANCELLED` |

A `PENDING` borrowing or rental request does **not** make the vehicle out. The owner hasn't agreed yet.

---

## 2. What each person can do while the vehicle is out

| Action | Owner | Current borrower / renter | Anyone else |
|---|---|---|---|
| Carpool listing with this vehicle (`vehicleDetailsId`) | ❌ 400 | ✅ | ❌ 400 |
| Create or reactivate a rental listing | ❌ 400 | ❌ 403 (owner only, as before) | ❌ 403 |
| Accept a rental request (vehicle is lent out) | ❌ 400 | — | — |
| Lend it: request, approve, assign, quick-borrow (vehicle is rented out) | ❌ 400 | ❌ 400 | ❌ 400 |

When the vehicle is **not** out, only the **owner** can put it on a carpool listing. Anyone else gets:

| code | message |
|---|---|
| 403 | You can only offer a carpool with your own vehicle, or one you are currently borrowing or renting |

Carpool listings **without** a `vehicleDetailsId` aren't affected.

### Busy messages

| Situation | code | message |
|---|---|---|
| Vehicle is lent out | 400 | This vehicle is currently lent out. It is unavailable until it is returned. |
| Vehicle is rented out | 400 | This vehicle is currently rented out. It is unavailable until it is returned. |

Show the `message` as is.

---

## 3. Automatic pause and resume of the owner's listings

**When the vehicle goes out**, the owner's listings for it are paused:

- Rental listing: `ACTIVE` → `PAUSED`. This includes the listing that was just rented, which used to stay `ACTIVE`.
- Carpool listings by the owner that use this vehicle: `ACTIVE` → `PAUSED`. `PAUSED` is a **new carpool status**.

Both listing responses have a new field, `pausedReason`, holding the busy message:

```json
{
  "id": 42,
  "status": "PAUSED",
  "pausedReason": "This vehicle is currently lent out. It is unavailable until it is returned.",
  "...": "..."
}
```

**When the vehicle comes back**, those listings resume on their own:

- Rental listing → `ACTIVE`.
- Carpool listing → `ACTIVE`, or `EXPIRED` if its travel time passed in the meantime.
- `pausedReason` goes back to `null`.

A rental listing the owner paused **manually** (`PUT /car-rental-listings/{id}/pause`) has
`pausedReason: null` and is **not** resumed automatically.

### What the owner can do with a paused listing

| Listing | Allowed | Not allowed |
|---|---|---|
| Rental (`PAUSED` with `pausedReason`) | Remove | Reactivate (400, busy message) until the vehicle is back |
| Carpool (`PAUSED`) | Cancel: `PUT /carpool-listings/{id}/cancel` | Edit, complete (400) |

Paused listings don't appear in browse or matching. Pending connection requests on a paused carpool
offer expire on the next expiry sweep.

---

## 4. UI checklist

- **Status labels:** add `PAUSED` to the carpool status constants:
  ```js
  export const CARPOOL_LISTING_STATUS = {
    ACTIVE: 'ACTIVE', COMPLETED: 'COMPLETED', CANCELLED: 'CANCELLED', EXPIRED: 'EXPIRED', PAUSED: 'PAUSED',
  };
  ```
- **My listings (rental and carpool):** when `pausedReason` is set, show it as a banner on the card.
  Hide "Reactivate" / "Edit" and keep "Remove" / "Cancel".
- **Create carpool offer:** in the vehicle picker, offer the user's own vehicles that aren't out, plus the
  vehicle they're currently borrowing or renting. Use `GET /vehicle-borrowings/my-borrowings` and
  `GET /rental-cycles/my-rentals`, filtered to the "out" statuses in section 1.
- **Create rental listing / lend vehicle:** disable the action for a vehicle that's out, and show the
  busy message. The server rejects it anyway, so always show the error `message` too.
- **Borrowing availability badge:** `GET /vehicle-borrowings/vehicle/{vehicleId}/available` now also
  returns `available: false` while the vehicle is rented out.

---

## 5. Example flow

```
Owner lends car to Ali (approve)        → owner's rental listing  ACTIVE → PAUSED ("…lent out…")
                                          owner's carpool offer   ACTIVE → PAUSED
Ali creates a carpool offer with the car → ✅ 201
Owner tries a carpool offer with the car → ❌ 400 "…lent out…"
Owner tries to reactivate rental listing → ❌ 400 "…lent out…"
Ali returns the car (both confirm)      → rental listing PAUSED → ACTIVE, carpool offer → ACTIVE / EXPIRED
```

---

## 6. Known gaps

- The borrower's or renter's own carpool offers with the vehicle stay `ACTIVE` after they return it.
- A company-owned vehicle (no individual owner) can't be put on a carpool listing yet.
- Sale listings don't check availability yet.
