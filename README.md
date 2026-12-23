# Campus Equipment Lending (Lab 02 & Lab 03)

Spring Boot REST API for managing campus lending desk profiles (`LendingDeskProfile`) and individual equipment units (`EquipmentItem`) backed by a relational database, with Bean Validation, database pagination, and centralized error handling.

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

## Validation Rules (Lab 03)
- `deskName` / `assetName`: Required, non-blank, 2–100 characters after trimming.
- `email`: Required, valid email format, at most 254 characters, unique across profiles.
- `equipmentSummary` / `description`: Required, non-blank, 5–1000 characters after trimming.
- `supportedCategories` / `categories`: Array required on `POST`/`PUT`, 0–10 tags, each non-blank and 1–40 characters after trimming.
- `ownerId`: Required on listing `POST`/`PUT`, positive integer.
- **PATCH semantics**: Omitted fields remain unchanged; an empty `{}` body is a valid no-op; `[]` clears tags; supplied non-null fields are validated and trimmed.
- Path variables (`id`, `ownerId`) must be positive integers; `page` >= 0 (default `0`), `size` 1–100 (default `10`); search `tag` is required, non-blank, 1–40 characters.

## Pagination (Lab 03)
All five collection endpoints return `LendingDeskProfilePageResponse` or `EquipmentItemPageResponse` with:
`content`, `page`, `size`, `totalElements`, `totalPages`, `first`, `last`.
- `GET /api/profiles?page=0&size=10`
- `GET /api/profiles/search?tag={tag}&page=0&size=10`
- `GET /api/listings?page=0&size=10`
- `GET /api/listings/search?tag={tag}&page=0&size=10`
- `GET /api/listings/by-owner/{ownerId}?page=0&size=10`

## Centralized Error Handling (Lab 03)
`GlobalExceptionHandler` (`@RestControllerAdvice`) returns `ErrorResponse` (`status`, `message`, `path`, `errors`):
- `400 Bad Request`: `MethodArgumentNotValidException`, `ConstraintViolationException`, `InvalidRequestException`, malformed JSON, wrong parameter types, missing required parameters.
- `404 Not Found`: `LendingDeskProfileNotFoundException`, `EquipmentItemNotFoundException`.
- `409 Conflict`: `DuplicateLendingDeskProfileEmailException`.
- `500 Internal Server Error`: `catchAll` returning `"Internal server error"` with `{}` errors.

## Postman Collection
See [postman_collection.json](./postman_collection.json) for sample requests covering CRUD, pagination, search, and error cases.
