# Campus Equipment Lending (Lab 02)

Spring Boot REST API for managing campus lending desk profiles (`LendingDeskProfile`) and individual equipment units (`EquipmentItem`) backed by a relational database.

## Tech Stack
- Java 21
- Spring Boot 3.4.1 (Spring Web, Spring Data JPA, Bean Validation)
- H2 Relational Database (file-based persistence in `./data/campus-equipment-lending`)

## Setup & Running
1. Ensure Java 21+ and Maven 3.9+ (or Maven Wrapper) are installed.
2. Run the application:
   ```bash
   mvn spring-boot:run
   ```
3. Run the integration tests:
   ```bash
   mvn test
   ```
4. The API is available at `http://localhost:8080`.
   - H2 Console: `http://localhost:8080/h2-console` (JDBC URL: `jdbc:h2:file:./data/campus-equipment-lending`, username: `sa`, password: empty).
   - Data persists across application restarts in `./data/`.

## DTO Decisions & PATCH Semantics
- Separate `CreateRequest`, `ReplaceRequest`, `PatchRequest`, and `Response` DTOs are defined in `edu.sst.campusequipmentlending.dto`.
- Entities (`LendingDeskProfile`, `EquipmentItem`) remain in the persistence and service layers.
- **PUT** (`/api/profiles/{id}`, `/api/listings/{id}`) requires the full editable state and replaces all mutable fields.
- **PATCH** (`/api/profiles/{id}`, `/api/listings/{id}`) applies partial updates:
  - **Explicit `null` handling:** Any field omitted or explicitly set to `null` in a `PatchRequest` is **ignored**, preserving the existing persisted value.
  - Non-null fields are validated (e.g., non-blank strings, non-empty category lists, valid email, existing `ownerId`) and updated.
  - Generated `id` values are always preserved.

## Endpoints

### LendingDeskProfile (`/api/profiles`)
- `POST /api/profiles` — Create a profile (`201 Created`, `400 Bad Request` on invalid input, `409 Conflict` on duplicate email)
- `GET /api/profiles` — List all profiles (`200 OK`)
- `GET /api/profiles/{id}` — Get profile by ID (`200 OK`, `404 Not Found`)
- `PUT /api/profiles/{id}` — Replace profile (`200 OK`, `400`, `404`, `409`)
- `PATCH /api/profiles/{id}` — Partially update profile (`200 OK`, `400`, `404`, `409`)
- `GET /api/profiles/search?tag={tag}` — Case-insensitive tag search (`200 OK`, returns `[]` if no matches)

### EquipmentItem (`/api/listings`)
- `POST /api/listings` — Create a listing (`201 Created`, `400 Bad Request`, `404 Not Found` if `ownerId` does not exist)
- `GET /api/listings` — List all listings (`200 OK`)
- `GET /api/listings/{id}` — Get listing by ID (`200 OK`, `404 Not Found`)
- `PUT /api/listings/{id}` — Replace listing (`200 OK`, `400`, `404`)
- `PATCH /api/listings/{id}` — Partially update listing (`200 OK`, `400`, `404`)
- `GET /api/listings/search?tag={tag}` — Case-insensitive tag search (`200 OK`, returns `[]` if no matches)
- `GET /api/listings/by-owner/{ownerId}` — List all equipment items owned by a profile (`200 OK`, `404 Not Found` if owner does not exist)

## Verification
- Integration tests in `CampusEquipmentLendingApplicationTests` cover:
  - Sample walkthrough (Media Lab Lending Desk + Camera CAM-014)
  - Mixed-case tag search (`MeDiA`, `CaMeRa`) and empty search results (`[]`)
  - Owner-based listing lookup (existing owner `200`, unknown owner `404`)
  - `PUT` full replacement and `PATCH` partial update with explicit `null` preservation
  - Error status codes: `400` invalid input, `404` missing record/owner, `409` duplicate email
- A Postman collection is included in `postman_collection.json`.
