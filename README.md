# LiveShop — Live‑stream e‑commerce platform

A “live shopping” platform: admins manage a product catalog and streamers, schedule streams,
and watch sales stats; streamers go live with their assigned products and feature one at a time;
viewers browse **Live / Upcoming / Past** streams and buy featured products in real time without
leaving the page.

Built with **Java 17 + Spring Boot 3**, **Spring Data JPA**, **Spring Security (JWT)**,
**Spring WebSocket/STOMP**, **PostgreSQL** (with a zero‑setup H2 profile), and a **dependency‑free
vanilla‑JS frontend**.

---

## 1. Stack decisions (and why)

| Area | Choice | Why |
|------|--------|-----|
| Build | **Maven** | Ubiquitous for Spring Boot; readable `pom.xml`. |
| Frontend | **Vanilla JS/HTML** (no build step) | The app is inherently client‑driven (JWT in the browser + real‑time STOMP pushes). No npm toolchain needed — Spring serves the static files. |
| Database | **PostgreSQL** (H2 profile for demo) | Strict SQL + production‑typical. JPA mapping is DB‑agnostic, so MySQL works by swapping the driver/dialect. |
| Auth | **JWT** (stateless) via `jjwt` | Fits a SPA + WebSocket model better than server sessions. Three roles: `ADMIN`, `STREAMER`, `USER`. |
| Real time | **STOMP over WebSocket** (SockJS) | Viewer count, featured‑product updates, and purchase activity broadcast to `/topic/streams/{id}`. |
| Live video | **Mocked** | A placeholder video panel driven by stream state. All commerce + real‑time features work end‑to‑end. See *Live video* below for the upgrade path. |

### Live video — trade‑offs & upgrade path
The video feed is intentionally stubbed (a styled placeholder + a `mock://` playback URL on the
`Stream`). To make it real, replace `Stream.playbackUrl` with a real source and swap the placeholder
`<div class="video">` for a `<video>`/SDK element:

- **HLS** (Mux, or a media server like OvenMediaEngine/Nginx‑RTMP): cheap, CDN‑scalable, trivial
  `<video>` playback — but **5–30 s latency**, which dulls “buy it right now” urgency.
- **WebRTC** (LiveKit, Agora): **sub‑second latency**, ideal for interactive shopping — more cost
  and SFU infrastructure to scale.
- **Managed** (Mux/Agora/LiveKit Cloud): least ops; pay per minute/GB.
- **Recommended for production: LiveKit** — low latency, self‑hostable or cloud, solid Java + JS SDKs.
  The streamer’s `go-live` endpoint would mint a LiveKit room/token; the watch page would join it.

---

## 2. Architecture

```
Browser (vanilla JS)                         Spring Boot
┌───────────────────────────┐   REST/JSON    ┌──────────────────────────────────────────┐
│ index.html  (browse+watch)│ ─────────────▶ │ Controllers  (Auth/Public/Admin/Streamer/  │
│ admin.html  (admin console)│                │              Cart/Order/Me)               │
│ streamer.html (live control)│ ◀──────────── │ Services  (business rules, ownership,     │
│ login / orders             │   JWT bearer   │           stock, sales attribution)       │
└───────────┬───────────────┘                │ Repositories (Spring Data JPA)            │
            │ STOMP/SockJS  /ws               │ Security  (JWT filter + role rules)       │
            └───────────────────────────────▶ │ WebSocket (STOMP broker, ViewerTracker)   │
              /topic/streams/{id}             └──────────────────┬───────────────────────┘
                                                                 │ JPA/Hibernate
                                                          ┌──────▼──────┐
                                                          │ PostgreSQL  │
                                                          └─────────────┘
```

- **Layering:** Controller → Service → Repository → Entity. DTOs (Java records) cross the API
  boundary; entities never leak out.
