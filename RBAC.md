# RBAC

## Database

- `roles` stores `CUSTOMER`, `STAFF`, and `ADMIN`.
- `permissions` stores individual access rights.
- `role_permissions` links roles to permissions.
- `users.role` references `roles.code`; each account has one role, matching the current application model.

Flyway seeds the roles, permissions, and assignments in `V2__create_roles_permissions.sql`.

| Permission | Customer | Staff | Admin |
|---|---:|---:|---:|
| `MOVIE_READ` | ✓ | ✓ | ✓ |
| `SCHEDULE_READ` | ✓ | ✓ | ✓ |
| `SEAT_READ` | ✓ | ✓ | ✓ |
| `BOOKING_HOLD` | ✓ |  |  |
| `PAYMENT_CREATE` | ✓ |  |  |
| `TICKET_READ_OWN` | ✓ |  |  |
| `TICKET_VERIFY` |  | ✓ |  |
| `MOVIE_MANAGE` |  |  | ✓ |
| `ROOM_MANAGE` |  |  | ✓ |
| `SCHEDULE_MANAGE` |  |  | ✓ |

Guest access is handled with `permitAll()` in Spring Security and is not stored as a database role.

## Endpoint authorization configured

- Public `GET`: `/v1/movies/**`, `/v1/schedules/**`, `/v1/rooms/*/seats`
- `BOOKING_HOLD`: `POST /v1/bookings/**`
- `PAYMENT_CREATE`: `POST /v1/payments/**`
- `TICKET_READ_OWN`: `GET /v1/tickets/me`
- `TICKET_VERIFY`: `POST /v1/tickets/verify`
- `MOVIE_MANAGE`: `/v1/admin/movies/**`
- `ROOM_MANAGE`: `/v1/admin/rooms/**`
- `SCHEDULE_MANAGE`: `/v1/admin/schedules/**`

JWT access tokens carry the account role and its permission codes in the `scope` claim. Spring Security maps those values directly to authorities.

To assign an existing account a role, update `users.role` to `CUSTOMER`, `STAFF`, or `ADMIN`. New registrations continue to receive `CUSTOMER`.
