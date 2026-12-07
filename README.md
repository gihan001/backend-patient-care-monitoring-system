# Patient Care Monitoring System (PCMS) – Backend

**A RESTful backend application for managing patient information, monitoring manually recorded vital signs, and supporting clinical care workflows in small hospitals and clinics.**

---

## 1. Project Overview

The **Patient Care Monitoring System (PCMS)** is a web-based healthcare management application designed to support small hospitals and clinics.

This repository contains the backend application, responsible for business logic, REST API development, authentication, authorisation, data validation, and database operations.

The backend communicates with the separately maintained React frontend through RESTful APIs and stores application data in MongoDB Atlas.

### Main User Roles

| Role | Responsibilities |
|---|---|
| Administrator | Manage user accounts, roles, and system activities |
| Doctor | Manage patients, review health records, record vital signs, and manage clinical care |
| Nurse | Manage assigned patients, record vital signs, and maintain care records |

### Main System Features

- User authentication and role-based access control.
- Patient registration and management.
- Manual vital-sign recording.
- Patient health history and vital-sign trends.
- Monitoring alerts based on configured thresholds.
- Clinical care notes and task management.
- System activity logging.

**Important:** Vital signs are entered manually by authorised doctors and nurses. The system does not use IoT devices or automatic sensor monitoring.

---

## 2. System Architecture

PCMS uses a three-layer application architecture consisting of the frontend, backend, and database.

```mermaid
flowchart TB
    U["Administrator / Doctor / Nurse"]

    subgraph FRONTEND["Frontend Repository"]
        R["React + TypeScript"]
        A["Axios API Services"]
        R --> A
    end

    subgraph BACKEND["Backend Repository"]
        C["REST Controllers"]
        S["Service Layer"]
        RP["Repository Layer"]
        C --> S --> RP
    end

    DB[("MongoDB Atlas")]

    U --> R
    A <-->|"REST API / JSON / JWT"| C
    RP <--> DB
```

### Communication Flow

1. A user performs an action through the React frontend.
2. Axios sends an HTTP request to the backend.
3. Spring Boot receives the request through a REST controller.
4. The service layer processes the business logic.
5. The repository layer communicates with MongoDB.
6. The backend returns a JSON response.
7. The frontend displays the result.

### Architectural Principles

- Separation of concerns.
- Feature-based package organisation.
- Layered application design.
- RESTful API communication.
- Centralised configuration.
- Secure handling of application credentials.
- Maintainable and testable code.

---

## 3. Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Backend programming language |
| Spring Boot | Backend application framework |
| Spring Web | REST API development |
| Spring Security | Authentication and authorisation |
| JWT | Token-based authentication |
| Spring Data MongoDB | Database integration |
| MongoDB Atlas | Cloud-hosted database |
| Maven | Dependency and build management |
| JUnit 5 | Automated testing |

The frontend uses a separate technology stack:

- React
- TypeScript
- HTML
- CSS
- Bootstrap
- Axios

---

## 4. Repository Structure

The frontend and backend are maintained in separate GitHub repositories.

### Backend Repository

**Repository:** `backend-patient-care-monitoring-system`

**GitHub:**  
https://github.com/gihan001/backend-patient-care-monitoring-system

### Agreed Backend Folder Structure

```text
PCMS-Backend/
│
├── .mvn/
│   └── wrapper/
│       └── maven-wrapper.properties
│
├── src/
│   │
│   ├── main/
│   │   │
│   │   ├── java/
│   │   │   └── com/
│   │   │       └── pcms/
│   │   │           │
│   │   │           ├── config/
│   │   │           │
│   │   │           ├── security/
│   │   │           │
│   │   │           ├── auth/
│   │   │           │
│   │   │           ├── user/
│   │   │           │
│   │   │           ├── patient/
│   │   │           │
│   │   │           ├── vital/
│   │   │           │
│   │   │           ├── alert/
│   │   │           │
│   │   │           ├── care/
│   │   │           │
│   │   │           ├── audit/
│   │   │           │
│   │   │           └── common/
│   │   │
│   │   └── resources/
│   │       └── application.properties
│   │
│   └── test/
│       └── java/
│           └── com/
│               └── pcms/
│
├── .gitignore
├── mvnw
├── mvnw.cmd
├── pom.xml
└── README.md
```

### Package Responsibilities

| Package | Responsibility |
|---|---|
| `config` | Application configuration |
| `security` | Spring Security, JWT validation and access control |
| `auth` | Login and authentication workflows |
| `user` | User accounts and role management |
| `patient` | Patient profiles and admission management |
| `vital` | Manual vital-sign recording and history |
| `alert` | Monitoring alerts and thresholds |
| `care` | Care notes and care tasks |
| `audit` | Activity logging |
| `common` | Shared exceptions, utilities and common components |

