# Contexa Cloud Example

Distributed two-node Spring Boot example running Contexa in `contexa.infrastructure.mode=distributed` and
`contexa.security.zerotrust.mode=ENFORCE` behind an Nginx reverse proxy on port `8090`.

## Architecture

```text
Browser / API client (http://localhost:8090)
        │
        ▼
  nginx (:8090)  ── adds X-LB-Upstream, forwards X-Forwarded-*
   ├── /webauthn/register/options ──────────────► app-1 (:8080)
   ├── /webauthn/register         ──────────────► app-2 (:8080)  (cross-node registration check)
   ├── /(login|mfa|api/mfa|webauthn/authenticate|contexa/admin) ► app-1 (:8080)  (sticky ceremony)
   └── / (OAuth2 round-robin / JSESSIONID-only sticky) ──► app-1 (:8080)  |  app-2 (:8080)
                                           └────┬────┘
                     ┌──────────────────────────┼──────────────────────────┐
                     ▼                          ▼                          ▼
            PostgreSQL + pgvector        Redis + Redisson             Kafka (KRaft)
              (IAM, JWK, vectors)    (locks, MFA, decisions)        (security events)
                                                                           │
                                                                    Mailpit (SMTP / :8025)
```

Every container declares an explicit `mem_limit` in `docker-compose.yml`:
`postgres` (`1g`), `redis` (`512m`), `kafka` (`1g`), `mailpit` (`256m`), `app-1` (`1536m`), `app-2` (`1536m`),
and `nginx` (`256m`).

Every HTTP response carries `X-Contexa-Node` (`app-1` or `app-2`) from `NodeHeaderFilter` alongside
`X-LB-Upstream` from Nginx.

## Prerequisites

- Java 21 LTS (see the Windows note below)
- Docker with Docker Compose v2
- The Contexa model and the embedding model `bge-m3`, installed on the host as described in the
  [README of the examples](../README.md#the-contexa-model). The containers reach them at `host.docker.internal`, ports
  `18100` and `52434`. On a card of 16 GB or more, set `CONTEXA_OLLAMA_EMBEDDING_BASE_URL` to port `11434`. On Linux these
  ports answer only on the host itself: set `CONTEXA_DEDICATED_LLM_URL` and `CONTEXA_OLLAMA_EMBEDDING_BASE_URL` to
  addresses the containers can reach

> **Windows with Java 21 to 23:** leave `spring.threads.virtual.enabled` off when you run outside Docker. These Java
> versions can end the JVM without a message when a virtual thread goes on after a wait (JDK-8335362, fixed in Java 24).
> Contexa does not turn virtual threads on.

## Build and start

1. Build the executable boot JAR from the repository root:

   ```bash
   ./gradlew :contexa-example-cloud:bootJar
   ```

2. (Optional) Copy `.env.example` to `.env` inside `contexa-example-cloud/` to customize ports, profiles, or keys.

3. Start the full 7-container stack:

   ```bash
   cd contexa-example-cloud
   docker compose up -d --build
   ```

4. Open <http://localhost:8090> (redirects to `/dashboard`, then signs in via `/login` with the local sample
   account `admin` / `1111`).

5. Inspect outgoing one-time token (OTT) emails in Mailpit at <http://localhost:8025>.

## Endpoints

| Path | Method | Protection | Purpose |
|---|---|---|---|
| `/api/health` | `GET` | Public | Liveness/readiness check (returns node ID) |
| `/api/whoami` | `GET` | Authenticated | Caller identity, authorities, node ID, `X-Forwarded-For`, active profiles |
| `/api/reports` | `GET` | `@Protectable` (async) | Real Contexa AI evaluation shared across nodes |
| `/api/transfers` | `POST` | `@Protectable(sync = true)` | Synchronous real AI verdict before execution |
| `/api/echo` | `POST` | Authenticated | Echoes request JSON (useful for CSRF and routing checks) |
| `/` , `/dashboard` | `GET` | Authenticated (`/dashboard`) | Dark UI with node metadata, CSRF tags, `contexa-mfa-sdk.js`, and probe buttons |

## Switching the model profile

- **Default (`CLOUD_LLM_PROFILE=dedicated`)**: The Contexa model on its own server (`contexa-l1`), with `bge-m3` for the 1024-dim embeddings.
- **General local model (`CLOUD_LLM_PROFILE=ollama`)**: Activates `application-ollama.yml`: `qwen3:8b` and `mxbai-embed-large`
  (1024-dim embeddings) in an Ollama at `OLLAMA_BASE_URL` (default `http://host.docker.internal:11434`).
