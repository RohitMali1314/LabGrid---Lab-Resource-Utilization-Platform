<div align="center">

# LabGrid

### Lab Resource Utilization Platform

**Book smarter. Utilize better.**

A full-stack laboratory management platform that connects equipment discovery, reservations, approvals, maintenance, utilization analytics and institutional billing in one workspace.

[![Java 17](https://img.shields.io/badge/Java-17-E76F00?style=flat-square)](Backend/Lab-Resource-Utilization-Platform/pom.xml)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.16-6DB33F?style=flat-square)](Backend/Lab-Resource-Utilization-Platform/pom.xml)
[![React](https://img.shields.io/badge/React-19-087EA4?style=flat-square)](package.json)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-Neon-336791?style=flat-square)](DEPLOYMENT.md)
[![LabGrid CI](https://github.com/RohitMali1314/LabGrid---Lab-Resource-Utilization-Platform/actions/workflows/labgrid-ci.yml/badge.svg)](https://github.com/RohitMali1314/LabGrid---Lab-Resource-Utilization-Platform/actions/workflows/labgrid-ci.yml)

**[Live application](https://lab-grids.vercel.app/)** · **[Interactive role preview](https://lab-grids.vercel.app/#role-demo)** · **[Create an account](https://lab-grids.vercel.app/register)** · **[Backend health](https://labgrid-api.onrender.com/api/health)**

Developed as part of my **Infosys Springboard Internship** and subsequently enhanced into a deployed portfolio project.

</div>

## The problem

Shared laboratory equipment is often managed through spreadsheets, handwritten registers or disconnected booking tools. This can lead to conflicting reservations, idle equipment, missed maintenance, unclear approval authority and limited visibility into operating costs.

LabGrid brings the full workflow into one application. Students and researchers can request access to instruments; technicians and managers can coordinate their availability and maintenance; institutional teams can review utilization, billing and reports.

## Problems mapped to solutions

| Problem | LabGrid solution |
| :--- | :--- |
| Equipment discovery across multiple laboratories | Searchable inventory with equipment photographs, categories, serial numbers, status and hourly rates |
| Conflicting schedules and manual approvals | Booking calendar, server-side overlap validation, requests, approvals and status tracking |
| Equipment misidentification | Downloadable QR asset labels linked to equipment records |
| Missed maintenance and calibration | Maintenance work orders, technician assignments, due-date tracking and calibration views |
| Limited visibility into resource usage | Booking-density heatmaps, utilization trends, peak-hour and departmental analytics |
| Unclear billing and resource-sharing costs | Booking-based invoices, cost allocation, shared-resource workflows and payment-status records |
| Different responsibilities across a campus | Seven role-specific workspaces and backend-enforced access controls |
| Difficult operational reporting | Equipment, bookings and maintenance exports in CSV, Excel and PDF |

## Equipment catalogue

The demo catalogue contains **60 illustrative equipment records across six laboratory categories**: Chemistry, Computer Science, Cyber Security, Electronics, Mechanical and Robotics. The catalogue uses the original serial-labelled equipment images in this repository.

<table>
<tr>
<td align="center"><img src="public/equipment/CHEM005.jpg" alt="Magnetic stirrer, asset CHEM005" width="175" /><br/><b>Magnetic stirrer</b><br/><sub>CHEM005</sub></td>
<td align="center"><img src="public/equipment/COMP005.jpg" alt="Multifunction laser printer, asset COMP005" width="175" /><br/><b>Multifunction laser printer</b><br/><sub>COMP005</sub></td>
<td align="center"><img src="public/equipment/ROBO004.jpg" alt="3D printer, asset ROBO004" width="175" /><br/><b>3D printer</b><br/><sub>ROBO004</sub></td>
</tr>
</table>

> The public workspace uses fictional institution and sample laboratory data. Equipment descriptions, rates and demo invoices are illustrative, not verified institutional purchasing records or commercial invoices.

## Seven role-based workspaces

| Role | Primary responsibilities |
| :--- | :--- |
| Student | Browse equipment, request bookings, track personal reservations and utilization |
| Researcher | Reserve instruments for experiments, monitor booking history and waitlists |
| Lab Technician | Coordinate equipment usage, update booking states and handle maintenance/calibration |
| Lab Manager | Review reservations, manage lab operations, monitor utilization and export reports |
| Department Head | Review departmental demand, approve requests and examine analytics and costs |
| Institution Admin | Manage institution users and equipment, resource sharing, billing and cost allocations |
| System Admin | Administer users, approve privileged role requests and oversee system operations |

**How to explore:** the [public role preview](https://lab-grids.vercel.app/#role-demo) demonstrates all seven workflows without requiring an account or granting staff privileges. For real authenticated access, register as a Student or Researcher. Other roles can be requested during registration, but approval by a System Admin is required before those privileges are assigned. The user must sign in again after an approved role change.

## How a booking works

```mermaid
flowchart LR
    A[Browse equipment] --> B[Request a time slot]
    B --> C[Validate availability and conflicts]
    C --> D[Pending]
    D -->|Authorized approval| E[Approved]
    D -->|Reject| F[Rejected]
    D -->|Cancel| G[Cancelled]
    E -->|Start session| H[In use]
    E -->|Mark no-show| I[No-show]
    E -->|Cancel| G
    H -->|Complete session| J[Completed]
    J --> K[Record actual usage and attempt invoice generation]
```

The backend validates the requested time range and checks existing reservations within a transaction. A pessimistic write lock on the equipment record serializes booking creation for the same instrument. Conflicting requests return HTTP `409 Conflict`. Usage tracking and invoice generation are connected to the completion workflow.

## System architecture

```mermaid
flowchart TD
    U[Students, researchers and authorized staff] --> F[React + TypeScript / TanStack Start]
    F -->|HTTPS REST + JWT| A[Spring Boot REST API]
    A --> S[Spring Security / role-based authorization]
    S --> L[Service layer / workflow logic]
    L --> R[Spring Data JPA / Hibernate]
    R --> D[(PostgreSQL / Neon)]
    L --> N[Persisted notifications]
    N -->|WebSocket / STOMP| F
    L -. Optional event processing .-> K[Apache Kafka]
    L -. Optional configured delivery .-> M[Email / SMS integrations]
```

The Java backend follows a layered structure, with controllers, DTOs, services, repositories, entities and security configuration. The frontend uses file-based routing, service modules for HTTP requests, reusable UI components and role-specific navigation.

## Technology stack

| Layer | Technologies |
| :--- | :--- |
| Frontend | React 19, TypeScript, Vite, TanStack Start / Router, Tailwind CSS 4, Radix UI |
| Data visualization & UI | Recharts, booking calendar, QRCode, Lucide icons |
| API & business logic | Java 17, Spring Boot 3.5.16, REST APIs, Bean Validation |
| Authentication | Spring Security, JWT (JJWT), BCrypt; optional Google Sign-In |
| Persistence | PostgreSQL, Spring Data JPA, Hibernate |
| Notifications | Database-backed notifications, WebSocket / STOMP; optional Kafka, SMTP and Twilio |
| Reports | CSV, Apache POI (Excel), iText (PDF); browser print / PDF for invoice previews |
| Testing & build | JUnit / Spring Boot Test, Spring Security Test, Node test runner, Maven, npm |
| Deployment | Vercel (frontend), Render (Dockerized backend), Neon (PostgreSQL), GitHub Actions (CI) |

The hosted free-tier configuration does not require Kafka, email, SMS or Google Sign-In. Those integrations require their own service configuration; they should not be assumed to be active in the public demo.

## Selected REST API endpoints

| Method | Endpoint | Purpose |
| :--- | :--- | :--- |
| `GET` | `/api/health` | Application health |
| `GET` | `/api/ready` | Backend and database readiness |
| `POST` | `/api/auth/register` | Register an account or request a role |
| `POST` | `/api/auth/login` | Authenticate and obtain a LabGrid JWT |
| `GET` | `/api/auth/me` | Retrieve the signed-in user |
| `GET` | `/api/equipment` | Browse authenticated inventory |
| `POST` | `/api/bookings` | Request an equipment booking |
| `GET` | `/api/bookings/my-bookings` | View personal bookings |
| `PUT` | `/api/bookings/{id}/approve` | Approve a request (authorized roles) |
| `PUT` | `/api/bookings/{id}/complete` | Complete an active equipment session |
| `GET` | `/api/analytics/heatmap/monthly` | Monthly booking heatmap |
| `GET` | `/api/utilization/summary` | Utilization summary |
| `GET` | `/api/maintenance` | View maintenance records (authorized roles) |
| `GET` | `/api/reports/export/equipment/pdf` | Export equipment PDF (authorized roles) |
| `GET` | `/api/billing` | Review billing records (authorized roles) |
| `PUT` | `/api/users/{id}/role-request` | Admin review of a privileged role request |

Protected endpoints require `Authorization: Bearer <JWT>` and the appropriate role. See the [backend controllers](Backend/Lab-Resource-Utilization-Platform/src/main/java/com/project/Lab/Resource/Utilization/Platform/controller) for the full API implementation.

## Repository structure

```text
LabGrid---Lab-Resource-Utilization-Platform/
├── src/
│   ├── routes/                      # Public pages and role-specific workspaces
│   ├── components/                  # Tables, calendars, QR labels, charts, UI
│   ├── services/                    # REST requests and backend-readiness logic
│   ├── hooks/                       # Data fetching and reusable hooks
│   └── lib/                         # Authentication, permissions, theme, utilities
├── public/equipment/                # Equipment photographs
├── Backend/Lab-Resource-Utilization-Platform/
│   ├── src/main/java/               # Spring Boot application and backend layers
│   ├── src/main/resources/          # Environment-driven application config
│   ├── src/test/java/               # Backend regression and smoke tests
│   ├── Dockerfile
│   ├── pom.xml
│   └── .env.example
├── tests/backend-readiness.test.mjs # Frontend readiness regression tests
├── .github/workflows/labgrid-ci.yml # Build and PostgreSQL-backed CI
├── .env.example                     # Frontend configuration template
├── render.yaml                      # Render deployment blueprint
└── DEPLOYMENT.md                    # Hosting and configuration notes
```

## Run locally

Prerequisites: Java 17, Maven (or the included Maven wrapper), Node.js 22+, npm and a PostgreSQL instance. Create a local `labgrid` database and a database role with permission to create and modify the application's tables.

Clone the repository:

```bash
git clone https://github.com/RohitMali1314/LabGrid---Lab-Resource-Utilization-Platform.git
cd LabGrid---Lab-Resource-Utilization-Platform
```

### 1. Start the backend

In a terminal, set your own values using the [backend environment template](Backend/Lab-Resource-Utilization-Platform/.env.example). Spring Boot reads process environment variables; copying an `.env` file alone does not load them automatically.

| Variable | Purpose |
| :--- | :--- |
| `DB_URL` | JDBC PostgreSQL URL, e.g. `jdbc:postgresql://localhost:5432/labgrid` |
| `DB_USER` | Your database role |
| `DB_PASSWORD` | Your database role's private password |
| `JWT_SECRET` | Newly generated random signing secret, at least 32 bytes |
| `FRONTEND_ORIGINS` | Allowed frontend origin, e.g. `http://localhost:5173` |
| `LABGRID_DEMO_ENABLED` | Set to `true` to initialize the fictional institute and demo inventory |
| `LABGRID_ADMIN_EMAIL`, `LABGRID_ADMIN_PASSWORD` | Optional private demo-admin bootstrap configuration; do not publish |
| `LABGRID_KAFKA_ENABLED`, `LABGRID_EMAIL_ENABLED` | Leave `false` unless those integrations are configured |

Once your environment is configured, launch the service:

```bash
cd Backend/Lab-Resource-Utilization-Platform
./mvnw spring-boot:run
```

On Windows PowerShell, use `.\mvnw.cmd spring-boot:run` instead. The backend uses port `8080` by default. Check `http://localhost:8080/api/ready` before signing in.

### 2. Start the frontend

Open another terminal from the repository root:

```bash
cp .env.example .env.local
npm ci
npm run dev -- --port 5173
```

On Windows, `Copy-Item .env.example .env.local` replaces the `cp` command. Set `VITE_API_BASE_URL=http://localhost:8080` in `.env.local`, with no trailing slash. Open [http://localhost:5173](http://localhost:5173).

If Google Sign-In is desired, configure matching `VITE_GOOGLE_CLIENT_ID` and `GOOGLE_CLIENT_ID` values on the frontend and backend, respectively. No OAuth client is required for email-and-password login.

### 3. Run checks

```bash
# Frontend — run from the root
npm ci
node --experimental-strip-types --test tests/backend-readiness.test.mjs
npm run build

# Backend — with PostgreSQL and the backend environment configured
cd Backend/Lab-Resource-Utilization-Platform
./mvnw test
```

The [LabGrid CI workflow](.github/workflows/labgrid-ci.yml) runs the Vercel-targeted frontend build, readiness regression tests, the PostgreSQL-backed Spring Boot tests, and Maven packaging. Backend tests cover deployment smoke behaviour, JWT handling and the demo catalogue. Workflow status is visible in the CI badge above.

## Deployment and engineering notes

| Service | Platform | URL |
| :--- | :--- | :--- |
| Frontend | Vercel | [lab-grids.vercel.app](https://lab-grids.vercel.app/) |
| Java backend | Render | [Health](https://labgrid-api.onrender.com/api/health) · [Readiness](https://labgrid-api.onrender.com/api/ready) |
| Database | Neon PostgreSQL | Private connection configured in the backend environment |

The free Render backend may sleep after inactivity. LabGrid starts a read-only readiness probe on authentication screens and waits for the application and database to be ready before submitting login or registration. Concurrent auth requests share the readiness check; there is no scheduled paid keepalive. Initial startup may take a few minutes.

See [DEPLOYMENT.md](DEPLOYMENT.md) for deployment settings. The public deployment is a portfolio demonstration, not an institution's production management system.

## Security & configuration

- Spring Security checks authentication and role permissions at the API level; frontend visibility is not a substitute for authorization.
- Passwords are hashed with BCrypt and the JWT signing key is supplied through server-side environment variables. Privileged role assignment requires an administrator's approval.
- CORS origins are explicitly configured, and the backend database is not exposed to the browser.
- Keep real passwords, signing keys, database URLs containing credentials and private admin details in local environment variables or the hosting platform's secret settings. Commit only template files, not personal `.env` files.
- For a production deployment, review tenant-level authorization, database migrations, audit coverage, secret rotation, monitoring and backup policies before using real institutional data.

## Project journey

LabGrid began as an eight-week internship project exploring how shared scientific equipment could be managed through a centralized application. I developed the core Java backend and integrated it with the React frontend, then extended the platform with role-specific workflows, richer equipment discovery, calendar and reporting features, and cloud deployment.

The project helped me deepen my understanding of REST API design, database relationships, concurrency control, Spring Security, frontend-backend integration, automated testing and real-world deployment challenges.

**Author:** [Rohit Bhatu Mali](https://github.com/RohitMali1314) · Infosys Springboard Internship Project

Feedback, suggestions and issue reports are welcome through [GitHub Issues](https://github.com/RohitMali1314/LabGrid---Lab-Resource-Utilization-Platform/issues).
