# flights

Flight inventory for TripForge: the flight catalog, seats left per day, and seat holds placed by `booking`.
Owned by the Shopping team. Java 21, Spring Boot 3.3.

## How it works

- **Catalog** (DocumentDB, database `flights`, collection `flights`): scheduled flights that operate every
  day. Each has a route (`origin` → `destination`, city codes such as `LON`, `NYC`), a local departure time,
  a duration, `seats` per day and a base `fare` per seat in the origin's currency.
- **Holds** (PostgreSQL, Flyway schema in `src/main/resources/db/migration`): a hold reserves seats on one
  flight for one day. `inventory_days` keeps the seats reserved per flight and day; the row is locked while a
  hold is placed or freed, so two holds cannot sell the same last seat. Seats left = `seats` − reserved.
- A hold lasts `holds.ttl` (15 min) unless confirmed. A job every `holds.sweep-interval` expires stale holds
  and frees their seats.
- `booking.cancelled` (Kafka, consumer group `flights`): every active hold of the cancelled booking (matched on
  the event's `bookingId`) is released.
- Test data: on first start, when the collection is empty, the catalog is generated from
  `catalog.seed.*` (deterministic, so every environment gets the same flights; routes start LON→NYC, NYC→LON).

## API

| Method | Path | Description |
|---|---|---|
| `GET` | `/items?origin=LON&destination=NYC&date=2027-03-12&passengers=1&limit=50` | Flights on the route with at least `passengers` seats left that day, cheapest first (`limit` ≤ 200) |
| `GET` | `/items/{id}[?date=2027-03-12]` | One flight; with `date`, its seats left that day |
| `POST` | `/holds` | `{"bookingId":"b-1","itemId":"FL00001","date":"2027-03-12","seats":2}` → `201` hold (`HELD`, `expiresAt`); `409` if not enough seats |
| `POST` | `/holds/{id}/confirm` | `HELD` → `CONFIRMED`; `409` if the hold expired or was released |
| `DELETE` | `/holds/{id}` | Releases the hold and frees its seats (idempotent) |

A flight item: `id`, `flightNumber`, `airline`, `origin`, `destination`, `departureTime`, `durationMinutes`,
`fare` (per seat), `currency`, and with a date `date`, `departure`, `arrival`, `seatsAvailable`.
Errors are RFC 7807 problem details.

## Configuration

| Env / property | Meaning |
|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME` | PostgreSQL for holds |
| `DB_USERNAME`, `DB_PASSWORD` | secret `tripforge/perf/flights/db` |
| `MONGO_URI` | DocumentDB URI without credentials (`tls=true&retryWrites=false`) |
| `MONGO_USERNAME`, `MONGO_PASSWORD` | secret `tripforge/perf/flights/mongo` (auth source `admin`) |
| `MONGO_TLS_CA_FILE` | the AWS CA bundle (`/certs/rds-ca.pem`) |
| `KAFKA_BOOTSTRAP` | set by the platform |
| `holds.ttl`, `holds.sweep-interval`, `holds.sweep-batch` | hold lifetime and expiry job |
| `catalog.seed.enabled`, `.routes`, `.flights-per-day`, `.random-seed` | test catalog (defaults 10 routes, 100 flights/day; perf 50 / 2,000) |

Actuator (on port 8080): `/actuator/health` (with liveness/readiness), `/actuator/info` (git commit),
`/actuator/env`, `/actuator/prometheus`. Logs are JSON on stdout with the trace ID from the OpenTelemetry agent.

## Build

```
mvn -B -ntp verify     # target/app.jar
```
Deployed with the platform's `tripforge-service` chart and `deploy/values.yaml` + `deploy/values-perf.yaml`.
