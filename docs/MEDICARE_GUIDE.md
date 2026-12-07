# MediCare — Complete Module-by-Module Guide & Interview Prep

This guide explains every module of **MediCare** in simple language: business requirements, implementation details, Java concepts, database relationships, API payloads, and interview questions.

---

## 1. Layered Architecture & Database ER Diagram

```text
React SPA (Bootstrap 5 + Axios)
        │  HTTP + Bearer JWT
        ▼
REST Controllers (@RestController, @Valid, @PreAuthorize)
        │  DTOs
        ▼
Service Layer (@Service, @Transactional, Business Rules)
        │  Entities
        ▼
Repository Layer (Spring Data JPA + Hibernate)
        │  JDBC / SQL
        ▼
MySQL 8 (12 Normalized Tables)
```

### Entity-Relationship Diagram

```mermaid
erDiagram
    ROLES ||--o{ USERS : assigns
    USERS ||--o| PATIENTS : extends
    USERS ||--o| DOCTORS : extends
    USERS ||--o{ NOTIFICATIONS : receives
    SPECIALIZATIONS ||--o{ DOCTORS : categorizes
    DOCTORS ||--o{ DOCTOR_AVAILABILITY : defines
    PATIENTS ||--o{ APPOINTMENTS : books
    DOCTORS ||--o{ APPOINTMENTS : attends
    APPOINTMENTS ||--o| PRESCRIPTIONS : generates
    PRESCRIPTIONS ||--o{ PRESCRIPTION_MEDICINES : contains
    APPOINTMENTS ||--o| BILLS : produces
    BILLS ||--o{ PAYMENTS : settles
```

---

## 2. Module 1: Authentication & Role-Based Security

- **Business Requirement:** Patients must self-register, while Admins, Doctors, and Receptionists authenticate securely. Every API endpoint must enforce role permissions.
- **Implementation:**
  - `AuthController` exposes `/api/auth/register` and `/api/auth/login`.
  - `AuthService` hashes passwords with `BCryptPasswordEncoder`, persists `User` + `Patient`, and generates a signed JWT via `JwtTokenProvider`.
  - `JwtAuthenticationFilter` (extends `OncePerRequestFilter`) reads `Authorization: Bearer <token>`, validates the signature, and sets `SecurityContextHolder`.
  - `SecurityConfig` sets `SessionCreationPolicy.STATELESS` and enables `@EnableMethodSecurity` (`@PreAuthorize`).
- **Key Java Concepts:** `OncePerRequestFilter`, `UserDetailsService`, `AuthenticationManager`, `BCryptPasswordEncoder`, HMAC-SHA256 (`SecretKey`), `Optional`.
- **Database Relationship:** `users.role_id -> roles.id` (`@ManyToOne`).
- **API Example:**
  - `POST /api/auth/login`
  - Request: `{"email":"patient@medicare.com","password":"Patient@123"}`
  - Response: `{"token":"eyJ...","tokenType":"Bearer","userId":7,"fullName":"Rahul Verma","email":"patient@medicare.com","role":"PATIENT","profileId":1}`
- **Interview Questions:**
  1. Why use stateless JWT instead of HTTP sessions in Spring Security?
  2. How does `BCryptPasswordEncoder` prevent rainbow-table attacks?
  3. What is the difference between `Authentication` (401) and `Authorization` (403)?

---

## 3. Module 2: Patient Management

- **Business Requirement:** Store patient demographics, blood group, allergies, emergency contacts, and medical history; allow patients to edit their own profile and staff to search patient records.
- **Implementation:** `PatientController` (`/api/patients/me`, `/api/patients`) delegates to `PatientService` and returns `PagedResponse<PatientDto>`.
- **Database Relationship:** `patients.user_id -> users.id` (`@OneToOne` with unique FK).
- **API Example:** `GET /api/patients?keyword=Rahul&page=0&size=10`
- **Interview Questions:**
  1. Why separate `users` and `patients` into two tables instead of one giant table?
  2. How does `@PreAuthorize("hasAnyRole('ADMIN','DOCTOR','RECEPTIONIST')")` work under the hood?

---

## 4. Module 3: Doctor & Specialization Management

