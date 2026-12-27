# Expense Splitter API

A Spring Boot REST API for tracking group expenses across currencies, calculating balances and simplifying settlements. See the [API reference](docs/api.md) for endpoints and examples.

## Requirements

- Java 17 or later
- Maven 3.9 or later
- MySQL 8, or Docker with Docker Compose

## Run

Set these environment variables in your shell:

- `DB_URL`: `jdbc:mysql://localhost:3306/expense_splitter?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC`
- `DB_USERNAME`: MySQL username
- `DB_PASSWORD`: MySQL password
- `TEST_DB_URL`: a separate MySQL database for tests, such as `jdbc:mysql://localhost:3306/expense_splitter_test?createDatabaseIfNotExist=true&useSSL=false&serverTimezone=UTC`. Tests drop and recreate this database's schema.

```sh
mvn clean verify
mvn spring-boot:run
```

Open http://localhost:8081/swagger-ui.html.

To use Docker Compose, set `DB_PASSWORD` and run:

```sh
docker compose up --build
```

Docker Compose uses the MySQL root account by default. If you set `DB_USERNAME`, it must be `root` for this Compose configuration.

## License

MIT
