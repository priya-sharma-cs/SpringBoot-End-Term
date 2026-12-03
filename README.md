# RideOn Bike Taxi Dispatch

A small Spring Boot + React demo for rider bookings, captain dispatch, OTP ride starts,
and captain earnings. It is intentionally an unauthenticated college demo; do not expose
it to the public internet or use it for real payments.

## Run locally

Requirements: Java 24, Node.js 20+, and npm.

1. Start the API from this directory:

   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   The default profile uses an in-memory H2 database, so no database setup is needed.
   To use MySQL instead, create a `biketaxi` database and configure `DATABASE_URL`,
   `DATABASE_USERNAME`, and `DATABASE_PASSWORD`, then start with:

   ```powershell
   .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=mysql"
   ```

2. In another terminal, start the UI:

   ```powershell
   cd frontend
   npm install
   npm run dev
   ```

   Open `http://localhost:5173`. The API listens on `http://localhost:8080`.

The public OSRM endpoint is used for route estimates. Nominatim searches only when a
rider explicitly presses a place lookup button (one request per click, throttled to
one per second; no autocomplete). Set `OSRM_ENABLED=false` to
demonstrate the straight-line distance fallback without network access. The map uses
OpenStreetMap tiles; click the map to set pickup, destination, and simulated captain
coordinates.

## Demo flow

1. In **Captain**, register two captains.
2. In **Admin**, approve both captains.
3. In **Captain**, select each captain, update their location near the pickup, and set
   them available. (The first captain can stay selected for the next step.)
4. In **Rider**, register a rider, choose a pickup and destination, estimate the fare,
   then request a ride.
5. In **Captain**, accept the incoming offer. Both captains can attempt acceptance;
   the ride row is locked so only one assignment succeeds.
6. The rider's ride card displays the 4-digit OTP. Enter it in **Captain**, start the
   ride, then complete it.
7. Captain earnings and the admin dashboard show the settlement. Repeating completion
   does not create another ledger entry.

## Main API routes

- `POST/GET /api/riders`
- `POST/GET /api/captains`
- `PUT /api/admin/captains/{id}/approve` with `{"approved":true|false}`
- `PUT /api/captains/{id}/availability` with `{"availability":"AVAILABLE"}`
- `POST /api/captains/{id}/location`, `GET /api/captains/nearby`
- `POST /api/fares/estimate`
- `POST /api/rides`, `GET /api/rides/{id}`, `GET /api/rides/history?riderId={id}`
- `POST /api/rides/{id}/accept`, `/reject`, `/arrived`, `/start`, `/complete`, `/cancel`
- `GET /api/captains/{id}/offers`, `/rides/active`, and `/earnings`
- `GET /api/admin/dashboard`, `/rides`, and `/earnings`

Run backend tests with `.\mvnw.cmd test` and build the frontend with `npm run build`
from the `frontend` directory.
