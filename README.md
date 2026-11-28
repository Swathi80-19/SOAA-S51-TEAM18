# StageFront — event ticketing and capacity management

This workspace combines the frontend, five Spring applications, service unit/context tests, and browser integration tests. The `user-service` branch's testing work is integrated with the frontend's authenticated booking flow.

## Requirements

- JDK 21 or newer compatible with Spring Boot 4.1; the project targets Java 21.
- Maven on PATH and a supported Node.js installation with npm.
- Microsoft Edge for the browser tests (`Frontend/playwright.config.js`).
- Reachable PostgreSQL databases for the normal application. Automated tests use H2 in memory instead.

## Start the whole application

From the workspace root (`D:\SOA\SDPWORKSPACE`):

```powershell
npm run setup
npm start
```

`npm start` starts each service, waits for HTTP readiness, then starts the frontend. Open **http://127.0.0.1:5173**. Keep that terminal running; Ctrl+C stops the processes started by this launcher. Existing processes using the required ports are not stopped. Logs are written to the Git-ignored `.runtime/logs` directory.

If some services are already running from your IDE, use `npm start -- --reuse-existing`. Healthy existing instances are reused and only missing services are started. Ctrl+C stops only the instances started by the launcher, leaving your IDE processes untouched.

| Component | Port | Responsibility |
|---|---:|---|
| Frontend | 5173 | React customer application |
| API Gateway | 8000 | Routes `/users`, `/events`, and `/bookings` |
| UserService | 8081 | Registration, JWT issuance, profile |
| EventService | 8082 | Event catalog and atomic seat inventory |
| BookingService | 8083 | JWT validation, owned holds, confirmation, cancellation, expiry, booking history |
| EurekaServer | 8761 | Service registry |

The browser sends `/api/*` to Vite. Vite removes `/api` and forwards to the gateway; the gateway forwards `/users/**` to UserService and `/bookings/**` directly to BookingService. UserService issues JWTs containing the signed customer `userId`. BookingService validates the signature and expiration locally, derives the customer ID from the token, and checks ownership without calling UserService. EventService and BookingService communicate through their configurable Feign clients.

UserService, BookingService, and EventService use the same `JWT_SECRET` environment variable (at least 32 UTF-8 bytes). The existing development key remains the default. After upgrading from tokens without `userId`, sign out and sign in once to obtain a new token. Existing `/bookings/displayBooking/{bookingId}` and `/bookings/user/{userId}` routes also enforce ownership; customer history is available at `GET /bookings`.

Authentication failures on protected endpoints return HTTP `401` with JSON `{"status":401,"message":"Authentication Required"}` and a `WWW-Authenticate: Bearer` header. Each service handles these failures in Spring Security's `AuthenticationEntryPoint`, before controller exception handlers run. Authenticated callers without the required permissions still receive HTTP `403`.

For separate terminals, run `mvn spring-boot:run` inside each service folder and `npm run dev` from this root for the frontend. The root `npm run dev` command starts only the frontend; `npm start` starts the complete stack.

## Database configuration

The EventService and UserService configurations point to the newly supplied Render PostgreSQL endpoints with SSL required. BookingService retains its existing database endpoint. All three connections passed a read-only `SELECT 1` check on **31 October 2026**.

Each service imports its own **`database-local.properties`**, stored outside `src` and ignored by Git. Local files have already been configured on this machine. They are not copied into application JARs. Do not commit or share those files.

On another machine, supply the per-service environment variables:

| Service | Variables |
|---|---|
| EventService | `EVENT_DB_URL`, `EVENT_DB_USERNAME`, `EVENT_DB_PASSWORD` |
| UserService | `USER_DB_URL`, `USER_DB_USERNAME`, `USER_DB_PASSWORD` |
| BookingService | `BOOKING_DB_URL`, `BOOKING_DB_USERNAME`, `BOOKING_DB_PASSWORD` |

URLs/usernames have defaults in each service's `application.properties`; passwords do not. Alternatively create that service's ignored `database-local.properties` containing `spring.datasource.password=...`. File imports support launching from either the workspace root or the service folder. Standard Spring `SPRING_DATASOURCE_*` environment variables can also override properties when launching individual services.

Normal startup uses the existing `spring.jpa.hibernate.ddl-auto=update` configuration. Tests never need hosted database credentials and must not use hosted databases for fixtures.

`EventService/sample-events.sql` is an optional, manually executed sample catalog with six events and 100 available seats each. Run it only against the intended EventService database after schema creation. Rerunning skips matching events and preserves existing inventory; application startup does not run it. When replacing an event database while retaining booking history, keep new event IDs above existing booking references so old bookings cannot point to unrelated sample events.

## Verify the complete workspace

Install frontend dependencies once with `npm run setup`, then run:

```powershell
npm run verify
```

This runs, in order:

1. `mvn verify` at the root: all five Java modules, the imported service unit tests, application context tests, and packaged JARs.
2. Frontend lint.
3. Frontend production build.
4. The browser/API integration suite against actual service processes, the gateway, and Vite with isolated H2 databases.

Focused commands:

```powershell
npm test                  # Backend unit/context tests and Maven verification
npm run test:integration  # Full-stack browser/API tests
npm run build             # Package backends and build the frontend, without running tests
```

Each Java service remains independently buildable from its own folder. The root Maven POM aggregates the modules without changing their Spring Boot parents.

### Test isolation and behavior

The three database-backed application context tests activate the `integration` profile. The browser suite starts fresh services on **18081–18083**, the gateway on **18000**, and Vite on **15173**. Test-only H2 drivers and `src/test/resources/application-integration.properties` provide disposable databases. These instances shut down after the suite.

The imported tests are preserved, with assertions updated for the integrated behavior: service outages return errors rather than fictitious cancellations, and capacity changes preserve seats already held or booked. Additional boundary tests cover expired holds and capacity below committed seats.

Browser tests exercise real registration and JWT session restoration, the live catalog, availability, holds, confirmation, cancellation, restored inventory, account isolation, attendee lookup, invalid sessions, unavailable-catalog messaging, and Swagger documents.

## Scope and deployment notes

- The customer frontend is connected; payment processing is not implemented.
- Event DTOs currently have no venue, city, or artist fields, so missing details are shown as unannounced rather than fabricated.
- For a static production frontend, the hosting reverse proxy must forward `/api/*` to the gateway with `/api` stripped. Vite's development proxy is not part of `dist`.
- Booking actions and history require a valid JWT and enforce ownership. Public availability and attendee lookup remain available for the existing catalog flow. Internal inventory endpoint isolation and deployment authorization still require a separate security pass.
