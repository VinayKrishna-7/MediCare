# MediCare

Hospital Appointment and Patient Management System built with Java 17, Spring Boot 3, Spring Security (JWT), Spring Data JPA, MySQL 8, and React.

[Live Demo]((https://medicare-frontend-fptk.onrender.com))

> Note: The demo is hosted on Render's free tier. If the service has been idle, the server automatically sleeps to conserve resources—please allow 30–50 seconds for the initial wake-up on your first visit. Once loaded, all features run normally.
## Tech Stack

- **Backend:** Java 17, Spring Boot 3, Spring Security (JWT), Spring Data JPA, Hibernate, MySQL 8, Swagger, JUnit 5, Mockito
- **Frontend:** React 18, Vite, React Router, Axios, Bootstrap 5
- **DevOps:** Docker, Docker Compose, Nginx

## Roles

- **Admin:** Hospital KPIs, doctor/staff onboarding, specialization management, user activation
- **Doctor:** Appointment schedule, weekly availability configuration, digital prescriptions
- **Patient:** Doctor search, conflict-free slot booking, prescription history, billing & payments
- **Receptionist:** Walk-in bookings, appointment reminders, billing & payment collection

## Quick Start

### Docker

```bash
docker compose up --build
```

- App: `http://localhost:3000`
- API: `http://localhost:8080`
- Swagger UI: `http://localhost:8080/swagger-ui.html`

### Deploy on Render (Frontend + Backend + PostgreSQL)

1. Push this repository to GitHub (includes `render.yaml`).
2. In the [Render Dashboard](https://dashboard.render.com), click **New +** -> **Blueprint**.
3. Connect the `MediCare` repository and click **Apply**.

Render automatically provisions:
- `medicare-db` (Managed PostgreSQL)
- `medicare-backend` (Docker Web Service with `render` profile)
- `medicare-frontend` (Static Site wired to the backend URL with SPA routing)

### Local Development

**Backend (H2 in-memory profile)**
```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

**Frontend**
```bash
cd frontend
npm install
npm run dev
```

## Demo Credentials

| Role | Email | Password |
|---|---|---|
| Admin | `admin@medicare.com` | `Admin@123` |
| Doctor | `doctor@medicare.com` | `Doctor@123` |
| Patient | `patient@medicare.com` | `Patient@123` |
| Receptionist | `receptionist@medicare.com` | `Recep@123` |

## Project Structure

```text
├── backend/     Spring Boot API & JUnit/Mockito tests
├── frontend/    React SPA
├── database/    MySQL 8 schema
├── docs/        Module guide & interview notes
├── postman/     Postman API collection
└── docker-compose.yml
```
