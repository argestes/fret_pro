## Fret Pro

Fret Pro is a Kotlin and Compose Multiplatform app for exploring fretboards and
organizing song sections. The macOS desktop app remains local-first. A small
Ktor service adds private shared song projects without moving music calculations
or rendering off the client.

### Project layout

- `composeApp`: the shared Compose desktop/Wasm UI and client-side music model.
- `shared`: platform-neutral serializable API contracts and Ktor client. It has
  JVM, JavaScript, and Wasm targets so both Compose clients can use the same
  `ProjectApi` and `AdminApi` contracts.
- `server`: one Ktor modular monolith with PostgreSQL persistence.

The UI does not connect automatically or require the server yet, so its
local-first behavior remains unchanged.

### Run the macOS app

```bash
./gradlew :composeApp:run
```

### Run the web app

```bash
./gradlew :composeApp:wasmJsBrowserDevelopmentRun
```

The development server prints the local preview URL when it starts.

### Run the backend locally

The quickest path starts both PostgreSQL and the backend:

```bash
cp .env.example .env
docker compose up --build
```

The API is available at `http://localhost:8080` and the packaged web UI at
`http://localhost:8081`; verify the API with:

```bash
curl http://localhost:8080/health
```

For a faster development loop, start only PostgreSQL and run Ktor with Gradle:

```bash
docker compose up -d postgres
DATABASE_URL=jdbc:postgresql://localhost:5432/fretpro \
DATABASE_USER=fretpro \
DATABASE_PASSWORD=fretpro \
./gradlew :server:run
```

Flyway applies migrations automatically when the service starts. Environment
variables are:

| Variable | Default |
| --- | --- |
| `DATABASE_URL` | `jdbc:postgresql://localhost:5432/fretpro` |
| `DATABASE_USER` | `fretpro` |
| `DATABASE_PASSWORD` | `fretpro` |
| `DATABASE_POOL_SIZE` | `10` |
| `PORT` | `8080` |

Use secrets rather than the development defaults outside a local machine.

### API and collaboration model

All project routes require `Authorization: Bearer <token>`. Register or log in
through `/v1/auth/register` and `/v1/auth/login`.

| Method | Route | Purpose |
| --- | --- | --- |
| `GET` | `/v1/projects` | List the caller's current shared projects |
| `POST` | `/v1/projects` | Create a private project |
| `GET` | `/v1/projects/{id}` | Load one project snapshot |
| `PUT` | `/v1/projects/{id}` | Atomically save its title and ordered sections |
| `DELETE` | `/v1/projects/{id}` | Owner-only soft deletion |
| `DELETE` | `/v1/projects/{id}/members/{userId}` | Owner removes a collaborator |
| `POST` | `/v1/projects/{id}/invitations` | Owner invites an editor or viewer |
| `POST` | `/v1/invitations/accept` | Invited account accepts a single-use token |

Each project save supplies `expectedRevision`. A stale save receives HTTP `409`
with error code `revision_conflict`; the client should reload, reconcile, and
retry. This is deliberate save-and-sync collaboration, not live co-editing.
Owners and editors can save, viewers can only read, and non-members receive
`404` so private project IDs are not disclosed.

The invitation endpoint returns `inviteToken` once. This first version does not
send email; the owner must share that token with the invited friend through
another channel. Tokens expire after seven days and can only be accepted by an
account with the invited email address.

### Administrator foundation

Global system roles are `USER` and `ADMIN`; they are separate from per-project
`OWNER`, `EDITOR`, and `VIEWER` membership. Every `/v1/admin` request checks the
current role from PostgreSQL through the bearer session. Admin status does not
grant membership in private projects: the regular project-content endpoint
still returns `404` to an admin who is not a member.

The initial endpoints intentionally expose only the foundation a future Compose
web administrator area needs:

| Method | Route | Purpose |
| --- | --- | --- |
| `GET` | `/v1/admin/users` | List users and active-project counts |
| `GET` | `/v1/admin/projects` | List project metadata, owners, and member counts |
| `PATCH` | `/v1/admin/users/{id}/role` | Grant or remove global admin status |

The admin project list does not return sections or notes. Administrators also
cannot change their own global role, reducing accidental lockout.

There is deliberately no public “first user becomes admin” endpoint. After
registering the initial operator locally, bootstrap that account directly:

See the [App-server installation handoff](docs/APPSERVER_INSTALLATION.md) for
the audited initial-admin promotion command.

Afterward, that administrator can grant the role to another account through the
admin API. Production operators should perform the bootstrap through an audited
database console or migration process.

### Test

```bash
./gradlew :composeApp:desktopTest :composeApp:wasmJsBrowserTest \
  :shared:allTests :shared:wasmJsBrowserTest :server:test
```

### Build a macOS installer

```bash
./gradlew :composeApp:packageDmg
```

The original PySide6 prototype remains in the repository as a reference during
the migration.

### Current UI flow

The shared Compose UI opens on an E-flat natural minor fretboard. A scale can be
added directly to a new song project, where it becomes the first item in an
ordered section timeline. Project state is currently in-memory; persistence and
collaboration are available through the shared API client but are not yet wired
into the UI.

### Production deployment

The combined Compose stack builds the Ktor API, PostgreSQL, and a static Nginx
container for the Compose/Wasm web UI. Run migrations before directing
production traffic when multiple API instances are introduced, retain automated
database backups, and store database credentials in the platform's secret
manager. No queue, WebSocket service, GraphQL layer, or additional application
microservice is required.

Before opening registration on the public internet, put TLS and request-rate
limits in front of the service and add email verification through the chosen
mail provider. Browser access is intentionally not enabled with a permissive
CORS policy; a future web deployment should allow only its known origin and
decide whether bearer tokens remain in memory or move to secure, HTTP-only
cookies. None of those web-host choices affect the shared DTOs.

For a Docker Compose deployment managed by the OpenCloud App-server agent, use
the step-by-step [App-server installation handoff](docs/APPSERVER_INSTALLATION.md).
