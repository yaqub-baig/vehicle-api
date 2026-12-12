# Car Lift (Carpool) Ratings — Frontend Guide

People who shared a ride can rate each other:

- the **passenger** (owner of the `SEEKER` listing) rates the **driver** (owner of the `OFFER` listing)
- the **driver** rates the **passenger**

A rating is **1–5 stars** with an optional **comment** of up to 500 characters. Each person rates **once per connection** and can edit it later. That one rating covers every trip of a DAILY, WEEKLY or MONTHLY ride.

Ratings show on **listing cards** as the poster's average and count.

All endpoints need the `X-Auto-Adda-Id` header and return the usual `GenericResponse`. Errors come back as HTTP 200 with `status: "error"`, so check `code`.

---

## When can someone rate?

Rating opens once the ride has actually happened:

1. The connection was **accepted**.
2. The **first trip after acceptance** has passed. The server records it on accept: it's the offer's `travelDateTime` at that moment.

A connection the passenger **cancelled after riding**, for example a daily commuter who stopped after two weeks, can still be rated. One cancelled before the first trip can't. PENDING, REJECTED and EXPIRED connections can't be rated.

Don't work this out on the client. Ask the server with `GET /carpool-connections/{id}/rating`.

---

## Endpoints

### GET `/carpool-connections/{id}/rating`: should I show "Rate your ride"?

```json
{
  "status": "success",
  "code": "200",
  "body": {
    "connectionId": 12,
    "canRate": true,
    "reason": null,
    "ratedUserId": 4,
    "ratedRole": "DRIVER",
    "myRating": null
  }
}
```

| field | meaning |
|---|---|
| `canRate` | `true` once the ride has happened |
| `reason` | why `canRate` is false, ready to show, e.g. "You can rate after the first trip on 13 Dec 2026, 08:00" |
| `ratedUserId` / `ratedRole` | who the caller rates: `DRIVER` or `PASSENGER` |
| `myRating` | the caller's rating if they already gave one, otherwise `null` |

**What to show:**

| state | UI |
|---|---|
| `canRate` and `myRating == null` | "Rate your ride" button that opens the POST form |
| `myRating != null` | the stars they gave, plus an "Edit" button that opens the PUT form, prefilled |
| `!canRate` | hide the button, or show it disabled with `reason` as a hint |

A good time to call it is when the user opens an ACCEPTED connection, or after a trip time has passed on one in `my-connections`.

### POST `/carpool-connections/{id}/rating`: rate

```json
{ "rating": 5, "comment": "On time and a smooth drive" }
```

Returns `code: "201"` with the saved rating:

```json
{
  "id": 31,
  "connectionId": 12,
  "listingId": 9,
  "raterUserId": 7,
  "ratedUserId": 4,
  "ratedRole": "DRIVER",
  "rating": 5,
  "comment": "On time and a smooth drive",
  "createdAt": "2026-12-12T10:02:11",
  "updatedAt": "2026-12-12T10:02:11"
}
```

The rated person gets a web push, "{name} rated your ride ★5", if their preferences allow service updates.

### PUT `/carpool-connections/{id}/rating`: edit my rating

The body is the same as POST. Returns `code: "200"` with the updated rating. An empty or blank `comment` clears the comment. Editing doesn't send a notification.

### Errors

| code | when | message |
|---|---|---|
| 404 | the connection doesn't exist | Carpool connection request not found |
| 403 | the caller isn't one of the two people | Only people on this ride can rate it |
| 400 | not accepted, or cancelled before the first trip | You can rate only after sharing a ride |
| 400 | the first trip hasn't happened yet | You can rate after the first trip on {date} |
| 400 | `rating` missing or not 1–5 | Rating must be a whole number from 1 to 5 |
| 400 | `comment` over 500 characters | Comment can be at most 500 characters |
| 400 | POST when the caller already rated | You already rated this ride — edit your rating instead |
| 404 | PUT before any rating exists | You haven't rated this ride yet |

---

## Ratings on listing cards

Every carpool listing response (browse, matches, my-listings, get by id, and the listings inside connection responses) now includes:

| field | type | meaning |
|---|---|---|
| `posterRating` | number or `null` | average stars, one decimal place. `null` when there are no ratings yet |
| `posterRatingCount` | number | how many ratings it's based on. `0` when there are none |

The rating matches the listing's role:
- **OFFER** cards show the poster's rating **as a driver**
- **SEEKER** cards show the poster's rating **as a passenger**

**Display:** "★ 4.7 (23)" when `posterRatingCount > 0`, and "New" when it's `0`.

```json
{
  "id": 9,
  "userId": 4,
  "posterName": "Mohd Yaseen",
  "posterRating": 4.7,
  "posterRatingCount": 23,
  "type": "OFFER"
}
```

---

## Not included yet
- a public profile page listing all the reviews someone received
- ratings inside connection responses (use the GET above)
- quick tags (Punctual, Safe driver…)
- replies to ratings, reporting or hiding a review
