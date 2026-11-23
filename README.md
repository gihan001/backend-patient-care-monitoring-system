
## Project Folder Structure

The backend follows a package-by-feature architecture using Java and Spring Boot.

```text
PCMS-Backend/
│
├── src/
│   │
│   ├── main/
│   │   │
│   │   ├── java/com/pcms/
│   │   │   │
│   │   │   ├── config/
│   │   │   ├── security/
│   │   │   ├── auth/
│   │   │   ├── user/
│   │   │   ├── patient/
│   │   │   ├── vital/
│   │   │   ├── alert/
│   │   │   ├── care/
│   │   │   ├── audit/
│   │   │   └── common/
│   │   │
│   │   └── resources/
│   │       └── application.properties
│   │
│   └── test/
│       └── java/com/pcms/
│
├── .mvn/
├── mvnw
├── mvnw.cmd
├── pom.xml
├── .gitignore
└── README.md
```

### Main Package Responsibilities

| Package | Responsibility |
|---|---|
| config | Application configuration |
| security | Authentication and security |
| auth | Login functionality |
| user | Staff account management |
| patient | Patient management |
| vital | Vital signs management |
| alert | Monitoring alerts |
| care | Care notes and tasks |
| audit | Activity logs |
| common | Shared classes |
