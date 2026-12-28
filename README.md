# E-Tour — Tour Booking Web Application

A B2C tour browsing and booking portfolio application built with React, Java, Spring Boot REST APIs, Hibernate/JPA, MySQL and Maven.

## Features

- Browse 11 demo destinations, open a trip to view its photo gallery and current availability, and save favorites in your browser.
- Search by destination prefix, filter by budget and availability, and sort by price or duration.
- Reserve seats with your name, email, and group size. The confirmation includes a reference and the server-calculated total.
- Server-side price calculation and transactional capacity checks with pessimistic row locking.
- Seed data, structured API errors and responsive layout.
- Automated backend integration tests and GitHub Actions build configuration.

## Architecture

```mermaid
flowchart LR
  UI[React UI] -->|REST JSON| API[Spring REST controllers]
  API --> S[Service layer]
  S --> R[Spring Data JPA repositories]
  R --> DB[(MySQL)]
```

Tour search uses bounded pages, database filtering and indexed destination and price columns. A prefix search avoids leading wildcards; the actual query plan depends on MySQL collation, data distribution and optimizer decisions. No performance benchmark is claimed. Booking uses one transaction to lock the tour row, check available seats, decrease availability and persist the booking.

## Run locally

Prerequisites: Java 17+, Maven 3.9+, Node.js 22+, and Docker with Compose (or a local MySQL 8 database).

1. From the project root, start MySQL:

   ```bash
   docker compose up -d
   docker compose ps
   ```

   Wait until MySQL is healthy. Alternatively create the `etour` database and configure the credentials via environment variables.

2. In a terminal, start the backend:

   ```bash
   cd backend
   mvn spring-boot:run
   ```

3. In another terminal, start the frontend:

   ```bash
   cd frontend
   npm ci
   npm run dev
   ```

4. Open http://localhost:5173. The API runs on http://localhost:8080; Vite proxies local API requests to it.

Development configuration: `DB_URL`, `DB_USER`, `DB_PASSWORD`, and `SEED_DATA` can be overridden with environment variables. The sample credentials are for local development only. Hibernate updates the development schema automatically.

## API examples

| Method | Endpoint | Description |
| --- | --- | --- |
| GET | /api/tours | Search and paginate tours |
| GET | /api/tours/{id} | Read current trip details and availability |
| GET | /api/session | View your current account and administrator access |
| POST | /api/signup | Create an account and issue a bearer token |
| POST | /api/signin | Verify your E-Tour credentials and issue a bearer token |
| POST | /api/logout | Revoke the current bearer token |
| POST | /api/bookings | Reserve seats after an approved demo payment |
| GET | /api/bookings | List your own bookings, 20 per page |
| GET | /api/bookings/{reference} | Track one of your own bookings by reference |
| GET | /api/destinations | Read destination details and ordered galleries from the database |
| POST | /api/admin/destinations | Create a destination as an administrator |
| PUT | /api/admin/destinations | Update a destination’s region, theme, or gallery as an administrator |
| POST | /api/admin/tours | Publish a tour as an administrator |

```bash
curl "http://localhost:8080/api/tours?destination=Go&maxPrice=15000&available=true&page=0&size=9"
```

## Customer accounts, demo payments, and administration

1. Restart Spring Boot and Vite, then visit `http://localhost:5173`. Select **Sign in → Create an account** and enter your name, email, and a password of at least 12 characters. Registration signs you in immediately. Use **My bookings → Sign out** to end your session.
2. To grant administrator access, copy your **Account ID** from **My bookings**. Set `ETOUR_ADMIN_SUBJECTS` to that ID in the Spring Boot environment and restart the backend. Use a comma-separated list for multiple administrators. The footer’s **Manage catalog** link opens the forms to create a destination and publish a tour for it.

E-Tour stores password hashes using Spring Security's BCrypt encoder. Older account records and their bookings are retained separately. New registrations are assigned their own account ID.

At checkout, choose an approved or declined demo payment. Approval and reservation commit together. Declining leaves inventory unchanged. The gateway does not request card details or charge money. **My bookings** shows reservations created by the signed-in account. Pre-account bookings stay in MySQL and are not automatically assigned by email.

Sign-up and sign-in return `accessToken`, `tokenType` (`Bearer`), and `expiresAt`. Tokens last eight hours. The app keeps the token for the current browser tab and sends it in the `Authorization` header. Signing out revokes that token. Other signed-in tabs or clients may hold their own tokens.

To track a booking in Postman, sign in and then copy the returned `accessToken` into the second request. Replace the sample email, password, and booking reference with your own values. Do not share your token.

```bash
curl --request POST 'http://localhost:5173/api/signin' --header 'Content-Type: application/json' --data '{"email":"you@example.com","password":"your-password"}'

curl --request GET 'http://localhost:5173/api/bookings/YOUR_BOOKING_REFERENCE' --header 'Authorization: Bearer YOUR_ACCESS_TOKEN'
```

Booking creation requires the bearer token, an `Idempotency-Key` UUID, and `X-Demo-Payment: APPROVED` or `DECLINED`. Retrying an approved booking with the same key and booking details returns the original reference. Admin writes require a bearer token for an administrator.

## Tests and builds

```bash
cd backend
mvn test
```

```bash
cd frontend
npm ci
npm run build
```

Tests use H2 for local integration checks. MySQL-specific concurrency and query planning require further testing against MySQL.

## Publish on GitHub

Create an empty repository named `e-tour`, then run from this directory:

```bash
git init
git add .
git commit -m "Initial E-Tour portfolio application"
git branch -M main
git remote add origin https://github.com/YOUR_USERNAME/e-tour.git
git push -u origin main
```

Use your own GitHub username. Add a license of your choice before distributing under an open-source license.

## Deployment and imagery

Serve `frontend/dist` from an HTTPS host and forward `/api/*` and the `Authorization` header on the same origin to Spring Boot. Vite's proxy is for local development and preview. Set `ETOUR_API_TARGET` before starting Vite to point the local proxy to a different backend.

The demo catalog and the photo-style destination imagery are generated. Destination details and gallery URLs are stored in MySQL. The bundled demo JPEGs live in `frontend/public/destinations`. The optional seed inserts missing destination metadata and preserves edits on existing destination records. Administrators can add or edit a region, theme, and up to six gallery images through **Manage catalog**, using HTTPS image URLs or paths to bundled destination images. The first gallery image is the cover.

With `SEED_DATA=true`, restarting Spring Boot adds the Darjeeling, Rishikesh, Mysuru, Jaisalmer, and Hampi packages to an existing demo database. Existing tours and bookings are preserved.

Before taking public reservations, configure private database access and managed secrets, disable demo seeding, and adopt versioned schema migrations. Public booking also needs abuse controls, customer-data handling, and monitoring. Use demo contact details in local testing.
