# CareDesk HTTP API

Base URL is `http://127.0.0.1:8080/api`. Send JSON with `Content-Type: application/json`. No login is required for this local portfolio demo. Never use real medical information.

| Method | Path | Result |
| --- | --- | --- |
| GET | `/patients` | List patients by name |
| POST | `/patients` | Register a patient |
| GET | `/patients/{id}` | Read a patient record |
| PUT | `/patients/{id}` | Replace patient details |
| DELETE | `/patients/{id}` | Delete an unlinked patient |
| GET | `/doctors` | List doctors by name |
| POST | `/doctors` | Add a doctor |
| GET | `/doctors/{id}` | Read a doctor's profile |
| PUT | `/doctors/{id}` | Replace doctor details |
| DELETE | `/doctors/{id}` | Delete an unlinked doctor |
| GET | `/appointments` | List visits in chronological order |
| POST | `/appointments` | Book a visit |
| GET | `/appointments/{id}` | Read a visit |
| PUT | `/appointments/{id}` | Reschedule, complete, cancel or edit |
| DELETE | `/appointments/{id}` | Permanently delete a visit |

A successful POST returns 201, a Location header, a generated `id` and a `version` in the response. GET and PUT return 200. DELETE returns 204 without a body. Use the IDs from your own database. Lists are JSON arrays.

## Example requests

### POST /patients

```json
{
  "name": "Demo Patient",
  "dob": "2000-02-14",
  "gender": "Prefer not to say",
  "phone": "0000000100",
  "email": "patient.demo@example.org",
  "notes": "Sample record for a demo"
}
```

Patient email and notes are optional. Birth dates must be between 1 January 1900 and today. Use a phone number with 7–15 digits and an optional leading plus sign.

### POST /doctors

```json
{
  "name": "Demo Doctor",
  "specialty": "General Medicine",
  "phone": "0000000102",
  "email": "doctor.demo@example.org"
}
```

A doctor's email is required and must be unique. The server normalises it to lowercase.

### POST /appointments

Replace the example IDs with the values returned from the two create requests.

```json
{
  "patientId": 19,
  "doctorId": 7,
  "startsAt": "2031-10-06T11:00:00",
  "reason": "Routine visit",
  "status": "SCHEDULED"
}
```

Use a local ISO date and time in Asia/Kolkata, without a UTC offset. Acceptable status values are `SCHEDULED`, `COMPLETED` and `CANCELLED`. Appointment responses add `patientName`, `doctorName` and `specialty` for display. Omit these read-only fields and the ID when submitting a request.

### PUT /appointments/{id}

Send all writable fields on PUT. Include the last returned version for stale-update protection. A client that omits the version may overwrite edits it has not seen.

```json
{
  "patientId": 19,
  "doctorId": 7,
  "startsAt": "2031-10-06T11:00:00",
  "reason": "Routine visit",
  "status": "CANCELLED",
  "version": 0
}
```

## Error handling

| HTTP status | Meaning | How to recover |
| --- | --- | --- |
| 400 | Invalid body, status, time or field | Read `detail` and any `fields` errors. Correct the request. |
| 404 | Unknown record or missing patient or doctor | Fetch the list and select a valid ID. |
| 409 | Occupied time, linked record, stale version or duplicate doctor email | Refresh the record, check the message and resolve the conflict. |

### Example conflict response

```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "This doctor is already booked at that time.",
  "instance": "/api/appointments"
}
```

The [Postman collection](CareDesk.postman_collection.json) captures generated IDs so its requests can be run in sequence without editing the example IDs.
