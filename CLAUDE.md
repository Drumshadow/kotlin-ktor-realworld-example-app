# CLAUDE.md

Guidance for working in this repository.

## What this is

A [RealWorld](https://github.com/gothinkster/realworld) ("Conduit") backend built with
**Kotlin + Ktor + Kodein (DI) + Exposed (SQL) + H2 (in-memory)**. It is a **partial**
implementation: user auth, profiles/follows, tags, and profile stats work end-to-end;
the article and comment layers are unfinished stubs (see Implementation status).

## Build, run, test

Requires **JDK 17 or newer** (the build targets JDK 17 bytecode; CI runs a 17/21 matrix).

```bash
./gradlew clean build   # compile + run tests
./gradlew run           # start the server on http://localhost:8080
./gradlew test          # tests only
./gradlew installDist   # produce build/install/api/bin/api launcher
```

If `java` is not on PATH, point Gradle at a JDK, e.g.:
`export JAVA_HOME=$(/usr/libexec/java_home -v 17)` (macOS).

## Architecture

Layering is **controller → service → repository**, wired by Kodein.

- `web/Router.kt` — all routes, mounted under an `/api` prefix (see `config/AppConfig.kt`).
  Auth uses the JWT `Token` scheme; routes opt in via `authenticate { }` or
  `authenticate(optional = true) { }`.
- `web/controllers/` — thin controllers; parse the call, delegate to a service, respond.
- `domain/service/` — business logic and DTO transformation.
- `domain/repository/` — Exposed tables + queries, each DB access wrapped in `transaction { }`.
- `config/ModulesConfig.kt` — Kodein singleton bindings; `instance()` resolves across modules.
- `config/AppConfig.kt` — Ktor setup: ContentNegotiation (Jackson), JWT auth, `StatusPages`
  error mapping, and the `/api` routing wrapper.
- `config/DbConfig.kt` — HikariCP + Exposed against an in-memory H2 database.

### Error handling
`StatusPages` maps `NotFoundException` → 404, `UnauthorizedException` → 401,
`IllegalArgumentException` (thrown by `require(...)` validation) → 422, and everything
else → 500. Responses use `ErrorResponse` → `{"errors": {"body": [...]}}`.

## Implementation status

**Working:** `UserController` (register/login/current/update), `ProfileController`
(get/follow/unfollow/stats), `TagController`, JWT auth, and
`GET /api/profiles/{username}/stats` (follower/following counts).

**Stubbed (do not assume these work):** `ArticleController` and `CommentController` have
their real logic commented out and there is no `ArticleService`/`Articles`/`Comments`/
`Favorites` table. Any feature that needs articles/comments must build that layer first.

## Testing conventions

- JUnit 4 + Unirest HTTP client. `web/rules/AppRule.kt` boots the **full app** per test
  class; `web/util/HttpUtil.kt` has `registerUser` / `loginAndSetTokenHeader` / `createUser`
  helpers. Test method names are backticked descriptions.
- Assert on both HTTP status (`org.apache.http.HttpStatus` constants) and body fields.
- Article/Comment/Tag controller tests are `@Ignore`d because they depend on the stubbed
  article endpoints. `UserControllerTest` and `ProfileControllerTest` are the live examples.

### Gotchas
- The H2 in-memory DB is **named and persists across app restarts within one test JVM**
  (Hikari pools are never closed). Every test must use **unique emails AND unique usernames**
  — both columns have unique indexes.
- The email-validation regex (`ext/String.kt`) **rejects single-character domain labels**
  (`a@a.com` fails; use `alice@example.com`).
- Register responses echo the (plaintext) password by design — some assertions rely on it.

## CI

- `.github/workflows/gradle.yml` — build & test on push/PR to master|main across a JDK 17/21
  matrix, with Gradle caching and JUnit check-annotation reporting.
- `.github/workflows/api-spec.yml` — bonus: runs the RealWorld Postman collection against a
  booted server; `continue-on-error` because stubbed endpoints fail (informational only).
- `.github/workflows/claude.yml` — Claude Code agent; `@claude` in an issue/comment opens a PR.
