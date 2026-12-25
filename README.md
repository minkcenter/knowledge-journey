# Knowledge Journey

Knowledge Journey is a multi-domain self-learning platform designed as a Modular Monolith backend (Spring Boot + MySQL) paired with a React + Vite frontend.

This repository currently contains **Phase 1: Project Foundation**, **Phase 2: Catalog**, and **Phase 3: Identity & Security**. Other business modules (learning paths, reading progress, bookmarks, notes, and recommendations) remain package placeholders for later phases.

## Project Structure

```text
knowledge-journey/
├── backend/
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/knowledgejourney/
│       │   ├── KnowledgeJourneyApplication.java
│       │   ├── common/                  # Shared API envelope, CORS, security baseline, error handler, health endpoint
│       │   ├── identity/                # Authentication, BCrypt passwords, JWT access/refresh flow, users, roles
│       │   ├── catalog/                 # Domains, topics, genres, resources, books, chapters, files, local storage
│       │   ├── learningpath/            # Placeholder for templates, user paths, modules, prerequisites
│       │   ├── reading/                 # Placeholder for reading progress and bookmarks
│       │   ├── notes/                   # Placeholder for personal notes
│       │   └── recommendation/          # Placeholder for future analytics and recommendations
│       ├── main/resources/
│       │   ├── application.yml          # Shared defaults and environment variable bindings
│       │   ├── application-dev.yml      # Local development overrides
│       │   └── db/migration/            # Flyway SQL migrations (V1 Catalog, V2 seed, V3 Identity)
│       └── test/
│           ├── java/com/knowledgejourney/KnowledgeJourneyApplicationTests.java
│           └── resources/application-test.yml
├── frontend/
│   ├── index.html
│   ├── package.json
│   ├── vite.config.js                   # Dev server on :5173 with /api proxy to :8080
│   ├── .env.example
│   └── src/
│       ├── api/client.js
│       ├── styles/global.css
│       ├── App.jsx                      # Minimal foundation screen with live backend health check
│       └── main.jsx
├── .env.example
├── .gitignore
└── AGENTS.md
```

## Technology Stack (Phase 1)

- **Backend:** Java 25, Spring Boot 4.0.5, Spring Web MVC, Spring Data JPA (Hibernate), Spring Security (stateless baseline), Jakarta Validation, Spring Boot Actuator, Flyway (with `flyway-mysql`), MySQL Connector/J, Springdoc OpenAPI, Lombok.
- **Testing:** JUnit 5, Spring Boot Test, MockMvc, H2 (MySQL compatibility mode for isolated tests).
- **Frontend:** React 19, JavaScript, Vite 6.

JWT (`jjwt`) and file-storage utilities are intentionally deferred until the Identity and Catalog/Reading phases.

## Environment Variables

Copy `.env.example` values into your shell or IDE run configuration. Do not commit real credentials.

| Variable | Default | Purpose |
| --- | --- | --- |
| `DB_URL` | `jdbc:mysql://localhost:3306/knowledge_journey?...` | JDBC URL for MySQL |
| `DB_USERNAME` | *(empty)* | MySQL username |
| `DB_PASSWORD` | *(empty)* | MySQL password |
| `SPRING_PROFILES_ACTIVE` | `dev` | Active Spring profile |
| `SERVER_PORT` | `8080` | Backend HTTP port |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Comma-separated allowed browser origins |
| `STORAGE_LOCAL_ROOT` | `./storage/catalog-files` | Local root directory for Catalog file uploads |
| `STORAGE_MAX_FILE_SIZE_BYTES` | `52428800` | Maximum allowed size per uploaded file (bytes) |
| `STORAGE_MAX_MULTIPART_SIZE` | `50MB` | Spring multipart max file size |
| `STORAGE_MAX_REQUEST_SIZE` | `55MB` | Spring multipart max request size |
| `JWT_SECRET` | *(required, no default)* | HS256 signing key (at least 32 bytes) |
| `JWT_ISSUER` | `knowledge-journey` | Expected JWT `iss` claim |
| `JWT_ACCESS_TTL_SECONDS` | `900` | Access token lifetime (seconds) |
| `JWT_REFRESH_TTL_SECONDS` | `604800` | Refresh token lifetime (seconds) |
| `VITE_API_BASE_URL` | `/api` | Frontend API base URL |

## Running Locally

### 1. Backend (with MySQL)

Ensure MySQL is running and export your credentials before starting the app.