### Internal Feature Structure

Each feature can contain its own technical layers.

Example:

```text
patient/
│
├── controller/
│   └── PatientController.java
│
├── service/
│   └── PatientService.java
│
├── repository/
│   └── PatientRepository.java
│
├── model/
│   └── Patient.java
│
└── dto/
    ├── PatientRequest.java
    └── PatientResponse.java
```

**Note:** This is the agreed target structure. Additional packages and classes will be introduced as the corresponding features are developed.

---

## 5. Prerequisites

Before setting up the backend, install the following:

| Software | Requirement |
|---|---|
| Java JDK | 21 or compatible project-configured version |
| Git | Latest stable version |
| Visual Studio Code | Recommended IDE |
| MongoDB Atlas | Database account and cluster |
| Maven | Maven Wrapper is included in the repository |

Verify your Java installation:

```powershell
java -version
```

Verify Git:

```powershell
git --version
```

The repository includes Maven Wrapper scripts, so a separate Maven installation is not required for normal project builds.

---

## 6. Getting Started

Follow these steps to run the backend locally.

### Step 1 – Clone the Repository

```bash
git clone https://github.com/gihan001/backend-patient-care-monitoring-system.git
```

### Step 2 – Navigate to the Project

```bash
cd backend-patient-care-monitoring-system
```

### Step 3 – Open the Project

Open the cloned project using Visual Studio Code or your preferred Java IDE.

### Step 4 – Configure Environment Variables

The backend requires a MongoDB Atlas connection string.

Create or obtain your MongoDB Atlas connection string.

It generally follows this format:

```text
mongodb+srv://<username>:<password>@<cluster-address>/<database-name>
```

Do not commit your actual database credentials to GitHub.

#### Windows PowerShell

Set the environment variable for the current terminal session:

```powershell
$env:MONGODB_URI="mongodb+srv://<username>:<password>@<cluster-address>/<database-name>"
```

Verify that it is configured:

```powershell
$env:MONGODB_URI -match '^mongodb(\+srv)?://'
```

Expected result:

```text
True
```

**Important:** Replace the placeholders with your actual MongoDB Atlas connection details. Use a dedicated database user with appropriate permissions.

### Step 5 – Application Configuration

The backend uses:

**File:** `src/main/resources/application.properties`

```properties
spring.application.name=pcms-backend

spring.mongodb.uri=${MONGODB_URI}
```

The connection string is obtained from the environment variable rather than being stored directly in the source code.

### Step 6 – Run the Backend

For Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

For Linux or macOS:

```bash
./mvnw spring-boot:run
```

The application should start using the configured Spring Boot port.

The default Spring Boot port is `8080`, unless overridden by application configuration.

---

## 7. Running Tests

Automated tests help verify application functionality and prevent regressions.

### Run All Tests

Windows:

```powershell
.\mvnw.cmd test
```

Linux or macOS:

```bash
./mvnw test
```

### Build the Project

Windows:

```powershell
.\mvnw.cmd clean package
```

Linux or macOS:

```bash
./mvnw clean package
```

A successful build should display:

```text
BUILD SUCCESS
```

### Testing Guidelines

Tests should cover:

- Application context loading.
- Service-layer business logic.
- Repository operations.
- REST API responses.
- Request validation.
- Authentication and authorisation.
- Role-based access control.

Database-dependent tests should use an explicitly configured test database or an appropriate test environment. They should not accidentally depend on a developer's personal production credentials.

---

## 8. REST API Design

The backend exposes RESTful endpoints for communication with the frontend.

### API Base URL

Local development:

```text
http://localhost:8080/api/v1
```

### API Design Conventions

| HTTP Method | Purpose |
|---|---|
| GET | Retrieve information |
| POST | Create a new resource |
| PUT | Replace or update a resource |
| PATCH | Partially update a resource |
| DELETE | Delete a resource |

### Planned API Modules

| Module | Example Endpoint |
|---|---|
| Authentication | `/api/v1/auth/login` |
| Users | `/api/v1/users` |
| Patients | `/api/v1/patients` |
| Vital Signs | `/api/v1/vitals` |
| Alerts | `/api/v1/alerts` |
| Care Notes | `/api/v1/care-notes` |
| Care Tasks | `/api/v1/care-tasks` |
| Activity Logs | `/api/v1/audit-logs` |

These are proposed API routes for system development, not a claim that all endpoints are already implemented.

### API Communication

- Request and response format: JSON.
- Authentication mechanism: JWT.
- API version prefix: `/api/v1`.
- Frontend HTTP client: Axios.
- Backend API framework: Spring Web.

All protected endpoints must enforce permissions on the backend.

---

## 9. Authentication and Security

PCMS uses Spring Security and JWT-based authentication.

The intended authentication workflow is:

