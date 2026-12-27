# The legacy system before Contexa

[한국어](README.ko.md)

An application with a login of its own and without Contexa. Add Contexa in the seven steps below; the result is the
[finished example](..). The login, the role checks and the database stay as they are.

```bash
cd contexa-example-legacy-system/start
../../gradlew bootRun
```

Open <http://localhost:9090/legacy/login>, sign in as `kim_manager` / `manager123` and load the customer list.

## 1. Dependencies: `build.gradle`

```groovy
implementation 'ai.ctxa:spring-boot-starter-contexa:0.4.0'
implementation 'org.springframework.boot:spring-boot-starter-security'
implementation platform('org.springframework.ai:spring-ai-bom:2.1.0')
implementation 'org.springframework.ai:spring-ai-starter-model-openai'
implementation 'org.springframework.ai:spring-ai-starter-model-ollama'
implementation 'org.springframework.ai:spring-ai-starter-vector-store-pgvector'
runtimeOnly 'org.postgresql:postgresql'
```

## 2. Turn Contexa on: `ContexaExampleLegacySystemApplication`

`SANDBOX` keeps the application's own login.

```java
@EnableAISecurity(mode = SecurityMode.SANDBOX)
@SpringBootApplication
```

## 3. Name the signed-in user: new class `LegacySubjectResolver`

Copy it from the [finished example](../src/main/java/io/contexa/contexaexamplelegacysystem/legacy/filter/LegacySubjectResolver.java).
It reads the user the legacy login left in the session.

## 4. Report sign-in and sign-out: `LegacyAuthFilter`

```java
// createSession, after the user is in the session
ContexaBridge.signedIn(request, LegacySubjectResolver.subjectOf(userSession));
// handleLogout, before the user is removed from the session
ContexaBridge.signedOut(request, userSession.getUserId());
```

## 5. Choose what is decided: `CustomerController`

```java
@Protectable                // the list: decided beside the response
@Protectable(sync = true)   // the export: decided before it runs
```

## 6. Settings: `application.yml`

Copy `spring.ai` and the whole `contexa` section from the [finished example](../src/main/resources/application.yml). The
mode is `SHADOW`: every request is delivered and only the decisions are recorded.

## 7. The decision pages: `legacy-dashboard.html`

Before the last `<script>`:

```html
<script src="/js/contexa-mfa-sdk.js"></script>
```

Prepare PostgreSQL and the Contexa model ([what you need](../../README.md#what-you-need)) and start again. The log shows a
`[Contexa][Decision]` line for every request, and the console at `/contexa/admin` keeps the records.
