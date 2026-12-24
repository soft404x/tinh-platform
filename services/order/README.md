# order service

Handles carts, checkout and order history for the tinh shop. Spring Boot 4, Java 21, Maven.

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

All values come from environment variables, with local defaults:

| Variable | Default |
|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5434/orders` |
| `DB_USER` | `orders` |
| `DB_PASSWORD` | `orders` |
| `PORT` | `8003` |

## Planned features

- Create an order from cart items, with price and stock checked against the catalog service
- Order status flow: `AWAITING_PAYMENT` → `NEW` → `PACKING` → `ON_THE_WAY` → `DELIVERED`, or `CANCELLED`. Cash orders start at `NEW`
- Payment status kept separately from order status
- Promo codes, delivery slots, store settings and dashboard numbers
- Calls to catalog with timeouts and a circuit breaker
- Publishes `order.confirmed` and `order.cancelled` to RabbitMQ, and listens for payment events
- Validates the JWT issued by the auth service

See [the architecture](../../docs/architecture.md) for the checkout flow.

## Database

Owns the `orders` database only. It never reads another service's tables. Schema is created by Hibernate for now (`ddl-auto: update`); this moves to Flyway migrations before the first real data.

## Tests

```bash
./mvnw test
```