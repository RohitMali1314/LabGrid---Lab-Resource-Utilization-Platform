# LabGrid security audit and remediation — 2027-01-02

## Changes committed on security/audit-fixes-2027-01

- Booking reads and management actions now check the actor's institution against the equipment's department institution. Students/researchers can only read/cancel their own bookings. System admins retain global access.
- Billing routes now have method-level role checks. Bill reads and cancel/delete actions check institution ownership. Manual payment status changes and cross-institution cost-allocation routes are restricted to SYSTEM_ADMIN until a verified payment provider workflow exists.
- Repeated failed password logins are throttled after five failures for 15 minutes per normalized account email.
- Public registration DTO no longer accepts roleId or institutionId/institutionName. Role changes through user management are restricted to SYSTEM_ADMIN.
- SystemAdminController has an explicit method-level role check.
- Chart CSS rendering no longer uses dangerouslySetInnerHTML; chart IDs, config keys and color tokens are constrained.

## Checklist

| # | Control | Status | Evidence / limitation |
|---|---|---|---|
| 1 | XSS | PASS WITH SCOPE LIMIT | React escapes text; only former HTML sink was chart CSS and it has been removed. Full browser penetration testing still required. |
| 2 | IDOR | FIXED IN CODE | Booking detail/list/status/action routes check ownership or same-institution equipment access. Billing detail/list/cancel/delete check institution. |
| 3 | Admin routes | FIXED IN CODE | URL rules in SecurityConfig plus method-level guard on SystemAdminController. Billing has explicit method guards. |
| 4 | Browser secrets | NO SECRET FOUND IN SCAN | No NEXT_PUBLIC_ or common payment-secret patterns found by repository code search. VITE_ config is public by design; verify production bundle and rotate any exposed credentials. |
| 5 | Prompt injection | NOT APPLICABLE IN INSPECTED LABGRID CODE | No AI tool/action/refund integration identified. |
| 6 | Mass assignment | FIXED IN CODE | RegisterRequest removes roleId/institutionId fields; role promotion through UserController is system-admin only. |
| 7 | Client-trusted prices | PASS IN INSPECTED BILLING FLOW | BillingService calculates duration, hourly rate, GST and total from server-side booking/equipment data. |
| 8 | Webhook signature | NOT APPLICABLE / NOT FOUND | No payment webhook endpoint identified. Manual pay endpoint is system-admin only; this is not a payment provider integration. |
| 9 | Coupon abuse | NOT APPLICABLE | No coupon subsystem identified. |
| 10 | Negative/zero quantities | PASS FOR BOOKING DURATION | BookingService rejects null, zero and reversed time ranges; duration-derived billing rejects <=0 minutes. No separate quantity field found. |
| 11 | Login rate limit | PARTIAL FIX | Five failed attempts lock an email for 15 minutes in-process. This is not distributed across multiple app instances; use shared Redis/database throttling before horizontal scaling. |
| 12 | SQL/NoSQL injection | PASS IN INSPECTED QUERIES | Dynamic user input is not interpolated into inspected JPQL/native SQL; parameters are bound. Continue reviewing new repository queries. |
| 13 | Secrets in git history | NOT VERIFIED | Current code search did not find common secret patterns. Full history scan with gitleaks/trufflehog and rotation is still required. |
| 14 | File uploads | NOT APPLICABLE / NOT FOUND | No MultipartFile upload handler found in code search. Recheck if upload functionality is added. |

## Important deployment notes
- Do not merge until CI/build and integration tests pass.
- Login throttling is per-instance; configure shared state for production multi-instance deployments.
- Payment state changes must be wired to a provider webhook with signature verification before exposing user-facing payment completion.
- Full git-history secret scanning was not performed by this static review.
- The audit is not a substitute for a runtime penetration test.
