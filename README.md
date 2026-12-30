# Contexa Examples

Nine Spring Boot applications that show how Contexa is added to an application, from the smallest setup to a
two-node distributed cloud stack and a legacy system that keeps its own login. Each module runs on its own.

| Module | Port | Default Mode | Who owns sign-in | What it shows |
|---|---|---|---|---|
| `contexa-example-quickstart` | 8081 | `SHADOW` | Contexa | Minimal `@EnableAISecurity` + `@Protectable` starter |
| `contexa-example-protectable` | 8082 | `ENFORCE` | Contexa | Four `@Protectable` patterns (async, `ownerField`, `sync=true`, both) with live enforcement |
| `contexa-example-identity-dsl` | 8083 | `SHADOW` | Contexa | Form flow and REST (JSON) flow side by side |
| `contexa-example-identity-mfa` | 8087 | `ENFORCE` | Contexa | Custom MFA (OTT + Passkey) + `@Protectable` live MFA step-up enforcement |
| `contexa-example-identity-mfa-multi` | 8088 | `ENFORCE` | Contexa | Independent `/admin` and `/user` MFA flows with RBAC + `@Protectable` |
| `contexa-example-identity-oauth2` | 8089 | `ENFORCE` | Contexa | Stateless OAuth2 JWT Bearer authentication + `@Protectable` enforcement |
| `contexa-example-legacy-system` | 9090 | `SHADOW` | The application | Legacy login kept untouched (`SANDBOX` + `ContexaSubjectResolver`); switch 1 line to `ENFORCE` for live `/contexa/step-up` |
| `contexa-example-documents` | 8084 | `ENFORCE` | The application | A document application in Korean and English (`SANDBOX`): the same downloads without a control, with a threshold rule and with Contexa, async and sync decisions, business records, release of a block, an AI agent |
| `contexa-example-cloud` | 8090 | `ENFORCE` | Contexa | Two-node distributed cluster (Nginx + PostgreSQL/pgvector + Redis + Kafka KRaft + Mailpit), model profiles (the Contexa model, `ollama`, `anthropic`), and 3 auth DSL profiles |

[`contexa-example-connector-github`](contexa-example-connector-github/README.md) is a library, not an application: it turns
the issues of a GitHub repository into tickets that the decisions weigh, and shows how to connect another system.

The documentation of every example: <https://docs.ctxa.ai/docs/install/examples.html>

## What you need

