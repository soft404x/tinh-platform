# tinh platform

Shop platform for **tinh**: a Flutter customer app, an admin web app, an AI shopping assistant and payments, built on microservices. It runs a single shop.

- UI design: [Figma](https://www.figma.com/design/OCOvH6CbfkKh3o140iRjEV/Shop-app-UI)
- System design: [docs/architecture.md](docs/architecture.md)

## Services

| Service | Tech              | Port | Database             | Handles                                         | Status      |
| ------- | ----------------- | ---- | -------------------- | ----------------------------------------------- | ----------- |
| gateway | Traefik           | 8080 | none                 | Routing                                         | planned     |
| support | Python, FastAPI   | 8001 | `support` (pgvector) | tinh AI chatbot, FAQs, review queue             | in progress |
| catalog | Node, NestJS      | 8002 | `catalog`            | Products, stock, reviews, saved items           | planned     |
| order   | Java, Spring Boot | 8003 | `orders`             | Cart, checkout, promotions, settings, dashboard | skeleton    |
| auth    | Java, Spring Boot | 8004 | `auth`               | Login, OTP, profile, addresses                  | planned     |
| payment | Java, Spring Boot | 8005 | `payment`            | KHQR, card, provider callbacks                  | planned     |

Rules: one database per service, no cross-service joins, services talk over HTTP or RabbitMQ events.

## Apps

| App    | Tech              | What it is                                                                     | Status  |
| ------ | ----------------- | ------------------------------------------------------------------------------ | ------- |
| mobile | Flutter, BLoC     | Customer app, in its own repo. Uses webviews for legal pages and card checkout | planned |
| web    | React, TypeScript | Pages the Flutter app opens in webviews. The admin dashboard comes later       | planned |

## Repo layout

Some of these folders do not exist yet.

```
apps/         web
docs/         architecture.md, conventions.md (not written yet)
contracts/    OpenAPI files (written before the code)
infra/        docker-compose.yml, postgres-init/
services/     support, catalog, order, auth, payment
gateway/      Traefik config
```

## Requirements

- Docker Desktop
- JDK 21
- Node 22 LTS and pnpm
- Python 3.15 and [uv](https://docs.astral.sh/uv/)
- [Ollama](https://ollama.com) with `ollama pull bge-m3`

## Run the infrastructure

```bash
cd infra
docker compose up -d
```

| What        | Address                                                 |
| ----------- | ------------------------------------------------------- |
| Postgres    | `localhost:5434` (user `postgres`, password `postgres`) |
| RabbitMQ    | `localhost:5672`                                        |
| RabbitMQ UI | http://localhost:15672 (`guest` / `guest`)              |

Each service has its own database and user (name, user and password are the same, e.g. `orders` / `orders` / `orders`).

The init SQL only runs on a brand-new volume. To reset all data:

```bash
docker compose down -v && docker compose up -d
```

## Conventions

Every service must:

- expose `GET /health`
- write JSON logs with a `correlationId`
- read and forward the `X-Correlation-Id` header
- return errors as `{"error": "message"}`
- take all config from environment variables

## Roadmap

The Flutter app is built on mock data in parallel, so it does not wait for these. It switches to the real API at M7.

- [x] M0: infra (Postgres, RabbitMQ)
- [ ] M1: support service, FAQ chat (FastAPI)
- [ ] M2: catalog service (NestJS)
- [ ] M3: gateway (Traefik)
- [ ] M4: auth (JWT, phone OTP)
- [ ] M5: order service calling catalog, cash on delivery only
- [ ] M6: RabbitMQ events
- [ ] M7: webview pages (privacy, terms), then connect the Flutter app
- [ ] M8: admin dashboard
- [ ] M9: tinh AI product search and order status
- [ ] M10: payment with a fake provider, then PayWay sandbox KHQR, then card
- [ ] M11: observability
