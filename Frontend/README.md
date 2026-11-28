# StageFront frontend

The StageFront customer and organizer web app is built with React 19, Vite, React Router, Tailwind CSS, and Lucide icons.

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
- `POST /bookings/hold`: a five-minute hold. BookingService derives the user ID from the verified JWT; the browser sends only `eventId` and `seatCount`.
- `GET /bookings/displayBooking/{bookingId}`: fetch an owned booking.
- `POST /bookings/confirm/{bookingId}` and `/bookings/cancel/{bookingId}`: confirm, cancel a hold, or cancel confirmed tickets. BookingService checks ownership locally.
- `GET /bookings`: database-backed account history across devices, including confirmed, cancelled, held, and expired bookings.

EventService owns inventory. Creating an event through `POST /events/addEvent` initializes its available seats; there is no `/bookings/inventory` endpoint. The frontend uses real events, including location, category, and subcategory when supplied. Prices are displayed from EventService; no payment processor is implemented.

## Organizer workspace

Choose **Organize events** during registration, or sign in with an existing `ORGANIZER` account. The verified account role automatically selects the landing page and navigation; customers keep the existing booking experience. `ADMIN` accounts also have workspace access.

- `/organizer`: shared catalog, inventory totals, search, and ten events per page.
- `/organizer/events/new`: create an event through `POST /events/addEvent`.
- `/organizer/events/:eventId/edit`: edit details through `PUT /events/updateEventById/:eventId`. Capacity preserves held and confirmed tickets.
- `/organizer/events/:eventId/attendees`: confirmed booking account IDs from `GET /events/users/:eventId`; the API does not return attendee names or contacts.
- Delete uses `DELETE /events/removeEventById/:eventId` with confirmation. Events with held or confirmed tickets cannot be deleted.

Organizer navigation contains only **Manage events**; customer catalog links are absent from both desktop/mobile navigation and the organizer footer. Selecting an event name opens its edit form.

The optional **Bookings open** field sets the opening date and time in **India time (IST)**. Editing preserves an existing opening time; clearing the field opens booking immediately. BookingService forwards `bookingOpen` and `bookingAvailableFrom` from EventService. Customers see the scheduled opening in event cards and details, and cannot hold seats before opening. Existing events without an opening time remain immediately bookable.

The workspace deliberately manages the shared catalog, not organizer-owned events. EventService validates JWTs locally and restricts create/update/delete to `ORGANIZER` or `ADMIN`. Unsaved form navigation asks before discarding details; failures preserve the draft. Successful saves return to the same catalog search.

## Configuration

The adapters live in `src/api/index.js`. Defaults work without an `.env` file. Copy `.env.example` to `.env` for overrides, then restart Vite.

- `VITE_API_BASE_URL=/api`: browser API prefix.
- `API_PROXY_TARGET=http://localhost:8000`: gateway URL for Vite development/preview.
- `API_PROXY_MODE=services`: optional development mode that routes directly to ports `8081–8083` when the gateway is unavailable. Booking authentication and ownership checks still run in BookingService.
- BookingService supports `event.service.url`; EventService supports `booking.service.url`. BookingService does not call UserService for booking requests.
- Set the same `JWT_SECRET` in UserService, BookingService, and EventService. Restart EventService after adding its JWT dependencies; sign in again after upgrading to tokens containing `userId`.

For a production static deployment, configure the hosting reverse proxy to forward `/api/*` to the gateway with `/api` stripped. Vite's development proxy does not run inside a built `dist` folder. Each backend still needs a reachable PostgreSQL database. Booking actions enforce JWT authentication and ownership in BookingService. Internal inventory endpoints still require deployment isolation.

If services exit during startup with PostgreSQL SQL state `08001` / `EOFException`, check the Render database status, external connection access, and each service's `spring.datasource.*` configuration. The EventService and UserService endpoints were updated on 31 October 2026; read-only connection checks then passed for all three databases. Passwords are supplied through ignored `database-local.properties` files or environment variables, as documented in the workspace README. The isolated integration suite below does not use those databases.

## Checks

- `npm run build`
- `npm run lint`
- `npm run test:integration`

The integration suite starts the actual User, Event, Booking, and Gateway applications and Vite, then runs browser and API checks. It uses separate ports (`18000`, `18081–18083`, `15173`) and isolated in-memory H2 databases through test-only profiles. It never needs the hosted PostgreSQL credentials. Services are shut down after the tests. Java, Maven, Node, and Microsoft Edge must be installed; the browser channel is configured in `playwright.config.js`.

Checks cover registration, JWT login and refresh, real events, availability, hold/confirm/cancel, restored seat counts, full-capacity holds, account isolation, invalid sessions, service errors, and Swagger documents. H2 verifies application wiring; PostgreSQL deployment connectivity and concurrency characteristics should also be tested in your deployment environment.