PowerShell:

```powershell
cd backend
$env:DB_URL="jdbc:mysql://localhost:3306/knowledge_journey?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
$env:DB_USERNAME="your_mysql_username"
$env:DB_PASSWORD="your_mysql_password"
$env:SPRING_PROFILES_ACTIVE="dev"
mvn spring-boot:run
```

If Maven is not on your `PATH`, run it from IntelliJ's built-in Maven or a cached Maven binary.

### 2. Backend Tests (isolated H2, no MySQL credentials required)

```powershell
cd backend
mvn test
```

### 3. Frontend

```powershell
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173` and click **Check /api/health** to verify frontend-to-backend communication.

To build the production bundle:

```powershell
cd frontend
npm run build
```

## Phase 1 Verification Endpoints

| Method | Path | Access | Description |
| --- | --- | --- | --- |
| `GET` | `/api/health` | Public | Application readiness check returning service name, status, and phase |
| `GET` | `/actuator/health` | Public | Spring Boot Actuator health endpoint |
| `GET` | `/actuator/info` | Public | Spring Boot Actuator info endpoint |
| `GET` | `/swagger-ui.html` | Public | OpenAPI interactive documentation |

## Phase 2 Catalog API Endpoints

Catalog `GET` endpoints are public; write operations (`POST`, `PUT`, `DELETE`) require `ROLE_ADMIN`.

| Resource | Endpoints |
| --- | --- |
| Domains | `GET /api/domains`, `GET /api/domains/{id}`, `POST /api/domains`, `PUT /api/domains/{id}`, `DELETE /api/domains/{id}` |
| Topics | `GET /api/topics?domainId=`, `GET /api/topics/{id}`, `POST /api/topics`, `PUT /api/topics/{id}`, `DELETE /api/topics/{id}` |
| Genres | `GET /api/genres`, `GET /api/genres/{id}`, `POST /api/genres`, `PUT /api/genres/{id}`, `DELETE /api/genres/{id}` |
| Resources | `GET /api/resources`, `GET /api/resources/{id}`, `POST /api/resources`, `PUT /api/resources/{id}`, `DELETE /api/resources/{id}` |
| Chapters | `GET /api/resources/{resourceId}/chapters`, `POST`, `PUT /{chapterId}`, `DELETE /{chapterId}` |
| Files | `GET /api/resources/{resourceId}/files`, `POST` (multipart `kind` + `file`), `GET /{fileId}/download`, `DELETE /{fileId}` |

`GET /api/resources` supports pagination, sorting, and filtering via `keyword`, `domainId`, `topicId`, `genreId`, `resourceKind`, `difficulty`, and `publishStatus`.

## Phase 3 Identity & Security API Endpoints

| Method | Path | Access | Description |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | Public | Register a new learner account (always assigned `ROLE_USER`) |
| `POST` | `/api/auth/login` | Public | Authenticate with email/password and receive access + refresh tokens |
| `POST` | `/api/auth/refresh` | Public | Rotate refresh token and issue a fresh token pair |
| `POST` | `/api/auth/logout` | Public | Revoke a refresh token (idempotent) |
| `GET` | `/api/users/me` | Authenticated | Fetch the caller's profile |
| `PUT` | `/api/users/me` | Authenticated | Update the caller's display name |
| `PUT` | `/api/users/me/password` | Authenticated | Change password and revoke all active refresh tokens |
| `GET` | `/api/admin/users` | `ROLE_ADMIN` | Paginated list of user accounts (without password hashes) |

### Security Notes

- Passwords are hashed with BCrypt; refresh tokens are stored as SHA-256 hashes only.
- `JWT_SECRET` must be supplied via environment variable (minimum 32 bytes for HS256). There is no hardcoded secret fallback.
- No default admin credentials are seeded. To grant `ROLE_ADMIN` to an existing registered user in a local database:
  ```sql
  INSERT INTO user_roles (user_id, role_id)
  SELECT u.id, r.id FROM users u JOIN roles r ON r.name = 'ROLE_ADMIN'
  WHERE u.email = 'your_admin_email@example.com';
  ```
- Unmapped endpoints are denied by default and return JSON `401`/`403` responses.

## Next Steps

1. Implement Learning Path templates, cloning, customization, prerequisites, and progress tracking.
2. Implement Reading Progress, Bookmarks, and Notes.
3. Add recommendations, Docker Compose deployment configuration, and expanded automated test coverage.
