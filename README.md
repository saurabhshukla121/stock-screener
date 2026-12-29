# Stock Screener

A source-transparent stock research platform. The implemented slices include Cognito authentication and an authenticated instrument catalog with search by current or historical symbol.

## Repository

- `apps/web` — React and TypeScript application built with Vite, with React Router and custom authentication screens.
- `apps/api` — Spring Boot API and server-owned application sessions.
- `modules/identity` — identity-domain contracts independent of Spring and AWS.
- `infra/terraform/cognito` — reusable Cognito configuration for separate development and production states.
- `contracts/openapi` — HTTP contracts.
- `apps/api/src/main/resources/db/migration` — versioned PostgreSQL migrations.
- `docs/plan` — product and technical implementation plan.

## Prerequisites

- Node.js 24 LTS and pnpm 11.
- Java 21.
- Docker Desktop for PostgreSQL.
- An AWS account and credentials for the development Cognito user pool.

## Development setup

1. Provision a development Cognito pool from `infra/terraform/cognito` using a separate development state.
2. Copy `.env.example` to a private local file, fill in the emitted Cognito values, and load those values into the API process environment (or configure them in your IDE).
3. If the local API address differs from the default, copy `apps/web/.env.local.example` to `apps/web/.env.local` and set `API_ORIGIN`.
4. Generate a 32-byte application encryption key and set `APP_SESSION_ENCRYPTION_KEY` to its Base64 value.
5. Start PostgreSQL with `docker compose up -d postgres`.
6. Start the API with `./gradlew :apps:api:bootRun` (`gradlew.bat` on Windows).
7. Install web dependencies with `pnpm install`, then start it with `pnpm dev:web`.

Open `http://localhost:3000`. Vite proxies same-origin `/api/*` requests to `http://localhost:8080` by default. If the browser origin changes, update Spring's `APP_ALLOWED_ORIGINS` to match it exactly.

The catalog currently contains three fictional demo instruments under the `DEMO` exchange. Search for `ZNST`, its historical symbol `ZDEM`, or `Northstar` at `/app/search`. Every demo record is marked `synthetic`; no quote or licensed provider data is included. The stable instrument route is `/app/stocks/{id}`.

## Build and verify the web app

- Run `pnpm build:web` to type-check and build the static site into `apps/web/dist`.
- Run `pnpm test:web` for browser-independent unit tests. After installing Playwright Chromium and WebKit with `pnpm --filter @stock-screener/web exec playwright install chromium webkit`, run `pnpm test:web:e2e` for browser tests. The browser suite starts Vite preview on port 3000 and a loopback-only Spring API on port 18080 with H2 and a test identity provider.
- For AWS hosting, serve the static build from a private S3 origin behind CloudFront. Route `/api/*` on the same hostname to Spring with caching disabled and forward cookies, query strings, the origin and CSRF headers. Serve `index.html` for frontend deep links within the static behavior. Apply security response headers at the edge and configure Spring's allowed origin to match the public hostname.

See `docs/runbooks/cognito-environments.md` for environment and recovery details.
