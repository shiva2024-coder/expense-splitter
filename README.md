# Expense Splitter API

A REST API for tracking group expenses during trips and simplifying debts so the group can settle with the minimum number of transactions.

## Features

- Create groups and add members
- Record expenses with flexible split strategies:
  - `EQUAL_ALL` — split equally among all group members
  - `EQUAL_SELECTED` — split equally among selected members
  - `CUSTOM` — assign explicit share amounts (useful for direct reimbursements)
- View each member's net balance (positive = owed money, negative = owes money)
- Simplify debts into the smallest set of settlement transactions

## Tech Stack

- Java 17
- Spring Boot 3.2
- Spring Data JPA
- MySQL 8
- SpringDoc OpenAPI (Swagger UI)
- JUnit 5 + MockMvc
- Docker

## Project Structure

```
src/main/java/com/expensesplitter/
├── controller/     # REST endpoints
├── service/        # Business logic (balances, debt simplification)
├── repository/     # Data access
├── model/          # JPA entities
├── dto/            # Request/response objects
├── transformer/    # Entity ↔ DTO mapping
├── config/         # OpenAPI and application configuration
├── logging/        # Method invocation logging aspect
└── exception/      # Global error handling
```

## Prerequisites

- Java 17+
- Maven 3.9+ (or Docker)
- MySQL 8.0+ (for local development without Docker)

## Database Configuration

The application uses **MySQL Server** with Spring Data JPA and Hibernate. Schema tables are created automatically via `spring.jpa.hibernate.ddl-auto=update`.

Update `src/main/resources/application.properties` with your MySQL credentials:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/expense_splitter?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC
spring.datasource.username=root
spring.datasource.password=YOUR_PASSWORD
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.jpa.database-platform=org.hibernate.dialect.MySQLDialect
```

Ensure MySQL is running before starting the application:

```sql
CREATE DATABASE IF NOT EXISTS expense_splitter;
```

## Run Locally

```bash
cd expense-splitter
mvn spring-boot:run
```

The API starts at `http://localhost:8081`.

## Run with Docker

Docker Compose starts both MySQL and the application:

```bash
cd expense-splitter
docker compose up --build
```

- MySQL is available on port `3306`
- The API is available on port `8081` (`http://localhost:8081`)

Optional: override the MySQL root password used by both services:

```bash
MYSQL_ROOT_PASSWORD=your_password docker compose up --build
```

## Run Tests

Integration tests use a separate MySQL database (`expense_splitter_test`). Ensure MySQL is running and update the password in `src/test/resources/application.properties` before running:

```bash
mvn test
```

## API Documentation

Once the app is running, open:

- Swagger UI: [http://localhost:8081/swagger-ui.html](http://localhost:8081/swagger-ui.html) (may redirect to `/swagger-ui/index.html`)
- OpenAPI JSON: [http://localhost:8081/api-docs](http://localhost:8081/api-docs)

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/groups` | Create a group |
| `GET` | `/api/groups` | List all groups |
| `GET` | `/api/groups/{groupId}` | Get group details |
| `POST` | `/api/groups/{groupId}/members` | Add a member |
| `GET` | `/api/groups/{groupId}/members` | List members |
| `POST` | `/api/groups/{groupId}/expenses` | Record an expense |
| `GET` | `/api/groups/{groupId}/expenses` | List expenses |
| `GET` | `/api/groups/{groupId}/expenses/{expenseId}` | Get expense details |
| `GET` | `/api/groups/{groupId}/balances` | Get member balances |
| `GET` | `/api/groups/{groupId}/settlements` | Get simplified settlements |

## Example: Bangkok Trip Scenario

The problem statement example:

- Alice paid Bob $40
- Bob paid Charlie $40
- Charlie paid Alice $10

Instead of three transactions, this simplifies to **Charlie pays Alice $30**.

### 1. Create a group

```bash
curl -X POST http://localhost:8081/api/groups \
  -H "Content-Type: application/json" \
  -d '{"name":"Bangkok Trip","description":"Friends vacation"}'
```

### 2. Add members

```bash
curl -X POST http://localhost:8081/api/groups/1/members \
  -H "Content-Type: application/json" \
  -d '{"name":"Alice"}'

curl -X POST http://localhost:8081/api/groups/1/members \
  -H "Content-Type: application/json" \
  -d '{"name":"Bob"}'

curl -X POST http://localhost:8081/api/groups/1/members \
  -H "Content-Type: application/json" \
  -d '{"name":"Charlie"}'
```

### 3. Record direct payments as CUSTOM expenses

Alice paid Bob $40:

```bash
curl -X POST http://localhost:8081/api/groups/1/expenses \
  -H "Content-Type: application/json" \
  -d '{
    "description": "Alice paid Bob",
    "amount": 40.00,
    "payerId": 1,
    "splitType": "CUSTOM",
    "splits": [{"memberId": 2, "shareAmount": 40.00}]
  }'
```

Bob paid Charlie $40:

```bash
curl -X POST http://localhost:8081/api/groups/1/expenses \
  -H "Content-Type: application/json" \
  -d '{
    "description": "Bob paid Charlie",
    "amount": 40.00,
    "payerId": 2,
    "splitType": "CUSTOM",
    "splits": [{"memberId": 3, "shareAmount": 40.00}]
  }'
```

Charlie paid Alice $10:

```bash
curl -X POST http://localhost:8081/api/groups/1/expenses \
  -H "Content-Type: application/json" \
  -d '{
    "description": "Charlie paid Alice",
    "amount": 10.00,
    "payerId": 3,
    "splitType": "CUSTOM",
    "splits": [{"memberId": 1, "shareAmount": 10.00}]
  }'
```

### 4. View balances

```bash
curl http://localhost:8081/api/groups/1/balances
```

Expected:

- Alice: `+30.00` (others owe her)
- Bob: `0.00`
- Charlie: `-30.00` (he owes others)

### 5. Get simplified settlements

```bash
curl http://localhost:8081/api/groups/1/settlements
```

Expected:

```json
[
  {
    "fromMemberId": 3,
    "fromMemberName": "Charlie",
    "toMemberId": 1,
    "toMemberName": "Alice",
    "amount": 30.00
  }
]
```

## Example: Shared Expense (Equal Split)

Alice pays $120 for museum tickets split equally among 3 friends:

```bash
curl -X POST http://localhost:8081/api/groups/1/expenses \
  -H "Content-Type: application/json" \
  -d '{
    "description": "Museum tickets",
    "amount": 120.00,
    "payerId": 1,
    "splitType": "EQUAL_ALL"
  }'
```

Balances after this expense:

- Alice: `+80.00` (paid $120, owes $40 share)
- Bob: `-40.00`
- Charlie: `-40.00`

## Balance Convention

- **Positive balance** — member is owed money by the group
- **Negative balance** — member owes money to the group
- **Settlements** — `fromMember` pays `toMember` the given `amount`

## Debt Simplification Algorithm

The service computes each member's net balance from all expenses, then applies a greedy max-matching algorithm pairing the largest creditor with the largest debtor until all balances are settled. This produces the minimum number of transactions needed to clear all debts.

## License

MIT