- **Real time:** `ViewerTracker` counts concurrent viewers by listening to STOMP subscribe/disconnect
  events and rebroadcasts the count. Streamer actions (go‑live, feature product, end) and buyer
  purchases publish `StreamEvent`s to the stream topic.
- **Security:** A `OncePerRequestFilter` validates the bearer JWT and populates the security context.
  Path rules in `SecurityConfig` + `@PreAuthorize` enforce roles; services enforce *ownership*
  (e.g. a streamer can only control streams assigned to them).

### Data model

```
User (id, email, password, fullName, role[ADMIN|STREAMER|USER], enabled)
  └─1:1─ Streamer (id, displayName, bio, avatarUrl, approved)        # only for STREAMER users
Product (id, name, description, imageUrls, price, stock, active)
Stream  (id, title, description, status[SCHEDULED|LIVE|ENDED],
         scheduledStartTime, actualStartTime, endedAt,
         featuredProductId, playbackUrl, peakViewers)
  ├─ManyToOne─ Streamer
  └─1:N─ StreamProduct (id, displayOrder)         # the product↔stream assignment (supports 4+)
            └─ManyToOne─ Product
Order (id, status[PENDING|PAID|CANCELLED], total, createdAt)
  ├─ManyToOne─ User
  ├─ManyToOne─ Stream (nullable)                  # sales attribution for dashboard stats
  └─1:N─ OrderItem (id, quantity, unitPrice)
            └─ManyToOne─ Product
CartItem (id, quantity, sourceStreamId)  ─ManyToOne─ User, Product   # server-side cart
StreamReminder (id, createdAt)           ─ManyToOne─ User, Stream     # viewer reminders
```

Relationships:
- `User 1—1 Streamer` (a streamer profile wraps a STREAMER‑role account).
- `Stream N—1 Streamer`; `Stream 1—N StreamProduct N—1 Product` (many‑to‑many resolved into a
  first‑class join entity so we can store display order and assign 4+ products).
- `Order N—1 User`, `Order N—1 Stream` (optional), `Order 1—N OrderItem N—1 Product`.

Hibernate generates the schema from these entities (`ddl-auto: update`). The equivalent DDL is in
[`db/schema.sql`](db/schema.sql) for reference / manual setup.

---

## 3. Roles & key flow

```
Admin schedules a stream (streamer + products + date/time)
   → Streamer goes live with those products, features one at a time
      → Viewers watch (Live tab) and buy featured products in real time
         → Stream ends → moves to Past → products still buyable on the replay
```

| Role | Can do |
|------|--------|
| **ADMIN** | CRUD products; add/approve/remove streamers; schedule streams & assign 4+ products; dashboard with live/upcoming/past + per‑stream sales stats. |
| **STREAMER** | See assigned streams/products; go live; feature one product at a time; see live viewer count & activity; end stream. |
| **USER** | Browse Live/Upcoming/Past; watch & buy without leaving the page; product detail, cart, checkout; set reminders; order history. |

---

## 4. Run it locally

### Prerequisites
- **JDK 17+** (`java -version`)
- **Maven 3.9+** (`mvn -v`) — or use the bundled wrapper once generated
- **PostgreSQL** (only for the default profile)