- **Hosted (`CLOUD_LLM_PROFILE=anthropic`)**: Activates `application-anthropic.yml`, which routes chat to
  Anthropic (`claude-haiku-5-5` for Layer 1, `claude-sonnet-5-5` for Layer 2) and embeddings to OpenAI
  (`text-embedding-3-small`, 1536 dimensions). Supply `ANTHROPIC_API_KEY` and `OPENAI_API_KEY` via `.env` or
  your shell environment (optionally override `ANTHROPIC_BASE_URL` and `OPENAI_BASE_URL`; `contexa.llm.gate.servers.anthropic-proxy`
  keeps concurrency open when routing through a local/private proxy).

> **Vector dimension note:** The local embedding models have 1024 dimensions and `text-embedding-3-small` 1536. Vectors of
> different models cannot be compared either, so reset the PostgreSQL volume (`docker compose down -v`) whenever you change
> the model profile: `ctxa_vector_store` is then created anew.

## Switching authentication DSL profiles

Set `CLOUD_AUTH_PROFILE` (combined with `CLOUD_LLM_PROFILE` in `SPRING_PROFILES_ACTIVE`):

| Profile | Config class | State / Transport | Notes |
|---|---|---|---|
| `cloud-oauth2-mfa` (default) | `CloudOAuth2MfaSecurityConfig` | `OAUTH2` / `COOKIE` (`COMBINED`) | MFA (password + OTT or Passkey, `requiredFactors=1`) with cookie-backed CSRF (`CookieCsrfTokenRepository.withHttpOnlyFalse()`) |
| `cloud-session` | `CloudSessionSecurityConfig` | `SESSION` | MFA (password + OTT or Passkey, `requiredFactors=1`) backed by HTTP session |
| `cloud-hybrid` | `CloudHybridSecurityConfig` | `OAUTH2` / `HEADER` (`COMBINED`) + `SESSION` | Order 50 REST flow (`/api/login`, `OAuth2RequestScope.TOKEN_REQUESTS`) for Bearer API clients; order 100 MFA (password + OTT) session flow for browser pages |

## Passkey cross-node registration and sticky authentication

- **Registration (`app-1` -> `app-2`)**: `nginx/nginx.conf` intentionally sends `POST /webauthn/register/options` to
  `app-1` and `POST /webauthn/register` to `app-2`. In distributed mode Contexa stores registration creation options in
  Redis so completing registration on a different node succeeds.
- **Authentication stickiness**: Contexa's `MfaPendingSessionMarker` (set during primary MFA auth and cleared when MFA
  completes), Spring Security's Passkey `PublicKeyCredentialRequestOptions`, and `/contexa/admin` all keep state in the
  HTTP session. Because this example does not add Spring Session, `nginx/nginx.conf` pins
  `/(login|mfa|api/mfa|webauthn/authenticate|contexa/admin)` — including `/api/mfa/**` for `mfa(restLogin)` flows — and
  session-only `JSESSIONID` traffic (without `Authorization` or `accessToken`/`refreshToken` cookies) to `app-1`, while
  load-balancing stateless OAuth2 traffic round-robin across `app-1` and `app-2`. In a production cluster, configure
  sticky sessions on your ingress/load balancer for those paths (including `/api/mfa/**` and any `urlPrefix`-scoped
  `/*/api/mfa/**`) or add distributed HTTP session storage.

## Local-only keys and secrets

Do **not** deploy with the default example credentials in `application.yml` or `docker-compose.yml`:

- Disable `contexa.iam.seed.accounts.enabled` (removes `admin` / `manager` / `developer` / `user` / `finance`).
- Replace `CONTEXA_EVIDENCE_KEY` with a fresh Base64-encoded key (32 bytes or more).
- Replace `example-jwk.p12` using `CONTEXA_JWK_KEY_STORE`, `CONTEXA_JWK_KEY_STORE_PASSWORD`, and `contexa.auth.oauth2.jwk-key-alias`.
- Replace `CONTEXA_OAUTH2_CLIENT_SECRET`, `CONTEXA_DB_PASSWORD`, and `REDIS_PASSWORD`.
- Set `COOKIE_SECURE=true`, terminate TLS in front of the app, and update `OAUTH2_ISSUER_URI`, `PASSKEY_RP_ID`, and
  `PASSKEY_ALLOWED_ORIGINS` to your public HTTPS origin.
