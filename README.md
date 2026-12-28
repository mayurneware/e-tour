# E-Tour — Tour Booking Web Application

A B2C tour browsing and booking portfolio application built with React, Java, Spring Boot REST APIs, Hibernate/JPA, MySQL and Maven.

## Features

- Browse tour packages with destination, duration, price and remaining availability.
- Search by destination prefix, filter by price/availability and sort results.
- Book seats using validated name, email and guest count; receive a booking reference.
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
   npm install
   npm run dev
   ```

4. Open http://localhost:5173. The API runs on http://localhost:8080; Vite proxies local API requests to it.

Development configuration: `DB_URL`, `DB_USER`, `DB_PASSWORD`, and `SEED_DATA` can be overridden with environment variables. The sample credentials are for local development only. Hibernate updates the development schema automatically.

## API examples

| Method | Endpoint | Description |
| --- | --- | --- |
| GET | /api/tours | Search and paginate tours |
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

Booking responses: 201 Created, 400 invalid data, 404 unknown tour, 409 insufficient seats. No payment is processed and no email is sent.

## Tests and builds

```bash
cd backend
mvn test
```

```bash
cd frontend
npm install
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

## Scope

This is a newly generated portfolio implementation based on an E-Tour project description, not a recovered copy of an earlier project. It uses demo tour data and illustrated destination panels. For production, add authentication and authorization, idempotent booking requests, managed secrets, schema migrations, payment integration, accessibility improvements, monitoring, and load/concurrency tests. Do not enter real customer information into the demo.