### Option A — fastest: in‑memory H2 (no database to install)
```bash
cd live-shopping
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```
Then open **http://localhost:8080**. Demo data is seeded automatically.
(H2 console: http://localhost:8080/h2-console — JDBC URL `jdbc:h2:mem:liveshop`, user `sa`, no password.)

### Option B — PostgreSQL (default profile)
1. Create the database and user:
   ```sql
   CREATE DATABASE liveshop;
   CREATE USER liveshop WITH PASSWORD 'liveshop';
   GRANT ALL PRIVILEGES ON DATABASE liveshop TO liveshop;
   ```
   (Or override via env vars: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`.)
2. Run:
   ```bash
   cd live-shopping
   mvn spring-boot:run
   ```
3. Open **http://localhost:8080**.

### Build a jar
```bash
mvn clean package
java -jar target/live-shopping-1.0.0.jar              # PostgreSQL
java -jar target/live-shopping-1.0.0.jar --spring.profiles.active=h2   # H2
```

### Demo accounts (auto‑seeded)
| Role | Email | Password |
|------|-------|----------|
| Admin | `admin@liveshop.dev` | `admin123` |
| Streamer | `nova@liveshop.dev` | `streamer123` |
| Streamer | `leo@liveshop.dev` | `streamer123` |
| Buyer | `shopper@liveshop.dev` | `user123` |

> Seeding is controlled by `app.seed.enabled` (default `true`) and only runs when the DB is empty.

### Try the end‑to‑end flow
1. Log in as **nova@liveshop.dev** → Streamer console → the seeded *“Glow‑Up Friday”* stream is
   already **LIVE** → **Open console** → click **Show this** on a product.
2. In another browser/incognito, open **http://localhost:8080**, **Live** tab → open the same stream.
   You’ll see the viewer count tick up, the featured product highlight change in real time, and
   purchase activity appear.
3. Log in as **shopper@liveshop.dev**, click **Buy now** on the live stream → watch the purchase
   broadcast to all viewers.
4. Log in as **admin@liveshop.dev** → **Admin → Dashboard** to see per‑stream sales stats.

---

## 5. Security / access control summary

| Endpoint pattern | Access |
|------------------|--------|
| `POST /api/auth/**` | public |
| `GET /api/products`, `/api/products/{id}` | public |
| `GET /api/streams`, `/api/streams/{id}` | public |
| `/api/admin/**` | `ROLE_ADMIN` |
| `/api/streamer/**` | `ROLE_STREAMER` (+ per‑stream ownership in services) |
| `/api/cart/**`, `/api/orders/**`, `/api/me/**` | authenticated buyer |
| `/ws/**` (handshake), static assets | public |

Send the token as `Authorization: Bearer <jwt>`. **Override `APP_JWT_SECRET` in production.**

---

## 6. API quick reference

**Auth** — `POST /api/auth/register`, `POST /api/auth/login`
**Public** — `GET /api/products`, `GET /api/products/{id}`, `GET /api/streams?status=LIVE|SCHEDULED|ENDED`, `GET /api/streams/{id}`
**Buyer** — `GET/POST/PUT/DELETE /api/cart…`, `POST /api/orders/checkout`, `POST /api/orders/buy-now`, `GET /api/orders`, `PUT/DELETE /api/me/reminders/{streamId}`
**Admin** — `…/admin/products`, `…/admin/streamers` (+ `/{id}/approval`), `…/admin/streams` (+ `/{id}/products`), `GET /api/admin/dashboard`
**Streamer** — `GET /api/streamer/me`, `GET /api/streamer/streams`, `POST …/{id}/go-live`, `POST …/{id}/end`, `POST …/{id}/featured`
**WebSocket** — connect `/ws` (SockJS), subscribe `/topic/streams/{id}`

---

## 7. Project layout
```
src/main/java/com/liveshop/
  config/      SecurityConfig, WebSocketConfig, DataSeeder
  security/    JwtService, JwtAuthFilter, AppUserDetails(Service), SecurityUtils
  realtime/    StreamEventPublisher, ViewerTracker, WebSocketEventListener
  entity/      User, Streamer, Product, Stream, StreamProduct, Order, OrderItem, CartItem, StreamReminder
  repository/  Spring Data JPA repositories
  dto/         request/response records + StreamEvent
  service/     Auth, Product, Streamer, Stream, Cart, Order, Dashboard, Reminder
  controller/  Auth, PublicCatalog, Admin, Streamer, Cart, Order, Me
  common/      ApiExceptions, GlobalExceptionHandler
src/main/resources/
  application.yml, application-h2.yml
  static/      index.html, login.html, orders.html, admin.html, streamer.html, css/, js/
```