| | |
|---|---|
| Java | 21 or later |
| PostgreSQL | 15 or later, with the `vector` extension (pgvector) |
| The Contexa model | [contexa/contexa-community-4b](https://huggingface.co/contexa/contexa-community-4b), the model Contexa publishes for its decisions. It runs on an NVIDIA graphics card of 8 GB or more |

### The Contexa model

The [Contexa CLI](https://docs.ctxa.ai/en/docs/install/installation-guide#cli-model) installs the model with its server and the
Ollama that serves the embeddings, once for all examples. Run it in the folder of any Spring Boot application of yours;
in an empty folder, `contexa init` makes a sample application first.

```bash
contexa model install
docker exec contexa-local-ollama-cpu ollama pull bge-m3   # the embedding model of the examples; ends at once if it is there
```

The examples expect the model server at `http://127.0.0.1:18100` and the embeddings at `http://127.0.0.1:52434`, where the
CLI starts them. Two variables name other addresses: `CONTEXA_DEDICATED_LLM_URL`, for example for a model server on another
computer, and `CONTEXA_OLLAMA_EMBEDDING_BASE_URL`.

**On a card of 16 GB or more** the CLI takes the embeddings from the Ollama at port `11434`. Pull `bge-m3` there and set
`CONTEXA_OLLAMA_EMBEDDING_BASE_URL=http://127.0.0.1:11434`.

**Without such a graphics card**, start an example with the profile `ollama`. It takes a general model from an Ollama at
`http://localhost:11434` (`OLLAMA_BASE_URL`), which decides more slowly:

```bash
ollama pull qwen3:8b
ollama pull mxbai-embed-large
./gradlew :contexa-example-quickstart:bootRun --args="--spring.profiles.active=ollama"
```

On a Mac with Apple Silicon and 16 GB, `contexa model install` puts the Contexa model into Ollama. Use the same profile with
`OLLAMA_CHAT_MODEL=contexa-l1`.

### The Contexa database

Every example keeps Contexa's data in a dedicated PostgreSQL database. By default it is
`jdbc:postgresql://localhost:5432/contexa` with the user `contexa` and the password `contexa`:

```sql
CREATE USER contexa WITH PASSWORD 'contexa';
CREATE DATABASE contexa OWNER contexa;
\c contexa
CREATE EXTENSION IF NOT EXISTS vector;
```

To use another database, set `CONTEXA_DB_URL`, `CONTEXA_DB_USERNAME` and `CONTEXA_DB_PASSWORD`. On the first start
Contexa creates its tables and default data there. Give each example its own database if you run several of them.

### The Contexa starter

The modules depend on `ai.ctxa:spring-boot-starter-contexa:0.5.0` from Maven Central (the root `build.gradle`), which
runs on Spring Boot 4.x and Spring AI 2.1.

## Running an example

```bash
./gradlew :contexa-example-quickstart:bootRun
```

Replace the module name with any of the nine (for `contexa-example-cloud`, build the boot JAR and launch with Docker Compose; see its README). Each example keeps its model settings in
`application.yml`, and those of the profile `ollama` in `application-ollama.yml`. The profile also raises the time limits of
a decision to 120 seconds, because a general 8B model takes longer than the Contexa model.

### Local values only

So that the examples start as they are, their `application.yml` carries values that must never reach a deployment:

| Value | In the examples | For anything beyond a local run |
|---|---|---|
| Sample accounts | `admin`, `manager`, `developer`, `user`, `finance` with the password `1111` (`contexa.iam.seed.accounts.enabled: true`) | Leave the setting off |
| Evidence signing key | A fixed example key | Set `CONTEXA_EVIDENCE_KEY` (Base64, 32 bytes or more) |
| Token signing keys | `example-jwk.p12` in the resources | Set `CONTEXA_JWK_KEY_STORE` and `CONTEXA_JWK_KEY_STORE_PASSWORD` |
| OAuth2 client secret (identity-oauth2) | `example-local-client-secret` | Set `CONTEXA_OAUTH2_CLIENT_SECRET` |

## Trying each example

Sign in with `admin` / `1111` unless noted.

- **Modules starting in `SHADOW` mode (`quickstart`, `identity-dsl`, `legacy-system`)**: Contexa evaluates every
  `@Protectable` call with the real LLM and logs the verdict, reasoning, and what `ENFORCE` would do — without
  blocking your requests yet. Change `contexa.security.zerotrust.mode: ENFORCE` (or switch in `/contexa/admin`) to
  activate live enforcement.
- **Modules starting in `ENFORCE` mode (`protectable`, `identity-mfa`, `identity-mfa-multi`, `identity-oauth2`, `documents`, `cloud`)**:
  Contexa actively enforces the real AI verdict:
  - `ALLOW`: access proceeds (and subsequent same-context async calls reuse the active `ALLOW` without calling the LLM again).
  - `CHALLENGE`: redirects/challenges for step-up verification (custom MFA in `identity-mfa`, `/contexa/step-up` in `legacy-system` and `documents`, or `401 ZERO_TRUST_CHALLENGE` in apps without an MFA flow).
  - `BLOCK` / `ESCALATE`: blocks access (`403` / `/contexa/zero-trust/blocked`) or holds for review (`423` / `/contexa/zero-trust/analysis-pending`).

### Reading the runtime console log (works in any app, no demo UI needed)

When you embed Contexa into your own Spring Boot application and annotate any Spring bean method with `@Protectable`,
watch these four `[Contexa]` log prefixes in the server console:

1. `[Contexa][Protectable]` — confirms AOP intercepted the call (`resource`, `path`, `user`, `SYNC`/`ASYNC`, `mode`), or explains why a new LLM call was skipped (`Reused active decision` / `rapid re-entry window`).
2. `[Contexa][Decision]` — prints the real AI verdict (`action`), enforcement outcome, `latencyMs`, `reasonCodes`, `reasoning` summary, and the exact runtime `effect`.
3. `[Contexa][Enforce]` — logs every live enforcement action (`CHALLENGE` step-up redirect/401, `BLOCK` 403, `ESCALATE` 423).
4. `[Contexa][StepUp]` — logs step-up code issuance (`[StepUp][OTT]` in local dev without SMTP) and `CHALLENGE -> ALLOW` resolution after verification succeeds.

### Adopting `@Protectable` in your own application

- Place `@Protectable` (or `@Protectable(sync = true)`) on a **`public`, non-`final` method of a Spring bean** (`@Service`, `@RestController`, or class-level `@Protectable`).
- Because Spring AOP proxies intercept bean invocations, **avoid self-invocation (`this.protectedMethod()`)**, `private`/`static`/`final` methods, and non-bean `new Foo()` instances.
- Every `@Protectable` call in `SHADOW`/`ENFORCE` mode requires an authenticated user (`SecurityContext` in `FULL` mode, or a `ContexaSubjectResolver` bean in `SANDBOX` mode).
- Use `@Protectable` (async, default) for fast reads where the decision applies from the next request; use `@Protectable(sync = true)` for sensitive writes/exports where execution must wait for the AI decision before running.
- Include `/js/contexa-mfa-sdk.js` in browser pages that call protected APIs via `fetch()`/`XMLHttpRequest` so `ENFORCE` `CHALLENGE`/`BLOCK`/`ESCALATE` responses automatically navigate to the step-up or decision screen.

### Module walkthroughs

- **quickstart** — open <http://localhost:8081/test/quickstart>, then `GET /api/hello`. Runs in `SHADOW` by default;
  watch `[Contexa][Protectable]` and `[Contexa][Decision]` in the server console, then switch `mode: ENFORCE` to see
  live enforcement.
- **protectable** — open <http://localhost:8082/test/protectable>. Runs in `ENFORCE` mode: `GET /api/orders` and
  `GET /api/orders/customer/{id}` are async (1st request returns immediately, verdict applies from next request);
  `POST /api/orders` and `DELETE /api/orders/{id}` are `sync=true` (waits for AI verdict before mutating the DB).
- **identity-dsl** — the form flow at <http://localhost:8083/login>, or the REST flow:
  `POST /api/login` with `{"username":"admin","password":"1111"}`, then `GET /api/profile`.
- **identity-mfa** — <http://localhost:8087/customLogin>; after the password, verify with the console `[OTT]` code.
  On `/dashboard`, call `/api/protected/report` (async) or `/api/protected/transfer` (`sync=true`) in `ENFORCE` mode;
  a `CHALLENGE` triggers this app's custom MFA step-up flow and unlocks access upon verification.
- **identity-mfa-multi** — <http://localhost:8088/>: administrators sign in at `/admin/mfa/login` (passkey or OTT) and
  can reach `/admin/dashboard` and `/admin/api/audit` (`@Protectable`, under the `/admin/**` flow matcher); users sign in at `/user/mfa/login` (OTT) and
  receive `403` on admin endpoints.
- **identity-oauth2** — <http://localhost:8089/login>; after sign-in `/test/token` tests Bearer token validation,
  userinfo, refresh, and `@Protectable` endpoints (`/api/security-test/normal|sensitive|critical/{id}`) in `ENFORCE`
  mode. Keys are published at `/oauth2/jwks`.
- **legacy-system** — <http://localhost:9090/legacy/login> with the legacy accounts (`admin` / `admin123`,
  `kim_manager` / `manager123`, `park_dev` / `dev123`, `lee_analyst` / `analyst123`). Starts in `SHADOW` to verify zero
  impact on the legacy login/RBAC/H2 DB (the same application before Contexa, with the seven steps that add it, is in
  [`start`](contexa-example-legacy-system/start/README.md)); switch `mode: ENFORCE` to see live `CHALLENGE` redirect to `/contexa/step-up`,
  enter the `[StepUp][OTT]` code from the server console, and verify access is restored.
- **documents** — <http://localhost:8084>, accounts `engineer` and `lead` with the password `1111`. Work that continues while a
  leak is cut, the release of a block, async and sync decisions, business records and an AI agent:
  see its [README](contexa-example-documents/README.md) ([한국어](contexa-example-documents/README.ko.md)).
- **cloud** — build with `./gradlew :contexa-example-cloud:bootJar` and run `docker compose up -d --build` inside
  `contexa-example-cloud/`. Open <http://localhost:8090> (`admin` / `1111`) and check OTT codes in Mailpit at
  <http://localhost:8025>. Exercises `distributed` mode across two nodes (`app-1`, `app-2`) behind Nginx with
  `X-Contexa-Node`, cross-node Passkey registration (`app-1` -> `app-2`), `@Protectable` (`/api/reports`, `/api/transfers`),
  optional `ollama` and `anthropic` model profiles, and switchable auth DSL profiles (`cloud-oauth2-mfa`, `cloud-session`, `cloud-hybrid`).

## Troubleshooting

- **Database password mismatch with Contexa's `docker-compose.yml`**: the examples default to `contexa` / `contexa`,
  whereas `contexa/docker-compose.yml` defaults to `contexa` / `contexa1234!@#`. Set `CONTEXA_DB_PASSWORD` (and
  `CONTEXA_DB_URL` if using a non-5432 port) to match your PostgreSQL instance.
- **`vector` extension missing**: Contexa requires pgvector (`CREATE EXTENSION IF NOT EXISTS vector;`). Use the
  `pgvector/pgvector:pg16` (or newer) image or install the `pgvector` package on PostgreSQL.
- **One-time code (OTT) email not received in MFA examples**: no mail server is required locally. Look for the
  `[OTT]` log line in the running terminal output and enter that code on the verification page.
- **No decision, or an error about the model server**: run `contexa model verify` and `docker ps`. The containers
  `contexa-local-vllm` has to be running, and the Ollama of the embeddings has to have `bge-m3`.
- **Profile `ollama`, slow first response**: the first request loads `qwen3:8b` into memory. Make sure both `qwen3:8b` and
  `mxbai-embed-large` are pulled (`ollama list`) and Ollama is reachable at `OLLAMA_BASE_URL`.
- **Running multiple examples**: give each example a separate PostgreSQL database (`CONTEXA_DB_URL`) so sample tables
  and policies do not collide across examples.

## Building with the Contexa sources

To run an example with the current Contexa sources instead of the release, clone
<https://github.com/contexa-security/contexa> next to this repository and include its build:

```bash
./gradlew --include-build ../contexa :contexa-example-documents:bootRun
```

## Build

```bash
# Compiles and packages all modules (without requiring a running PostgreSQL instance)
./gradlew build -x test

# Runs full build including Spring context tests (requires PostgreSQL started above;
# if using contexa's docker-compose.yml, set CONTEXA_DB_PASSWORD to match)
./gradlew build
```

## License

[Apache License 2.0](LICENSE)
