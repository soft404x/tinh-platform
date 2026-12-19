# tinh platform

Backend for the **tinh** shop app: microservices, a customer-support bot, and a Flutter mobile app.

## Services

| Service | Tech              | Port | Database             | Status      |
| ------- | ----------------- | ---- | -------------------- | ----------- |
| gateway | Traefik           | 8080 | none                 | planned     |
| support | Python, FastAPI   | 8001 | `support` (pgvector) | in progress |
| catalog | Node, NestJS      | 8002 | `catalog`            | planned     |
| order   | Java, Spring Boot | 8003 | `orders`             | skeleton    |
| auth    | Java, Spring Boot | 8004 | `auth`               | planned     |

Rules: one database per service, no cross-service joins, services talk over HTTP or RabbitMQ events.

## Repo layout

```
docs/         conventions.md, architecture.md
contracts/    OpenAPI files (written before the code)
infra/        docker-compose.yml, postgres-init/
services/     support, catalog, order, auth
gateway/      Traefik config
```

## Requirements

- Docker Desktop
- JDK 21
- Node 22 LTS and pnpm
- Python 3.12 and [uv](https://docs.astral.sh/uv/)
- [Ollama](https://ollama.com) with `ollama pull bge-m3`

## Run the infrastructure

```bash
cd infra
# Set these variables in infra/.env before the first start
# POSTGRES_PASSWORD
# SUPPORT_DB_PASSWORD
# CATALOG_DB_PASSWORD
# ORDERS_DB_PASSWORD
# AUTH_DB_PASSWORD
docker compose up -d
```

| What        | Address                                                 |
| ----------- | ------------------------------------------------------- |
| Postgres | `localhost:5434` |
| RabbitMQ    | `localhost:5672`                                        |
| RabbitMQ UI | http://localhost:15672 |

Each service owns its database. Use the corresponding database password from `infra/.env`. Initialization runs only on an empty data volume.

The init SQL only runs on a brand-new volume. To reset all data:

```bash
docker compose down -v && docker compose up -d
```

## Conventions

See `docs/conventions.md`. Every service must:

- expose `GET /health`
- write JSON logs with a `correlationId`
- read and forward the `X-Correlation-Id` header
- return errors as `{"error": "message"}`
- take all config from environment variables

## Roadmap

- [x] M0: infra (Postgres, RabbitMQ)
- [ ] M1: support service (FastAPI)
- [ ] M2: catalog service (NestJS)
- [ ] M3: gateway (Traefik)
- [ ] M4: auth (JWT)
- [ ] M5: order service calling catalog
- [ ] M6: RabbitMQ events
- [ ] M7: observability
