# StageFront frontend

The StageFront customer web app is built with React 19, Vite, React Router, Tailwind CSS, and Lucide icons.

## Run locally

For combined startup and all backend/frontend tests, use the [workspace instructions](../README.md). From the workspace root, `npm start` launches the full stack and `npm run verify` runs the combined checks.

1. Start `EurekaServer` (`8761`), `UserService` (`8081`), `EventService` (`8082`), `BookingService` (`8083`), and `APIGateway` (`8000`). Each service can be started from its folder with `mvn spring-boot:run`.
2. In this folder, run `npm install`.
3. Run `npm run dev` and open `http://localhost:5173`.

Run npm commands inside `D:\SOA\SDPWORKSPACE\Frontend`, where `package.json` lives. Vite forwards `/api/*` to the API Gateway on port `8000`, removing `/api`. The gateway routes `/users`, `/events`, and `/bookings` to the respective services. The dev server and `npm run preview` use the same proxy.

## Connected customer flows

- `GET /bookings/availability/{eventId}`
- `GET /events/displayEvents` and `/events/displayEventById/{eventId}`: live catalog, home page, details, and receipts.
- `POST /users/register`: name, email, password, and required contact number.
- `POST /users/login`, then `GET /users/profile`: JWT session and real user identity. Existing sessions are revalidated on refresh.
- `POST /users/bookings/hold`: a five-minute hold. UserService derives the user ID from the signed-in account.
- `GET /users/bookings/{bookingId}`: fetch an owned booking.
- `POST /users/bookings/confirm/{bookingId}` and `/users/bookings/cancel/{bookingId}`: confirm, cancel a hold, or cancel confirmed tickets. UserService verifies ownership before forwarding to BookingService.
- `GET /users/bookings`: database-backed account history across devices, including confirmed, cancelled, held, and expired bookings.

EventService now owns inventory. Creating an event through `POST /events/addEvent` initializes its available seats; there is no `/bookings/inventory` endpoint. The frontend no longer uses sample events or demo identities. Missing venue information is shown as unannounced because the current event DTO has no venue, city, category, or artist fields. Prices are displayed from EventService; no payment processor is implemented.

## Configuration

The adapters live in `src/api/index.js`. Defaults work without an `.env` file. Copy `.env.example` to `.env` for overrides, then restart Vite.

- `VITE_API_BASE_URL=/api`: browser API prefix.
- `API_PROXY_TARGET=http://localhost:8000`: gateway URL for Vite development/preview.
- `API_PROXY_MODE=services`: optional development mode that routes directly to ports `8081–8083` when the gateway is unavailable. Authentication and ownership checks still run in UserService.
- BookingService supports `event.service.url`; EventService supports `booking.service.url`; UserService uses `EVENT_SERVICE_URL` and `BOOKING_SERVICE_URL` for its downstream services.

For a production static deployment, configure the hosting reverse proxy to forward `/api/*` to the gateway with `/api` stripped. Vite's development proxy does not run inside a built `dist` folder. Each backend still needs a reachable PostgreSQL database. The backend currently exposes internal inventory and booking endpoints publicly; deployment authentication and internal-service isolation require a separate security pass. The customer UI uses the authenticated UserService routes.

If services exit during startup with PostgreSQL SQL state `08001` / `EOFException`, check the Render database status, external connection access, and each service's `spring.datasource.*` configuration. The EventService and UserService endpoints were updated on 31 October 2026; read-only connection checks then passed for all three databases. Passwords are supplied through ignored `database-local.properties` files or environment variables, as documented in the workspace README. The isolated integration suite below does not use those databases.

## Checks

- `npm run build`
- `npm run lint`
- `npm run test:integration`

The integration suite starts the actual User, Event, Booking, and Gateway applications and Vite, then runs browser and API checks. It uses separate ports (`18000`, `18081–18083`, `15173`) and isolated in-memory H2 databases through test-only profiles. It never needs the hosted PostgreSQL credentials. Services are shut down after the tests. Java, Maven, Node, and Microsoft Edge must be installed; the browser channel is configured in `playwright.config.js`.

Checks cover registration, JWT login and refresh, real events, availability, hold/confirm/cancel, restored seat counts, full-capacity holds, account isolation, invalid sessions, service errors, and Swagger documents. H2 verifies application wiring; PostgreSQL deployment connectivity and concurrency characteristics should also be tested in your deployment environment.
