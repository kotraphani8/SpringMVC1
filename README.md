# SpringMVC1 – Order API

A small Spring Boot REST API for creating, reading, updating and deleting orders. Data lives in an in-memory H2 database.

For a full walkthrough of the code, its architecture and its purpose, see the [Code Guide](https://claude.ai/artifact/EKkzqBd9uEHjPz61Rhe5o5).

## Tech stack

- Java 17+
- Spring Boot 3.3 (Web, Data JPA, Validation)
- H2 in-memory database
- JUnit 5, Mockito and MockMvc for tests

## Running

```bash
# Bash
ORDER_API_KEYS=my-secret-key mvn spring-boot:run

# PowerShell
$env:ORDER_API_KEYS = "my-secret-key"; mvn spring-boot:run
```

The API is served at `http://localhost:8080`. The database is reset every time the app starts.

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

To browse the database, open the H2 console at `http://localhost:8080/h2-console` and connect with:

| Setting  | Value                    |
|----------|--------------------------|
| JDBC URL | `jdbc:h2:mem:orders`     |
| User     | `sa`                     |
| Password | *(leave empty)*          |

## Tests

```bash
mvn test
```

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
├── controller/   REST endpoints
├── dto/          Request and response records
├── exception/    Error handling
├── model/        JPA entity
├── repository/   Spring Data repository
├── security/     API key authentication
└── service/      Business logic
```
