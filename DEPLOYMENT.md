# LabGrid deployment (free-tier public workspace)
 
Architecture: Vercel serves the React/TanStack Start application; Render runs Java 17 Spring Boot in Docker; Neon hosts a dedicated PostgreSQL database. No shared database with another project.
 
## Backend
1. Create a free Render web service from this repository, with root directory `Backend/Lab-Resource-Utilization-Platform`, Docker runtime and health check `/api/health`. Alternatively use the included Render Blueprint. Confirm the plan is **Free**.
2. Set variables in the Render dashboard (never commit passwords):
 
| Key | Value |
| --- | --- |
| DB_URL | JDBC URL for the dedicated Neon database: `jdbc:postgresql://<host>/labgrid?sslmode=require` |
| DB_USER | Dedicated Neon database role |
| DB_PASSWORD | Neon database password |
| JWT_SECRET | Cryptographically random secret, minimum 32 bytes |
| FRONTEND_ORIGINS | Exact Vercel production URL, no trailing slash. Comma-separated if multiple allowed origins. |
| LABGRID_DEMO_ENABLED | true |
| LABGRID_ADMIN_EMAIL | Private admin account email (optional) |
| LABGRID_ADMIN_PASSWORD | Unique private admin password, at least 12 characters (optional) |
 
Do not reuse an old repository JWT secret. For demo mode, first startup creates seven roles, one fictional institute and six illustrative instruments. Public registration supports students and researchers. Other roles are requested, not assigned, at registration; only a system administrator can approve after independently verifying the applicant's identity and authority. Old access tokens cannot obtain the new role; users must sign in again. The admin account is only seeded when the private credentials are configured and its email does not already exist. No shared public admin credentials.
 
## Frontend
Import this repository into Vercel on Hobby, set `VITE_API_BASE_URL` to the backend HTTPS URL (no trailing slash), set install command to `npm ci`, and build with `npm run build`. The Vercel environment selects the Nitro Vercel deployment preset; Lovable's original workflow is preserved for other builds. Add the exact resulting frontend URL to Render's FRONTEND_ORIGINS. 
 
## Verify
- GET `/api/health` and `/api/ready` should both return UP.
- Register using fictional data, sign in, view inventory and submit a booking. A student must not be able to approve bookings or assign privileged roles.
- GitHub Actions runs the frontend Vercel build and backend PostgreSQL-backed integration tests. Local: set backend env values, then run `mvn test`; frontend: `npm ci` and `npm run build`.
 
## Limits
This is a portfolio demo, not a production system for real institution data. Free services may sleep or be quota-limited; first requests can be slow. Email, SMS, Kafka and Google sign-in are optional and remain off when unconfigured; persisted in-app notifications remain available. No verified email ownership or password reset is included. A real institutional rollout requires security and tenant-isolation review, rate limiting, migration policy, monitoring, backup, privacy and operational controls. Do not enter sensitive data or real credentials. 
