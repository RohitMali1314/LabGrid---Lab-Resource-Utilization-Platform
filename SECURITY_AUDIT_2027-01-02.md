# Security audit — 2027-01-02

## Scope and status
Initial static review of the default branch. This is not a penetration test or runtime certification. Findings below require remediation and regression testing.

## Confirmed high-priority findings

1. **IDOR / tenant isolation — FAIL**
   - File: `Backend/Lab-Resource-Utilization-Platform/src/main/java/com/project/Lab/Resource/Utilization/Platform/controller/BookingController.java`
   - Method: `getBookingById` (approximately lines 76–84).
   - Students/researchers are owner-scoped, but staff roles can read any booking ID without checking institution ownership.
   - Fix: resolve actor institution and booking's equipment/institution ownership; enforce same-institution access for non-system-admin staff. Apply the same policy to all booking list/status and mutation endpoints, preferably in a service-level authorization helper.

2. **Admin access — PARTIAL PASS**
   - File: `.../security/SecurityConfig.java` has explicit `/api/system-admin/**` role matching and `@EnableMethodSecurity`.
   - File: `.../controller/SystemAdminController.java` has no method annotation, but URL-level rule protects it.
   - Fix: retain deny-by-default; add method-level `@PreAuthorize("hasRole('SYSTEM_ADMIN')")` to every system-admin controller method as defense in depth. Audit all other controllers too.

3. **Mass assignment — PARTIAL PASS**
   - File: `.../dto/RegisterRequest.java` contains `roleId`, `requestedRole`, `institutionId`, and `institutionName`.
   - File: `.../service/AuthService.java`, `register`: current logic limits a supplied roleId to STUDENT, assigns the demo institution server-side, and stores privileged requested roles pending approval. No direct privilege escalation was established in this path.
   - Fix: remove unused institution fields and client-controlled roleId; use an explicit registration DTO and server-side role assignment. Keep role approval separate and audited.

4. **Login rate limiting — FAIL**
   - File: `.../service/AuthService.java`, `login`: password verification has no visible per-account/IP throttling or lockout.
   - Fix: distributed rate limiter (Redis/database-backed), generic errors, progressive backoff and monitoring. Do not rely on in-memory counters in a multi-instance deployment.

5. **Billing authorization / business actions — REVIEW REQUIRED**
   - File: `.../controller/BillingController.java`: methods have no method-level annotations.
   - File: `.../security/SecurityConfig.java`: broad `/api/billing/**` route rules are currently the effective access gate.
   - Fix: add explicit method-level roles and tenant/ownership checks for invoice reads, payment state changes, deletes and cost allocation operations. Payment state must only be changed by a trusted payment provider flow; no signed webhook implementation was identified in the inspected controller.

## Checklist disposition

| # | Control | Result | Evidence / next action |
|---|---|---|---|
| 1 | XSS | PARTIAL PASS | React escapes text by default; verify no unsafe HTML sinks in all routes/components and validate rich text if added. |
| 2 | IDOR | FAIL | Booking details are not institution-scoped for staff; see above. |
| 3 | Admin routes | PARTIAL PASS | Spring Security has role matchers; add method-level checks and test every admin endpoint. |
| 4 | Browser secrets | NOT VERIFIED | VITE_ values are public by design; scan built assets and deployment configuration for actual secrets. |
| 5 | Prompt injection/actions | N/A / NOT VERIFIED | No AI action/refund integration identified in inspected backend. |
| 6 | Mass assignment | PARTIAL PASS | Registration service constrains role but DTO exposes unnecessary fields; narrow DTO. |
| 7 | Client-trusted prices | NOT VERIFIED | Billing service computes invoice from equipment/hour data; inspect all cost-allocation inputs and mutation paths. |
| 8 | Webhook signatures | N/A / NOT VERIFIED | No payment webhook endpoint identified. |
| 9 | Coupon limits | N/A | No coupon subsystem identified. |
| 10 | Quantity validation | NOT VERIFIED | Inspect every quantity/duration endpoint and enforce positive bounded values server-side. |
| 11 | Login rate limits | FAIL | No visible throttling/lockout in AuthService.login. |
| 12 | SQL/NoSQL injection | PARTIAL PASS | Spring Data JPA repository methods and parameterized JPQL observed; inspect all dynamic filters before sign-off. |
| 13 | Secrets in git/history | NOT VERIFIED | Current templates use placeholders; full commit-history secret scan not completed. Rotate any exposed credentials. |
| 14 | Upload validation | N/A / NOT VERIFIED | No upload endpoint identified in inspected controller set; confirm full route tree and storage configuration. |

## Required verification before production
- Add integration tests for cross-user and cross-institution booking/invoice access.
- Test unauthenticated and wrong-role requests against every admin and billing route.
- Run a full-history secret scanner (e.g. gitleaks) and rotate any exposed keys.
- Review all upload routes, if any, and enforce MIME sniffing, extension allowlists, size limits, random storage names and non-executable storage.
- Verify login throttling with concurrent requests and multi-instance deployment.
- Run backend tests and deploy only after review.
