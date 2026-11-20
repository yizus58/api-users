# api-users

Reactive API (Spring WebFlux + R2DBC/PostgreSQL) for users and mall centers ("centros comerciales"), with JWT login.

## Architecture (hexagonal)

```
com.nelumbo.webflux
├── domain/                 pure Java: User, Role, MallCenter, business exceptions
├── application/
│   ├── port/in/            use cases: LoginUseCase, ManageUsersUseCase, ManageMallCentersUseCase (+ commands)
│   ├── port/out/           UserRepositoryPort, MallCenterRepositoryPort, PasswordHasherPort, TokenProviderPort
│   └── service/            implementations of the use cases (no Spring)
└── infrastructure/
    ├── adapter/in/web/     routers, thin handlers, DTOs, WebMapper, RequestValidator, GlobalExceptionHandler
    ├── adapter/in/view/    Thymeleaf streaming demo (GET /user/reactive)
    ├── adapter/out/persistence/  R2DBC entities, repositories and adapters
    ├── adapter/out/security/     BCrypt (off the event loop) and JWT
    └── config/             wiring, security, database bootstrap, .env loading
```

`ArchitectureTest` (ArchUnit) fails the build if `domain` or `application` depend on Spring, R2DBC or `infrastructure`.

## Endpoints

| Method | Path | Who | Success |
|---|---|---|---|
| POST | `/auth/login` | public | 200 user + `accessToken` |
| GET | `/user/` | **ADMIN** | 200 list |
| GET | `/user/{id}` | **ADMIN or that user** | 200 user with `mall_centers` |
| POST | `/user/` | **ADMIN** | 200 created user (role SOCIO) |
| PUT | `/user/{id}` | **ADMIN or that user** | 200 |
| DELETE | `/user/{id}` | **ADMIN** (not itself) | 204; 409 if the user still owns mall centers |
| GET | `/user/reactive` | **ADMIN** | HTML, one user every 5 s |
| GET/POST/PUT/DELETE | `/mall-center/`, `/mall-center/{id}` | authenticated, see ownership | 200/201/204 |

### Mall center ownership

- An ADMIN sees and manages every mall center and may assign or reassign it to any existing user.
- A SOCIO lists only its own mall centers (`[]` when it has none), and may read, update or delete only its own.
  It may create mall centers only with its own id as `userId` and cannot hand one over to someone else.
- Someone else's mall center: 403 `{"error":"No tiene permisos para realizar esta operación."}` (same body as
  any other permission error). Unknown id: 404.
- `capacityLocals` is a positive whole number, as a string, optionally with a trailing `L` (`"100"`, `"100L"`).

### Deleting users

A user who still owns mall centers is **not** deleted: the API answers 409 with
"El usuario tiene centros comerciales asociados; reasígnelos o elimínelos antes de eliminar el usuario".
Mall centers are business data with their own lifecycle, so they are never deleted silently with their owner;
an admin reassigns them first (`PUT /mall-center/{id}` with another `userId`) or deletes them. The foreign key
`mall_centers.user_id` backs this up: if a mall center is created between the check and the delete, the violation
is reported as the same 409, never as a 500. An admin cannot delete its own account (409), so the system
cannot be left without the seeded admin by mistake.

Errors: business and validation errors return the status and the message as plain text (400 validation, 401
bad credentials, 404 not found, 409 duplicate or user with mall centers); missing/invalid token 401, wrong role 403 (JSON `{"error": ...}`);
anything unexpected 500 `{"message":"An unexpected error occurred"}` without internals.
Login answers the same 401 "Credenciales incorrectas" for an unknown email and a wrong password, and runs one
BCrypt check in both cases so timing does not reveal registered emails.

Roles are stored in `users.role`: `ADMIN` (the seeded `admin@mail.com`) or `SOCIO` (users created through the API).
The role is read from the database on every request.

## Running

1. `cp .env.example .env` and fill it in (never commit `.env`).
2. `docker compose up -d` (PostgreSQL on port 5332) or point `DATABASE_URL` to your own server.
3. `./mvnw spring-boot:run` (JDK 21).

On startup the database is created if missing, `schema.sql` creates the tables (idempotent) and the admin user is
seeded with `ADMIN_PASSWORD`.

## Tests

`./mvnw test`. Tests that need PostgreSQL (`PersistenceAdaptersTest`, `ApiIntegrationTest`) use:

1. `TEST_POSTGRES_URL` (r2dbc URL; plus `TEST_POSTGRES_USERNAME` / `TEST_POSTGRES_PASSWORD`) if set. Use a throwaway
   database: the tests delete rows.
2. otherwise Testcontainers (`postgres:16-alpine`) if Docker is running;
3. otherwise they are reported as skipped.
