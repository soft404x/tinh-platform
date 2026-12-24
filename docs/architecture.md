# Architecture

Derived from the [Shop app UI](https://www.figma.com/design/OCOvH6CbfkKh3o140iRjEV/Shop-app-UI) Figma file, which has a customer app (light and dark) and an admin web app. This is the target design. The README roadmap shows what is built.

## Overview

```mermaid
flowchart LR
  app[Flutter app<br/>+ in-app webviews] --> gw[Traefik gateway]
  web[Web app<br/>webview pages, admin later] --> gw
  gw --> auth
  gw --> catalog
  gw --> order
  gw --> payment
  gw --> support
  order -- prices, stock --> catalog
  order -- create payment --> payment
  payment <--> payway[ABA PayWay<br/>sandbox]
  support -- order status --> order
  support --> ollama[Ollama]
  auth & catalog & order & payment -. events .-> mq[(RabbitMQ)]
  mq -. events .-> order & support & catalog
```

Each service owns one Postgres database, not shown here.

The platform runs one shop. Products, orders and users carry no shop ID. `support` already has a `shops` table and keeps it, with a single row.

## Who owns what

| Service | Owns                                                                                                   | Figma screens                            |
| ------- | ------------------------------------------------------------------------------------------------------ | ---------------------------------------- |
| auth    | Users, roles, login, OTP, password reset, Google and Telegram login, profile, addresses                | App 2, 2a–2d, 10; Admin 1                |
| catalog | Categories, products, variants, photos, stock, reviews, saved items, banners                           | App 3, 4, 5, 9; Admin 5, 6               |
| order   | Cart, checkout, promo codes, delivery slots, orders, points, store settings, customer stats, dashboard | App 6, 7, 8, 10; Admin 2, 3, 4, 7, 8, 10 |
| payment | Payment attempts, KHQR codes, provider callbacks, refunds                                              | App 7, 8; Admin 4                        |
| support | FAQs, chats, review queue, product search index                                                        | App 11; Admin 9, 11, 12                  |

Promotions, store settings and the dashboard live in `order` because checkout or order data drives them. Split them out only if `order` becomes hard to change.

## Clients

### Web app (`apps/web`, React + TypeScript)

Its first job is to serve the pages the Flutter app opens in webviews:

- `/legal/privacy` and `/legal/terms`: public pages.
- `/pay/return`: where a hosted card payment comes back to.

Later it also gets `/admin/*`, the 12 admin screens, opened in a normal browser. These require a JWT with the `STAFF` or `OWNER` role.

### Flutter app and webviews

Shopping screens are native. A webview is used only for:

| Page                         | Why a webview                                                      |
| ---------------------------- | ------------------------------------------------------------------ |
| Privacy policy, Terms of use | Text can change without an app release                             |
| Card checkout                | Card details go to the provider's page and never touch our servers |

Webview rules:

- Allow only our own domain and the payment provider's domain. Open anything else in the system browser.
- Never put a JWT in a URL.
- Pass theme and language as query parameters, e.g. `/legal/terms?theme=dark&lang=km`.
- Reaching `/pay/return` does not mean the payment succeeded. The app then asks the backend for the status.

KHQR needs no webview: the app draws the QR code natively.

## Checkout and payment

```mermaid
sequenceDiagram
  participant A as App
  participant O as order
  participant C as catalog
  participant P as payment
  participant W as PayWay
  A->>O: POST /api/orders (Idempotency-Key)
  O->>C: reserve stock, get current prices
  O->>P: create payment (orderId, amount)
  P->>W: request KHQR
  W-->>P: QR data
  P-->>O: paymentId, QR data
  O-->>A: order AWAITING_PAYMENT + QR data
  W->>P: callback
  P->>W: check transaction
  P-)O: payment.succeeded
  O-)C: order.confirmed (reservation becomes a sale)
  A->>O: GET /api/orders/{id} (poll)
```

Order status:

```mermaid
stateDiagram-v2
  [*] --> AWAITING_PAYMENT: KHQR or card
  [*] --> NEW: cash on delivery
  AWAITING_PAYMENT --> NEW: payment.succeeded
  AWAITING_PAYMENT --> CANCELLED: expired or failed
  NEW --> PACKING
  PACKING --> ON_THE_WAY
  ON_THE_WAY --> DELIVERED
  NEW --> CANCELLED
  PACKING --> CANCELLED
```

The app's timeline shows `NEW` as "Order confirmed", so there is no separate confirmed status.

Payment status is a separate field (`PENDING`, `PAID`, `FAILED`, `EXPIRED`, `REFUNDED`), because a cash order can be on its way and still unpaid.

Rules:

- `order` calculates the total. Never trust a price or total from the app.
- A callback is only a hint. Verify its signature, then confirm status, amount and currency with the provider's check-transaction API.
- Handling the same callback or event twice must have no extra effect.
- A scheduled job checks pending payments, because a callback may never arrive.
- An expired payment cancels the order and releases the stock. If the money arrives after that, refund it.
- Store money as a decimal plus a currency code, never as a float.
- Provider keys live only in `payment`, from environment variables. Never log them.

`payment` hides providers behind one interface. Build them in this order:

1. `fake`: succeeds, fails or expires on demand. Used in local development and tests, and must be disabled in production.
2. `payway` KHQR against the sandbox.
3. `payway` hosted card page in a webview.

Cash on delivery skips the provider. `order` marks it paid at delivery.

PayWay references: [QR API](https://developer.payway.com.kh/aba-qr-api-3158158f0), [check transaction](https://developer.payway.com.kh/check-transaction-14530826e0), [hosted checkout](https://developer.payway.com.kh/ecommerce-checkout-3158159f0.md). The sandbox needs a registered merchant ID and API key, and callbacks need a public URL (a tunnel in local development).

## tinh AI chatbot

One chat endpoint in `support` handles three kinds of question:

| Question       | Example                          | Answered from                                      |
| -------------- | -------------------------------- | -------------------------------------------------- |
| Shop FAQ       | "How much is delivery?"          | Approved FAQs by similarity (current design)       |
| Product search | "Earbuds for running, under $50" | A local product index, filtered by price and stock |
| Order status   | "When will my order arrive?"     | `order` API, using the customer's own JWT          |

Anything else is handed to staff and enters the review queue.

- `support` keeps a searchable copy of products, updated by `product.updated` events. It rechecks price and stock with `catalog` before replying.
- Everything runs on Ollama: `bge-m3` for embeddings. Start with rules to pick the question type and read the budget. Add a small local chat model only if rules are not good enough.
- A model never writes prices, stock or order status. Those come from service data.
- The bot returns product cards. The app's `+` button calls the cart API, so the bot cannot change a cart itself.
- Reply in the customer's language (English, Khmer or Chinese), with prices in USD and riel. The exchange rate comes from store settings in `order`.
- Store each chat with its outcome (answered, added to cart, handed to staff) for the admin page.
- Limit message length and requests per user.
- Streaming is not needed while answers are stored text and product cards. Add it only with a chat model.

The response in `contracts/support.openapi.yaml` needs these new fields before this is built: `type` (`FAQ`, `PRODUCTS`, `ORDER`, `HANDOFF`), `products` and `quickReplies`.

Signed-in customers and staff use JWTs. `X-Shop-Key` stays for guest widgets, and `X-Admin-Key` goes away once `auth` works.

## Events

Topic exchange: `tinh.events`. Each event has `eventId`, `occurredAt`, `correlationId` and `data`.

| Event                                                    | From    | To                                                |
| -------------------------------------------------------- | ------- | ------------------------------------------------- |
| `user.registered`                                        | auth    | order (customer list)                             |
| `product.updated`                                        | catalog | support (product index)                           |
| `order.confirmed`                                        | order   | catalog (reservation becomes a sale)              |
| `order.cancelled`                                        | order   | catalog (release stock), payment (refund if paid) |
| `payment.succeeded`, `payment.failed`, `payment.expired` | payment | order                                             |
| `payment.refunded`                                       | payment | order                                             |

Publishers save the event in an outbox table in the same transaction as the data change. Consumers store each `eventId` they handled and skip repeats.

## Gateway routes

| Path                                                        | Service |
| ----------------------------------------------------------- | ------- |
| `/api/auth`, `/api/users`                                   | auth    |
| `/api/products`, `/api/categories`, `/api/saved`            | catalog |
| `/api/cart`, `/api/orders`, `/api/promotions`, `/api/store` | order   |
| `/api/payments`                                             | payment |
| `/api/shops`, `/api/admin/shops`                            | support |

Stock reservation and payment creation are internal calls and are not exposed through the gateway. Every service validates the JWT itself, using the public key from `auth`. Roles are `CUSTOMER`, `STAFF` and `OWNER`; only `OWNER` can change store settings.

Auth endpoints the app expects: `POST /api/auth/register`, `/verify-code`, `/resend-code` (rate limited), `/login`, `/refresh`, `/logout`, and a password reset that uses the same code flow.

## Open questions from the design

- **Popular near you:** Home has a section for nearby shops. With one shop, use it for banners or popular products instead.
- **Delivery:** the app shows a rider, a phone number and a live map, but no admin screen assigns a rider. Start with manual status changes. Live tracking would be a later `delivery` service.
- **Notifications:** bell icons exist but have no screen. Push notifications for order status changes (Firebase) are planned after the app is connected. OTP codes print to the log in local development. A real SMS provider is not chosen.
- **Payment methods:** card is off in admin settings but shown at checkout. The app should show only the methods enabled in store settings.
- **Points:** the profile shows 320 points, but no screen says how they are earned or spent.
