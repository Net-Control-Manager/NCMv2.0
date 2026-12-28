# Net Control Manager (NCM)

NCM is a net logging app for amateur radio operators and emergency communications groups. Net
control operators use it to log what stations in the field do and to track where they are. See
[docs/PRODUCT.md](docs/PRODUCT.md) for what it does and who uses it.

## What you need

- JDK 25, with `JAVA_HOME` pointing to it
- Docker, running (the tests, the commit hook and the app all use it)
- Node.js 26, only for running frontend commands yourself; the Maven build downloads its own
- Git. On Windows, run the `sh` commands below in Git Bash.

## One-time setup

From the repository root:

1. Turn on the secret scan that runs before every commit:

   ```sh
   git config core.hooksPath .githooks
   ```

2. Create a self-signed certificate for local HTTPS:

   ```sh
   ./docker/scripts/dev-cert.sh
   ```

3. Create your settings file, then replace every `change-me-…` value in it with a password of your
   own:

   ```sh
   cp .env.example .env
   ```

   Also set `NCM_CONFIG_ENCRYPTION_KEY` to the output of `openssl rand -base64 32`; the backend
   won't start with the placeholder. Keep a copy in your password manager: without it, the stored
   External Service Keys can't be read.

   Do this before the first start. The database keeps the passwords it was created with, so
   changing `.env` later has no effect on it.

   **Database created before A1.3?** The init scripts run only on an empty volume, so an older
   volume has no `ncm_config` database. Add the new `NCM_CONFIG_…` values to `.env`, then run the
   new script once (it is safe to run again; Git Bash users prefix the second line with
   `MSYS_NO_PATHCONV=1`):

   ```sh
   docker compose up -d --wait postgres
   docker compose exec -T postgres psql -v ON_ERROR_STOP=1 -U postgres -f /docker-entrypoint-initdb.d/02-create-ncm-config-database.sql
   ```

## Run it

```sh
docker compose up -d --build --wait
```

Open <https://localhost>. The browser warns about the self-signed certificate; that's expected.
Ports 80 and 443 must be free.

Database migrations run by themselves before the app starts. For a database prompt:

```sh
docker compose exec postgres psql -U postgres ncm
```

To work on the frontend with live reload, keep the stack running and start the dev server:

```sh
cd frontend
npm ci
npm run dev
```

## Check it

| Command | What it checks |
|---|---|
| `./mvnw verify` | Everything except the browser tests. This is the definition of done. |
| `./mvnw -pl backend test` | Backend tests only |
| `cd frontend && npm run lint && npm run test` | Frontend checks only |
| `cd frontend && npm run e2e` | Browser tests, against the running stack. First time only: `npx playwright install chromium` |

After changing an endpoint, run `./mvnw verify`, or `./mvnw -pl backend test` followed by
`npm run generate-api` in `frontend`, to update the generated API client, and commit the
changed files in `frontend/src/api/`. CI fails if they are out of date. `./mvnw verify -DskipTests`
fails on purpose, because the frontend needs the API document the backend tests write.

To fix formatting: `./mvnw -pl backend spotless:apply`, and `npm run format` in `frontend`.

## Production

Put the settings file outside the repository (for example `/opt/ncm/.env`), then:

```sh
docker compose --env-file /opt/ncm/.env -f docker-compose.yml -f docker-compose.prod.yml up -d --build
```

This needs a domain with a Let's Encrypt certificate, which isn't set up yet.
