# order service

Handles carts, checkout and order history for the tinh shop. Spring Boot 3, Java 21, Maven.

## Status

Skeleton only: starts, connects to the database, and serves the health check. Business features are planned.

## Run

Start the infrastructure first (see the platform README), then:

```bash
./mvnw spring-boot:run
```

Or press the run button in IntelliJ.

Check it: http://localhost:8003/actuator/health returns `{"status":"UP"}`.

## Configuration

Set DB_PASSWORD before starting the service. Other variables have local defaults.

| Variable | Default |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5434/orders` |
| `DB_USER` | `orders` |
| `DB_PASSWORD` | Required, use `ORDERS_DB_PASSWORD` from `infra/.env` |
| `PORT` | `8003` |

## Planned features

- Create an order from cart items, with price and stock checked against the catalog service
- Order status flow: `PENDING` → `PAID` → `SHIPPED` → `DELIVERED`, or `CANCELLED`
- Calls to catalog with timeouts and a circuit breaker
- Publishes `OrderPlaced` to RabbitMQ
- Validates the JWT issued by the auth service

## Database

Owns the `orders` database only. It never reads another service's tables. Schema is created by Hibernate for now (`ddl-auto: update`); this moves to Flyway migrations before the first real data.

## Tests

```bash
./mvnw test
```