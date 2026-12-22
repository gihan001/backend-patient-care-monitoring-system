# PCMS Backend – Postman Testing Guide

This guide walks you through testing the basic PCMS backend API step by step using Postman.

## 1. Setup

1. Set your MongoDB Atlas connection string:
   ```powershell
   $env:MONGODB_URI="mongodb+srv://<user>:<pass>@<cluster>/<database>"
   ```
2. Start the backend:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
   The API starts on `http://localhost:8080/api/v1`.
3. Import these two files into Postman:
   - `postman/PCMS-Backend.postman_collection.json`
   - `postman/PCMS-Local.postman_environment.json`
4. Select **PCMS Local** as the active environment (top-right dropdown in Postman).

## 2. First Admin Account

Because public registration is disabled, seed your first `ADMIN` user directly in MongoDB Atlas (`users` collection) with a BCrypt-hashed password:
- `username`: `"admin"`
- `email`: `"admin@pcms.local"`
- `passwordHash`: a BCrypt hash (never plain text!)
- `fullName`: `"System Admin"`
- `role`: `"ADMIN"`
- `status`: `"ACTIVE"`

## 3. Recommended Testing Flow

Run the requests in order — the collection scripts automatically save tokens and IDs into your environment variables!

### Step A – ADMIN (User Management)
1. **1. Auth → Login as ADMIN** (`200 OK`) → saves `adminToken`.
2. **2. Users → Create DOCTOR** (`201 Created`) → saves `doctorUserId`.
3. **2. Users → Create NURSE** (`201 Created`) → saves `nurseUserId`.
4. **2. Users → List Users / Get / Update** (`200 OK`). Verify `passwordHash` is never returned.
5. Negative check: Call `GET {{baseUrl}}/patients` with `adminToken` → expect `403 Forbidden`.

### Step B – DOCTOR (Patient, Admission & Assignment)
1. **1. Auth → Login as DOCTOR** (`200 OK`) → saves `doctorToken`.
2. **3. Patients → Register Patient** (`201 Created`) → saves `patientId` (MongoDB document ID). Response also shows generated `patientId` like `PAT-1A2B3C4D`.
3. **3. Patients → List / Search / Get / Update** (`200 OK`).
4. **4. Admissions → Admit Patient** (`201 Created`) → saves `visitId`. The admitting doctor is automatically assigned to this admission.
5. Negative check: Admit the same patient again → expect `409 Conflict`.
6. **5. Assignments → Assign NURSE to Admission** (`201 Created`) → saves `assignmentId`.
7. Negative check: Assign the same nurse again → expect `409 Conflict`.
8. Negative check: Call `GET {{baseUrl}}/users` with `doctorToken` → expect `403 Forbidden`.

### Step C – NURSE (Manual Vital Signs)
1. **1. Auth → Login as NURSE** (`200 OK`) → saves `nurseToken`.
2. **6. Vital Signs → Record Heart Rate** (`201 Created`) → saves `vitalSignId`.
3. **6. Vital Signs → Record Blood Pressure** (`201 Created`).
4. Try the other 3 types using `POST {{baseUrl}}/vitals`:
   - `TEMPERATURE`: `{ "patientId": "{{patientId}}", "visitId": "{{visitId}}", "type": "TEMPERATURE", "value": 36.8 }`
   - `OXYGEN_SATURATION`: `{ "patientId": "{{patientId}}", "visitId": "{{visitId}}", "type": "OXYGEN_SATURATION", "value": 98 }`
   - `RESPIRATORY_RATE`: `{ "patientId": "{{patientId}}", "visitId": "{{visitId}}", "type": "RESPIRATORY_RATE", "value": 16 }`
5. **6. Vital Signs → Get Vital Sign By ID / History / Latest** (`200 OK`).
6. Date filter example: `GET {{baseUrl}}/vitals/patient/{{patientId}}?from=2026-01-01T00:00:00Z&to=2026-12-31T23:59:59Z`
7. Negative check: Try to admit a patient or create an assignment as `NURSE` → expect `403 Forbidden`.

### Step D – Discharge & Deactivation
1. As `DOCTOR`, run **4. Admissions → Discharge Patient** (`200 OK`).
2. As `NURSE`, try recording a vital sign for the discharged `visitId` → expect `409 Conflict`.
3. As `DOCTOR`, run **3. Patients → Deactivate Patient** (`200 OK`).
4. As `ADMIN`, run **2. Users → Deactivate User** (`200 OK`), then try logging in as that nurse → expect `403 Forbidden`.

## 4. Environment Variables

| Variable | Description |
|---|---|
| `baseUrl` | `http://localhost:8080/api/v1` |
| `adminToken` | JWT for ADMIN |
| `doctorToken` | JWT for DOCTOR |
| `nurseToken` | JWT for NURSE |
| `doctorUserId` | MongoDB ID of created doctor |
| `nurseUserId` | MongoDB ID of created nurse |
| `patientId` | MongoDB ID of registered patient |
| `visitId` | MongoDB ID of active admission |
| `assignmentId` | MongoDB ID of nurse assignment |
| `vitalSignId` | MongoDB ID of recorded vital sign |
