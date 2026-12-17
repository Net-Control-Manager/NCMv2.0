# Net Control Manager (NCM)

## One-time setup

Turn on the secret scan that runs before every commit (needs Docker running):

```sh
git config core.hooksPath .githooks
```

## Browser tests

These run against the Docker stack, so they aren't part of `./mvnw verify`:

```sh
docker compose up -d --build --wait
cd frontend
npx playwright install chromium   # first time only
npm run e2e
```
