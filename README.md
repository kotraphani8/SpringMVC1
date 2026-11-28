# SpringMVC1 – Order API

A small Spring Boot REST API for creating, reading, updating and deleting orders. Data is stored in PostgreSQL, with the schema managed by Flyway migrations.

For a full walkthrough of the code, its architecture and its purpose, see the [Code Guide](https://claude.ai/artifact/EKkzqBd9uEHjPz61Rhe5o5).

## Tech stack

- Java 17+
- Spring Boot 3.3 (Web, Data JPA, Validation, Security)
- PostgreSQL 16, with Flyway for schema migrations
- springdoc-openapi for Swagger UI
- JUnit 5, Mockito and MockMvc for tests (against H2 in PostgreSQL mode)

## Running

### With PostgreSQL (default)

1. Start a local PostgreSQL. With Docker installed:

   ```bash
   docker compose up -d
   ```

   This starts PostgreSQL 16 on port 5432 with database, user and password all set to `orders`. Data is kept in a Docker volume between restarts.

2. Start the app:

   ```bash
   # Bash
   ORDER_API_KEYS=my-secret-key mvn spring-boot:run

   # PowerShell
   $env:ORDER_API_KEYS = "my-secret-key"; mvn spring-boot:run
   ```

On startup Flyway applies any new migrations, then Hibernate checks that the entities match the schema. The app refuses to start if they don't.

To use a different database, set these environment variables:

| Variable      | Default                                     |
|---------------|---------------------------------------------|
| `DB_URL`      | `jdbc:postgresql://localhost:5432/orders`   |
| `DB_USERNAME` | `orders`                                    |
| `DB_PASSWORD` | `orders`                                    |

The defaults are for local development only. Always set real credentials anywhere else.

### Without PostgreSQL (dev profile)

To try the app without installing anything, use the `dev` profile. It runs an in-memory H2 database in PostgreSQL mode, with the same migrations. Data is lost when the app stops.

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

The H2 console is then at `http://localhost:8080/h2-console` (JDBC URL `jdbc:h2:mem:orders`, user `sa`, empty password).

The API is served at `http://localhost:8080`.

## Database migrations

The schema lives in `src/main/resources/db/migration` as numbered SQL files (`V1__create_orders.sql`, ...). Flyway runs each one once, in order, and records it in the `flyway_schema_history` table.

To change the schema, add a new file with the next version number, e.g. `V2__add_order_status.sql`. Never edit a migration that has already run: Flyway checks each file's checksum and stops the app if one has changed.

## API docs (Swagger UI)

With the app running, open **http://localhost:8080/swagger-ui.html** to browse every endpoint and try requests from the browser. To try a create, update or delete, click **Authorize** and enter one of your API keys.

The raw OpenAPI spec is at `http://localhost:8080/v3/api-docs` (JSON) and `/v3/api-docs.yaml`. You can import it into Postman or use it to generate client code.

## Authentication

Anyone can read orders. Creating, updating and deleting them needs an API key in the `X-API-Key` header:

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "X-API-Key: my-secret-key" -H "Content-Type: application/json" \
  -d '{"customerName":"Alice","product":"Book","quantity":2,"price":12.50}'
```

- Allowed keys come from the `ORDER_API_KEYS` environment variable, separated by commas (e.g. `key-for-app-a,key-for-app-b`). Give each client its own key so you can revoke one without affecting the others.
- If no keys are set, every write request is rejected.
- A missing or wrong key returns `401 Unauthorized`.
- Never commit real keys to the repository.

## Tests

```bash
mvn test
```

Tests need no database server: they use H2 in PostgreSQL mode, with the real Flyway migrations applied.

## Endpoints

| Method | Path               | Description                        | Success |
|--------|--------------------|------------------------------------|---------|
| GET    | `/api/orders`      | List orders (paged, filterable)    | 200     |
| GET    | `/api/orders/{id}` | Get one order                      | 200     |
| POST   | `/api/orders`      | Create an order                    | 201     |
| PUT    | `/api/orders/{id}` | Replace an order's fields          | 200     |
| DELETE | `/api/orders/{id}` | Delete an order                    | 204     |

### Request body (POST / PUT)

```json
{
  "customerName": "Alice",
  "product": "Book",
  "quantity": 2,
  "price": 12.50
}
```

| Field          | Rules                                         |
|----------------|-----------------------------------------------|
| `customerName` | Required, at most 100 characters              |
| `product`      | Required, at most 100 characters              |
| `quantity`     | Required, 1 to 10,000                         |
| `price`        | Required, positive, at most 2 decimal places  |

Leading and trailing spaces are trimmed from text fields. Any `id` or timestamp in the body is ignored.

### Response

```json
{
  "id": 1,
  "customerName": "Alice",
  "product": "Book",
  "quantity": 2,
  "price": 12.50,
  "total": 25.00,
  "createdAt": "2026-11-28T07:08:03.123Z",
  "updatedAt": "2026-11-28T07:08:03.123Z"
}
```

`total` is `price × quantity`. `POST` also returns a `Location` header pointing at the new order.

### Listing, paging and filtering

```
GET /api/orders?page=0&size=20&sort=createdAt,desc&customerName=ali
```

| Parameter      | Default  | Notes                                           |
|----------------|----------|-------------------------------------------------|
| `page`         | `0`      | Zero-based page number                          |
| `size`         | `20`     | Capped at 100                                   |
| `sort`         | `id,asc` | Any stored field (not `total`), e.g. `price,desc` |
| `customerName` | –        | Matches part of the name, ignoring case         |

The response looks like:

```json
{
  "content": [ { "id": 1, "customerName": "Alice", "...": "..." } ],
  "page": { "size": 20, "number": 0, "totalElements": 1, "totalPages": 1 }
}
```

## Errors

Errors use the standard problem-details format (`application/problem+json`).

| Status | When                                                       |
|--------|------------------------------------------------------------|
| 400    | Validation failed, malformed JSON, or a non-numeric id     |
| 401    | A write request has a missing or wrong `X-API-Key`         |
| 404    | No order exists with that id                               |

Validation errors list each failing field:

```json
{
  "status": 400,
  "title": "Invalid request",
  "detail": "Validation failed",
  "errors": {
    "quantity": "Quantity must be positive",
    "price": "Price must be positive"
  }
}
```

## Project layout

```
src/main/java/com/springmvc1
├── config/       OpenAPI (Swagger) setup
├── controller/   REST endpoints
├── dto/          Request and response records
├── exception/    Error handling
├── model/        JPA entity
├── repository/   Spring Data repository
├── security/     API key authentication
└── service/      Business logic
```