1. A user submits login credentials.
2. The backend validates the credentials.
3. The backend issues a JWT after successful authentication.
4. The frontend uses the token when accessing protected endpoints.
5. Spring Security validates the token.
6. The backend checks the user's role and permissions.

### Security Principles

- Passwords must be stored using a secure password-hashing algorithm.
- JWT signing secrets must remain private.
- Database credentials must never be committed to GitHub.
- Protected endpoints must enforce backend authorisation.
- Input validation must be performed on the backend.
- Sensitive patient information must be protected against unauthorised access.

Security configuration and authentication functionality will be implemented as part of the backend development process.

---

## 10. Database Design

MongoDB Atlas is the primary database for PCMS.

The backend uses Spring Data MongoDB to perform database operations.

### Planned Main Collections

| Collection | Purpose |
|---|---|
| `users` | Staff accounts and roles |
| `patients` | Patient profiles |
| `admissions` | Patient admission information |
| `vitals` | Manually recorded vital signs |
| `alerts` | Monitoring alerts |
| `care_notes` | Clinical care notes |
| `care_tasks` | Care-related tasks |
| `audit_logs` | System activity records |

The final collection design and document relationships will be established during database modelling.

---

## 11. GitHub Collaboration Workflow

The backend repository follows a feature-branch development workflow.

### Branch Structure

```text
main
  |
  └── develop
        |
        ├── feature/authentication
        ├── feature/patient-management
        ├── feature/vital-signs
        ├── feature/alerts
        └── feature/care-management
```

### Development Process

1. Switch to the latest `develop` branch.
2. Pull the latest changes.
3. Create a feature branch.
4. Implement the assigned functionality.
5. Run relevant tests.
6. Commit changes using meaningful messages.
7. Push the feature branch to GitHub.
8. Create a Pull Request targeting `develop`.
9. Request a code review.
10. Merge approved changes.

### Example Commands

```bash
git switch develop
git pull origin develop

git switch -c feature/patient-management
```

After implementation:

```bash
git add .
git commit -m "Implement patient management"
git push -u origin feature/patient-management
```

Create a Pull Request on GitHub after pushing.

**Important:** Frontend and backend branches are maintained independently because they belong to separate GitHub repositories.

---

## 12. Development Guidelines

All contributors should follow these guidelines.

### Code Organisation

- Follow the agreed package-by-feature structure.
- Use meaningful class, method and variable names.
- Keep controllers focused on HTTP request handling.
- Keep business rules in the service layer.
- Use repositories for database operations.
- Use DTOs to control API request and response data.

### Database

- Use MongoDB as the primary database.
- Use Spring Data MongoDB for database integration.
- Validate incoming data before saving it.
- Avoid exposing internal database objects unnecessarily.

### Security

- Never commit passwords or private credentials.
- Enforce authentication and authorisation on the backend.
- Apply appropriate access permissions for administrators, doctors and nurses.

### Collaboration

- Work on feature branches.
- Use meaningful commit messages.
- Create Pull Requests for shared development.
- Review teammates' code.
- Test integrations before merging.

---

## 13. Project Development Status

PCMS is under active development.

The initial backend foundation has been established, including:

- Spring Boot project setup.
- Maven Wrapper configuration.
- MongoDB Atlas cluster setup.
- MongoDB connection configuration.
- Environment-based database credentials.
- Successful MongoDB Atlas connectivity test.
- GitHub feature-branch workflow.
- MongoDB configuration Pull Request merged into `develop`.

Further development will cover:

- Authentication and JWT security.
- User and role management.
- Patient management.
- Manual vital-sign recording.
- Patient health history.
- Monitoring alerts.
- Care notes and tasks.
- Activity logging.
- Frontend-backend integration.
- Automated testing.

Features listed as future development work should not be considered implemented until their functionality has been developed and tested.

---

## 14. Contributing

Contributions from all three PCMS team members are welcome.

Before contributing:

1. Understand the agreed project architecture.
2. Check the latest `develop` branch.
3. Create a feature branch.
4. Follow the coding and security guidelines.
5. Test your changes.
6. Submit a Pull Request.

All significant architectural changes should be discussed and agreed upon by the development team.

---

## 15. Project Information

| Item | Details |
|---|---|
| Project Name | Patient Care Monitoring System |
| Abbreviation | PCMS |
| Repository | Backend |
| Architecture | Feature-based with internal layers |
| Programming Language | Java |
| Framework | Spring Boot |
| Database | MongoDB Atlas |
| Database Integration | Spring Data MongoDB |
| API Architecture | REST |
| Authentication | JWT |
| Build Tool | Maven |
| Frontend Integration | React + TypeScript |
| Development Workflow | GitHub Feature Branches and Pull Requests |

---

**Patient Care Monitoring System (PCMS)**

*Developed as a collaborative software engineering project by a team of three university students.*

