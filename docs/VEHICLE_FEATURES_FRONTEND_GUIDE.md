# Vehicle features: frontend guide

A vehicle can carry four optional checklists:

- **Interior**: seats, comfort, infotainment
- **Exterior**: roof, wheels, lights, mirrors
- **Features**: safety, driver assistance, convenience
- **Modified**: aftermarket changes

The **Modified** section also has an optional free-text field, `modificationNotes`.

Everything here is optional. Existing vehicles simply have no features ticked.

All endpoints use the usual `X-Auto-Adda-Id` header and `GenericResponse` envelope.

---

## 1. Load the checklist

`GET /vehicles/feature-options`

Don't hard-code the options. Draw the form from this response, so new options appear without an app release.

```json
{
  "status": "success",
  "code": "200",
  "body": [
    {
      "section": "INTERIOR",
      "label": "Interior",
      "options": [
        { "code": "LEATHER_SEATS",  "label": "Leather seats",  "group": "SEATS" },
        { "code": "FABRIC_SEATS",   "label": "Fabric seats",   "group": "SEATS" },
        { "code": "ALCANTARA_SEATS","label": "Alcantara seats","group": "SEATS" },
        { "code": "HEATED_SEATS",   "label": "Heated seats",   "group": null }
      ]
    },
    { "section": "EXTERIOR", "label": "Exterior", "options": [ ... ] },
    { "section": "FEATURES", "label": "Features", "options": [ ... ] },
    { "section": "MODIFIED", "label": "Modified", "options": [ ... ] }
  ]
}
```

**How to render each option:**

- **`group` is `null`:** a normal checkbox.
- **`group` is set** (today `SEATS` and `HEADLIGHTS`): the options sharing that group are single-choice. Show them as radio buttons, with a way to clear the choice. The backend refuses two options from the same group.
- **Modified section:** put a multi-line text box for `modificationNotes` under it (max 500 characters).

---

## 2. Save features

Send features on the existing create and update calls:

- `POST /vehicles/add`
- `PUT /vehicles?vehicleId=…`

```json
{
  "features": ["LEATHER_SEATS", "SUNROOF", "REAR_CAMERA", "ECU_TUNE"],
  "modificationNotes": "Stage 1 tune, aftermarket cat-back exhaust"
}
```

**Rules for `features` on update:**

| you send | result |
|---|---|
| no `features` key (or `null`) | the stored features stay as they are |
| `[]` | all features are cleared |
| a list | the stored features are **replaced** by this list |

So always send the **full** list of ticked codes, not just the ones that changed.

`modificationNotes` follows the same rule: leave it out to keep the stored text, and send `""` to clear it.

**Input handling:**

- Codes are case-insensitive.
- Surrounding spaces are trimmed.
- Duplicates are ignored.

**Errors** (HTTP 400, `status: "error"`):

| message | cause |
|---|---|
| `Unknown feature: XYZ` | the code isn't in the checklist |
| `Choose only one of: Leather seats, Fabric seats` | two options from one single-choice group |
| `A vehicle can have at most 100 features` | too many codes |
| `Modification notes can be at most 500 characters` | notes too long |

If a request fails, nothing is saved. Any other fields sent in the same request are not saved either.

---

## 3. Read features

`GET /vehicles/{id}`, `GET /vehicles` and the sale listing responses (`vehicle` object) contain:

```json
"features": {
  "interior": [ { "code": "LEATHER_SEATS", "label": "Leather seats", "group": "SEATS" } ],
  "exterior": [ { "code": "SUNROOF", "label": "Sunroof", "group": null } ],
  "features": [ { "code": "REAR_CAMERA", "label": "Rear camera", "group": null } ],
  "modified": [ { "code": "ECU_TUNE", "label": "ECU tune", "group": null } ]
},
"modificationNotes": "Stage 1 tune, aftermarket cat-back exhaust",
"isModified": true
```

- **The four lists:** always present, `[]` when empty, and in checklist order.
- **`isModified`:** `true` when any Modified option is ticked or notes are present.
- **When editing:** pre-tick the form from the codes in these lists.

### Cards

| card | fields |
|---|---|
| Carpool listing (`vehicleDetails`) | `features`, `isModified` |
| Car rental listing | `vehicleFeatures`, `vehicleIsModified` |

**Suggested card display:**

- Up to 3 highlights, e.g. "Sunroof · Rear camera · Leather seats".
- A **Modified** badge when `isModified` is true.
- The full lists belong on the detail screen.

---

## Option codes (current)

The live list is always `GET /vehicles/feature-options`. This table is for reference.

- **INTERIOR:**
  - Seats, single choice: `LEATHER_SEATS`, `FABRIC_SEATS`, `ALCANTARA_SEATS`
  - `HEATED_SEATS`, `VENTILATED_SEATS`, `POWER_SEATS`, `MEMORY_SEATS`, `MASSAGE_SEATS`, `THIRD_ROW_SEATS`, `FOLDING_REAR_SEATS`
  - `CLIMATE_CONTROL`, `DUAL_ZONE_AC`, `REAR_AC_VENTS`, `AMBIENT_LIGHTING`, `HEATED_STEERING`
  - `TOUCHSCREEN`, `NAVIGATION`, `APPLE_CARPLAY`, `ANDROID_AUTO`, `BLUETOOTH`, `USB_PORTS`, `WIRELESS_CHARGING`, `PREMIUM_SOUND`
  - `HEAD_UP_DISPLAY`, `DIGITAL_CLUSTER`, `REAR_ENTERTAINMENT`, `WINDOW_SUNSHADES`
- **EXTERIOR:**
  - `SUNROOF`, `PANORAMIC_ROOF`, `ROOF_RAILS`, `ALLOY_WHEELS`
  - Headlights, single choice: `LED_HEADLIGHTS`, `XENON_HEADLIGHTS`, `HALOGEN_HEADLIGHTS`
  - `FOG_LIGHTS`, `DRL`, `POWER_MIRRORS`, `FOLDING_MIRRORS`, `TINTED_WINDOWS`, `POWER_TAILGATE`, `TOW_HITCH`, `SIDE_STEPS`, `SPARE_WHEEL`
- **FEATURES:**
  - `ABS`, `AIRBAGS_FRONT`, `AIRBAGS_SIDE`, `AIRBAGS_CURTAIN`
  - `CRUISE_CONTROL`, `ADAPTIVE_CRUISE`, `LANE_ASSIST`, `BLIND_SPOT`, `COLLISION_WARNING`, `AUTO_BRAKING`
  - `PARKING_SENSORS_FRONT`, `PARKING_SENSORS_REAR`, `REAR_CAMERA`, `CAMERA_360`, `SELF_PARKING`
  - `KEYLESS_ENTRY`, `PUSH_START`, `REMOTE_START`, `TPMS`, `HILL_ASSIST`, `ISOFIX`, `AWD_4WD`
- **MODIFIED:**
  - `AFTERMARKET_EXHAUST`, `ECU_TUNE`, `TURBO_SUPERCHARGER`, `AIR_INTAKE`
  - `LOWERED_SUSPENSION`, `LIFTED_SUSPENSION`, `AFTERMARKET_WHEELS`
  - `BODY_KIT`, `SPOILER`, `WRAP_OR_RESPRAY`, `PPF`
  - `AFTERMARKET_LIGHTS`, `AFTERMARKET_AUDIO`, `CUSTOM_INTERIOR`, `WINDOW_TINT_UPGRADE`, `CNG_LPG_CONVERSION`
