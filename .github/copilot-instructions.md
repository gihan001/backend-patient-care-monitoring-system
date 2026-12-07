# GitHub Copilot Instructions — PCMS Backend (`pcms-backend`)

## 1. Project & Stack Context
You are assisting with the backend of the **Patient Care Monitoring System (PCMS)** designed for small hospitals and clinics (inpatient focus in MVP).
- **Language & Runtime:** Java 21 (Eclipse Adoptium Temurin / JDK 21)
- **Framework:** Spring Boot 4.1.2 (Spring Web MVC, Spring Security, Spring Data MongoDB, Bean Validation, Lombok)
- **Database:** MongoDB Atlas (10 collections in logical design)
- **API Prefix:** `/api/v1` (JSON payloads)
- **Roles:** `ADMIN`, `DOCTOR`, `NURSE`
- **Build & Packaging:** Maven (`.\mvnw.cmd` / `mvn`), executable JAR

## 2. Package Architecture (`com.pcms.*`)
Follow feature-based organization under `src/main/java/com/pcms`, with internal layers (`controller`, `service`, `repository`, `model`, `dto`) where appropriate:
- `config` — Spring configuration classes (e.g., CORS, MongoDB auditing)
- `security` — Spring Security filter chain, JWT generation/validation, password encoding
- `auth` — Authentication / login flows
- `user` — Staff user accounts, roles, and account status (`ADMIN` management)
- `patient` — Patient profiles, inpatient admissions (`patient_visits`), and staff assignments (`patient_assignments`)
- `vital` — Manual vital sign entries (`vital_signs`) and correction audit history
- `alert` — Dynamic monitoring rules (`monitoring_rules`) and triggered alerts (`alerts`)
- `care` — Care notes (`care_notes`) and care tasks (`care_tasks`)
- `audit` — System activity and change audit logs (`audit_logs`)
- `common` — Shared response wrappers, custom domain exceptions, and `@RestControllerAdvice` global exception handling

## 3. Domain Models & Business Rules (Strict)
- **Users (`users`):** Unique `username` and `email`, BCrypt `passwordHash` (never plain text), `fullName`, `role` (`ADMIN`, `DOCTOR`, `NURSE`), `status` (`ACTIVE`, `INACTIVE`), `createdAt`, `updatedAt`. Inactive users cannot log in.
- **Patients (`patients`):** Unique `patientId`, `fullName`, `dateOfBirth`, `gender`, `contactNumber`, `address`, `emergencyContact`, `status`, `createdAt`, `updatedAt`. Supports multiple historical admissions, at most one active admission at a time, and keeps medical history when deactivated.
- **Inpatient Admissions (`patient_visits`):** Inpatient admissions only (no outpatient visit flow in MVP). Unique `visitId`, `patientId` reference, `admissionDate`, `admissionReason`, `status` (`ADMITTED`, `DISCHARGED`), `dischargeDate`, timestamps. Enforce **at most one `ADMITTED` record per patient** both in service validation and via a MongoDB partial unique index (`{ patientId: 1 }` with `partialFilterExpression: { status: "ADMITTED" }`). Discharged admissions retain history and must not accept ordinary new clinical records.
- **Staff Assignments (`patient_assignments`):** References `patientId`, `visitId`, `userId` (`DOCTOR` or `NURSE`), `assignedBy` (`DOCTOR`), `assignedAt`, `status` (`ACTIVE`, `INACTIVE`). Only `DOCTOR` users can create assignments; match patient with the referenced visit; prevent duplicate active assignments for the same user and admission; preserve inactive assignments for history.
- **Vital Signs (`vital_signs`):** References `patientId`, `visitId`, `recordedBy`, `type` (`HEART_RATE`, `TEMPERATURE`, `BLOOD_PRESSURE` `{ systolic, diastolic }`, `OXYGEN_SATURATION`, `RESPIRATORY_RATE`), `value`, `unit`, `measuredAt`, `recordedAt`, `status` (`VALID`, `VOIDED`), `updatedAt`. Corrections update the existing record in place (do not create separate corrected vital documents) and record structured before/after values, actor ID, reason, and timestamp in `audit_logs` (`VITAL_SIGN_UPDATED`).
- **Monitoring Rules (`monitoring_rules`):** Configurable by `ADMIN` only. Fields include `ruleName`, `vitalSignType`, `measurementField` (e.g., `systolic` or `diastolic` when applicable), `operator` (`GREATER_THAN`, `GREATER_THAN_OR_EQUAL`, `LESS_THAN`, `LESS_THAN_OR_EQUAL`), `thresholdValue`, `unit`, `severity` (`LOW`, `MEDIUM`, `HIGH`), `status` (`ACTIVE`, `INACTIVE`), `createdBy`, `updatedBy`, timestamps.
- **Alerts (`alerts`):** Triggered when vital measurements match active rules. References `patientId`, `visitId`, `vitalSignId`, `monitoringRuleId`, `acknowledgedBy`, plus `type`, `recordedValue`, snapshot `thresholdValue` and `severity` at creation time, `message`, `status` (`UNREVIEWED`, `ACKNOWLEDGED`), `createdAt`, `acknowledgedAt`. Keep acknowledged alerts in history.
- **Care Notes (`care_notes`):** References `patientId`, `visitId`, `authorId`, `noteType` (`CLINICAL`, `NURSING`), `content`, `createdAt`, `updatedAt`. Verify author authorization/admission access and avoid silent overwrites of historical clinical notes.
- **Care Tasks (`care_tasks`):** References `patientId`, `visitId`, `createdBy` (`DOCTOR`), `assignedTo` (`DOCTOR` or `NURSE`), `title`, `description`, `status` (`PENDING`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`), `dueAt`, `completedAt`, timestamps. Only active `DOCTOR` users can create tasks; assigned staff update status; `COMPLETED` tasks must set `completedAt`; cancelled tasks remain in history.
- **Audit Logs (`audit_logs`):** Stores `userId`, `action`, `entityType`, `entityId`, `description`, `beforeData`, `afterData`, `reason`, `outcome`, `createdAt`. Never store passwords, JWT tokens, or unnecessary sensitive clinical data; do not expose normal endpoints to edit or delete audit logs.

## 4. Security, Configuration & Validation Rules
- Enforce authentication and role/assignment checks on the backend—never rely solely on frontend UI restrictions.
- Validate MongoDB references and entity relationships explicitly in the service layer (MongoDB does not enforce relational foreign keys automatically).
- Use Bean Validation (`jakarta.validation`) on request DTOs and return consistent error payloads via `@RestControllerAdvice`.
- Read sensitive configuration such as `MONGODB_URI` from environment variables (`spring.mongodb.uri=${MONGODB_URI}` in `application.properties`). Never hardcode or commit credentials, connection strings, or JWT secrets.

## 5. Coding & Git Workflow Standards
- Keep changes tightly scoped to the requested task or feature; avoid unrelated edits or unrequested refactors.
- Prefer clear, explicit types, small cohesive methods, and clean error handling over clever shortcuts.
- Develop on feature branches created from `develop` (`feature/<name>`), open Pull Requests targeting `develop`, and keep `main` for stable releases.
- Run `.\mvnw.cmd -DskipTests compile` (or `.\mvnw.cmd -DskipTests package`) to verify builds after changes.
```