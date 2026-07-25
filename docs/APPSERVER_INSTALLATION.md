# FretPro App-server installation handoff

This guide is for the OpenCloud agent managing the Linux App-server. It deploys
the Ktor API, PostgreSQL database, and Compose/Wasm web UI from the combined
`codex/fullstack-integration` branch.

The current web UI is a runnable local-first song timeline and fretboard. The
shared API client is compiled into the same multiplatform project, but sign-in
and remote save/sync screens are not wired into the UI yet. Deploying this
branch makes both surfaces available without implying live collaboration in the
browser.

## 1. Host prerequisites

Use a maintained Linux host with DNS, outbound access to GitHub and container
registries, and enough disk for Docker images, PostgreSQL data, and backups.
Install:

- Git
- Docker Engine
- Docker Compose v2 plugin (`docker compose`, not legacy `docker-compose`)
- A TLS reverse proxy such as the platform ingress, Caddy, Nginx, or Traefik

Confirm the installation:

```bash
docker version
docker compose version
git --version
```

### Grant the `codex` account Docker access

Run this once as an existing sudo-capable administrator:

```bash
sudo usermod -aG docker codex
```

End all sessions for `codex`, then sign in again so the new group membership is
applied. Verify as `codex`:

```bash
id
docker version
docker run --rm hello-world
```

Membership in the `docker` group is effectively root-level access. Grant it
only to a trusted automation account and protect that account's credentials.

## 2. Fetch the combined deployment branch

Choose a durable application directory owned by `codex`:

```bash
sudo install -d -o codex -g codex /srv/fretpro
sudo -u codex git clone https://github.com/argestes/fret_pro.git /srv/fretpro
cd /srv/fretpro
sudo -u codex git switch codex/fullstack-integration
```

For later upgrades, fetch without rewriting local history:

```bash
cd /srv/fretpro
git fetch origin
git switch codex/fullstack-integration
git pull --ff-only origin codex/fullstack-integration
```

## 3. Configure secrets

Create the Compose environment file from the example:

```bash
cd /srv/fretpro
cp .env.example .env
chmod 600 .env
```

Set at least:

- `POSTGRES_PASSWORD`: a long random value unique to this deployment.
- `POSTGRES_DB` and `POSTGRES_USER`: database identifiers if the defaults are
  unsuitable.
- `APP_PORT`: loopback port used by the TLS reverse proxy.
- `WEB_PORT`: loopback port for the static Compose/Wasm web container.
- `POSTGRES_PORT`: loopback-only maintenance port; it must not be exposed
  publicly.

Do not commit `.env`; it is ignored by Git. Prefer the OpenCloud secret manager
if it can securely materialize these variables for Compose. The Compose file
binds the API, web UI, and database ports to `127.0.0.1`, so external traffic
must pass through the server's TLS reverse proxy.

## 4. Build and start

As `codex`:

```bash
cd /srv/fretpro
docker compose config
docker compose build --pull server web
docker compose up -d
docker compose ps
```

The Ktor container waits for PostgreSQL's health check. Flyway applies database
migrations automatically when Ktor starts. For this single-server deployment,
keep one API instance during migration. If the service is later scaled to
multiple instances, run migrations as a dedicated release step before sending
traffic to the new version.

Inspect startup and migration output:

```bash
docker compose logs --tail=200 postgres
docker compose logs --tail=200 server
docker compose logs --tail=200 web
```

## 5. Health checks and reverse proxy

The local API and web checks are:

```bash
curl --fail --silent "http://$(docker compose port server 8080)/health"
curl --fail --silent "http://$(docker compose port web 80)/"
```

The API should return `{"status":"ok"}` and the web check should return HTML.
Configure the API health probe to use `GET /health`. Terminate HTTPS at the
reverse proxy. A same-origin layout is recommended:

- `/` to the loopback `WEB_PORT`
- `/v1/*` and `/health` to the loopback `APP_PORT`

Do not expose PostgreSQL, Ktor, or the static web container directly to the
internet.

The API does not enable permissive browser CORS. The same-origin proxy layout
avoids needing CORS. If the API and UI are placed on different origins,
configure an explicit allowlist for the exact HTTPS UI origin; never use
wildcard origins with authenticated requests.

## 6. Bootstrap the first administrator

There is intentionally no public first-admin endpoint. First register the
operator account through the API, then promote exactly that account from the
server:

```bash
cd /srv/fretpro
printf '%s\n' \
  "UPDATE app_user SET system_role = 'ADMIN' WHERE email = 'admin@example.com';" \
  | docker compose exec -T postgres sh -c \
    'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
```

Confirm that exactly one intended row was updated. That admin can subsequently
grant or remove global admin roles through `/v1/admin/users/{id}/role`.
Global admin status does not grant access to private project sections or notes;
normal project membership remains independently enforced.

Before public registration, add email verification and rate limiting at the
application edge. Store bearer tokens securely. When backend authentication is
wired into the current browser UI, prefer in-memory tokens or secure, HTTP-only
cookies rather than persistent JavaScript-readable storage.

## 7. Backups and restore rehearsal

Create a restricted backup directory outside the repository:

```bash
sudo install -d -o codex -g codex -m 700 /srv/fretpro-backups
```

Example logical backup:

```bash
cd /srv/fretpro
docker compose exec -T postgres sh -c \
  'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc' \
  > "/srv/fretpro-backups/fretpro-$(date -u +%Y%m%dT%H%M%SZ).dump"
```

Schedule encrypted off-host backups and define retention in OpenCloud. A backup
is not proven until a restore has been rehearsed on an isolated database:

```bash
docker compose exec -T postgres sh -c \
  'createdb -U "$POSTGRES_USER" fretpro_restore_test'
docker compose exec -T postgres sh -c \
  'pg_restore -U "$POSTGRES_USER" -d fretpro_restore_test --clean --if-exists' \
  < /srv/fretpro-backups/SELECTED_BACKUP.dump
```

Remove the isolated restore-test database only after verification. Never run a
restore over production without a maintenance window and a fresh backup.

## 8. Safe upgrade and rollback

Before each upgrade:

1. Take and verify a database backup.
2. Record the currently deployed Git commit and image ID.
3. Fetch and fast-forward the combined deployment branch.
4. Build the new API and web images.
5. Start them and check both health endpoints and logs.

Commands:

```bash
cd /srv/fretpro
git rev-parse HEAD
docker compose images
git fetch origin
git pull --ff-only origin codex/fullstack-integration
docker compose build --pull server web
docker compose up -d
curl --fail "http://$(docker compose port server 8080)/health"
curl --fail "http://$(docker compose port web 80)/"
```

Application rollback can use the previously recorded commit and image. Database
migrations require forward-compatible planning; do not downgrade the database
by deleting volumes or editing Flyway history. The named
`fretpro-postgres` volume contains production data and must never be removed by
routine deploy commands.
