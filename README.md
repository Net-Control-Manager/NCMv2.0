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

   Also set `NCM_CONFIG_ENCRYPTION_KEY` and `NCM_TOTP_ENCRYPTION_KEY`, each to its own output of
   `openssl rand -base64 32`; the backend won't start with the placeholders. Keep a copy of both in
   your password manager: without them, the stored External Service Keys can't be read, and nobody
   can log in with an authenticator app.

   Set `NCM_FIRST_ADMIN_EMAIL` to your email address and `NCM_FIRST_ADMIN_PASSWORD` to the output
   of `openssl rand -base64 24`. The first start creates the first Admin from them, and fails if they
   are missing or still placeholders. The Admin logs in with them once, at
   <https://localhost/admin/login>, and must then choose a new
   password, enter their name and set up an authenticator app. **Remove both lines from `.env` once
   the Admin exists**: they aren't needed or read again.

   After the setup, the Admin lands on the External Service Keys page. Enter the SMTP2Go API key and a
   sender address that is verified there. Until then NCM can't send emails, so nobody can sign up.

   The same page has the keys of TomTom and what3words, which find where a Station's address is.
   Without them everything else works, but new Stations have no location.

   Set `POSTGRES_PASSWORD` before the first start, and don't change it afterwards: the database keeps
   the one it was created with. The other database passwords are applied again on every start.

   **Updating an older setup?** Add any variable that is new in `.env.example` to your `.env`. The
   `database-setup` step then creates missing databases and roles by itself on the next start.

## Run it

```sh
docker compose up -d --build --wait
```

Open <https://localhost>. The browser warns about the self-signed certificate; that's expected.
Ports 80 and 443 must be free.

The first start also downloads the FCC's license files (about 250 MB) in the background, unless
`NCM_FCC_IMPORT_WHEN_EMPTY=false` is in `.env`. After that, NCM does this every Monday at 01:00
Central and then updates its Stations. If something goes wrong, the Admins get an email.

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
| `cd frontend && npm run e2e:setup` | Browser tests of the first Admin's setup and of sign-up, login, 2FA, password resets and the account page, in a stack of its own |

The first Admin's setup can be done only once per database, so `npm run e2e:setup` never uses the
development stack. It starts a second Compose project, `ncm-setup-test`, with an empty database and
an Admin of its own, on ports 8443 and 8025 (which must be free), and removes that project and its
database afterwards. That stack never contacts SMTP2Go: a small stand-in takes its emails, and the
tests read them there. The last test searches the logs of all containers for every password, code,
token, email address and phone number that the others used. It needs your `.env`, but doesn't change
it. The development stack can keep running. If a run is interrupted, the next one removes what was
left.

After changing an endpoint, run `./mvnw verify`, or `./mvnw -pl backend test` followed by
`npm run generate-api` in `frontend`, to update the generated API client, and commit the
changed files in `frontend/src/api/`. CI fails if they are out of date. `./mvnw verify -DskipTests`
fails on purpose, because the frontend needs the API document the backend tests write.

To fix formatting: `./mvnw -pl backend spotless:apply`, and `npm run format` in `frontend`.

## Production

Put the settings file outside the repository (for example `/opt/ncm/.env`), then:

```sh
docker compose --env-file /opt/ncm/.env -f docker-compose.yml -f docker-compose.prod.yml up -d --build --wait
```

Use the same command for every update. It brings the databases up to date before the new version
starts, and stops if that fails. If an update adds a variable to `.env.example`, set it in the
settings file first; the command names any that is missing.

On the first start, `NCM_FIRST_ADMIN_EMAIL` and `NCM_FIRST_ADMIN_PASSWORD` create the first Admin. If the
backend doesn't start, its log says what is wrong with them. Remove both from the settings file once
the Admin exists.

### Owners

The first Admin is the owner: no other Admin can change that account, and nobody can remove it. More
owners can only be added in the database, on the server. The new owner must already be an Admin who
has completed the setup. Open a database prompt (in production with the same `--env-file` and `-f`
options as above):

```sh
docker compose exec postgres psql -U postgres ncm
```

Then, with the address of that Admin in small letters:

```sql
UPDATE ncm.admin_account SET is_owner = true, version = version + 1
WHERE email = 'admin@example.com' AND NOT is_deleted;
```

It must answer `UPDATE 1`. The same command with `false` makes an owner an ordinary Admin again. An
install without any owner, which a very old one can be after an update, works as before: all Admins
can change and remove each other until you name an owner.

Keep a copy of every value in the settings file in your password manager, above all
`NCM_CONFIG_ENCRYPTION_KEY` and `NCM_TOTP_ENCRYPTION_KEY`.

This needs a domain with a Let's Encrypt certificate, which isn't set up yet.