- **Business Requirement:** Admins manage departments (`specializations`) and onboard doctors with license numbers, experience, and consultation fees. Doctors configure weekly working hours (`doctor_availability`) and slot duration (e.g., 30 mins).
- **Implementation:** `DoctorController` exposes public search (`/api/doctors`) with pagination and sorting, plus slot calculation (`/api/doctors/{id}/slots?date=YYYY-MM-DD`).
- **Database Relationships:** `doctors.user_id -> users.id` (`@OneToOne`), `doctors.specialization_id -> specializations.id` (`@ManyToOne`), `doctor_availability.doctor_id -> doctors.id` (`@OneToMany`, unique `(doctor_id, day_of_week)`).
- **Interview Questions:**
  1. How do you safely support sorting in Spring Data JPA without exposing invalid entity properties?
  2. What is the difference between `FetchType.LAZY` and `FetchType.EAGER`?

---

## 5. Module 4: Appointment Management & Double-Booking Prevention

- **Business Requirement:** Patients (or Receptionists on their behalf) book available slots, reschedule, or cancel. Two users must never book the same doctor at the same date and time.
- **Implementation:**
  - `AppointmentService.bookAppointment` is `@Transactional`.
  - It acquires a database row lock on the doctor (`doctorRepository.findByIdForUpdate(doctorId)` using `@Lock(LockModeType.PESSIMISTIC_WRITE)`), validates the slot matches `DoctorAvailability`, and checks `existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusNot(..., CANCELLED)`.
  - If taken, it throws `ConflictException` (HTTP `409 Conflict`).
- **Key Java Concepts:** `@Transactional`, `LockModeType.PESSIMISTIC_WRITE`, `LocalDate`, `LocalTime`, `Duration.between()`, custom `ConflictException` handled by `@RestControllerAdvice`.
- **Interview Questions:**
  1. How do you prevent race-condition double booking when two requests arrive in the same millisecond?
  2. Why not use a plain `UNIQUE(doctor_id, date, time)` constraint alone? *(Answer: A cancelled slot must remain in history while still allowing a new patient to book that freed slot.)*

---

## 6. Module 5: Prescription Management

- **Business Requirement:** Doctors issue digital prescriptions with diagnosis, notes, follow-up date, and one or more medicines (dosage, frequency, duration).
- **Implementation:** `Prescription` owns `List<PrescriptionMedicine>` via `@OneToMany(mappedBy = "prescription", cascade = CascadeType.ALL, orphanRemoval = true)`. Issuing a prescription automatically marks the appointment `COMPLETED` and sends a notification.
- **Interview Questions:**
  1. What does `cascade = CascadeType.ALL, orphanRemoval = true` do in JPA?
  2. How do you avoid infinite JSON recursion in bidirectional `@OneToMany` / `@ManyToOne` relationships? *(Answer: Map entities to DTOs in the service/mapper layer.)*

---

## 7. Module 6: Billing & Payment Management

- **Business Requirement:** Generate itemized bills (`consultationFee + medicineCharges + labCharges - discount + tax`) and accept full or partial payments (`CASH`, `CARD`, `UPI`, `INSURANCE`).
- **Implementation:** `BillingService` uses `BigDecimal` with `RoundingMode.HALF_UP` (never `double` for money!) and updates `BillStatus` (`UNPAID` -> `PARTIAL` -> `PAID`).
- **Interview Questions:**
  1. Why should financial amounts in Java use `BigDecimal` instead of `double` or `float`?
  2. How does `@Transactional` guarantee consistency when saving both `Payment` and updating `Bill.paidAmount`?

---

## 8. Module 7 & 8: Notifications & Admin Dashboard

- **Business Requirement:** Automatically notify users on bookings, reschedules, cancellations, prescriptions, and bills; provide hospital-wide KPIs and user activation toggles for Admins.
- **Implementation:** `NotificationService` saves targeted alerts; `AdminDashboardService` aggregates counts and `SUM(paidAmount)` queries from JPA repositories.
- **Interview Questions:**
  1. How would you scale notifications asynchronously in production? *(Answer: `@Async`, Spring Events, or Kafka/RabbitMQ + email/SMS worker.)*
  2. How does global exception handling (`@RestControllerAdvice`) improve REST API maintainability?
