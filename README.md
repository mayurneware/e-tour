# E-Tour — Tour Booking Web Application

A B2C tour browsing and booking portfolio application built with React, Java, Spring Boot REST APIs, Hibernate/JPA, MySQL and Maven.

## Features

- Browse destination imagery, open a trip to check current availability, and save favorites in your browser.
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
| POST | /api/bookings | Create a booking |

```bash
curl "http://localhost:8080/api/tours?destination=Go&maxPrice=15000&available=true&page=0&size=9"
```

Use a tour ID from the search response:

```bash
curl -X POST http://localhost:8080/api/bookings \
  -H 'Content-Type: application/json' \
  -d '{"tourId":1,"customerName":"Demo Traveller","email":"demo@example.com","guests":2}'
```

Booking responses include `201` for a reservation, `400` for invalid data, `404` for an unknown tour, and `409` for insufficient seats or a reused request key with different details. The optional `Idempotency-Key` header takes a UUID. Retry the same request with the same key to get its original booking reference without reserving additional seats. Keys are scoped to the tour. No payment is processed and no email is sent.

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

Serve `frontend/dist` from an HTTPS host and forward `/api/*` on the same origin to Spring Boot. Vite's proxy is for local development and preview. Set `ETOUR_API_TARGET` before starting Vite to point the local proxy to a different backend.

The demo catalog and the photo-style destination imagery are generated. The JPEGs are bundled locally in `frontend/public/destinations`.

Before taking public reservations, configure private database access and managed secrets, disable demo seeding, and adopt versioned schema migrations. Public booking also needs abuse controls, customer-data handling, and monitoring. Use demo contact details in local testing.
