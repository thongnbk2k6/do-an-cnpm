# Verification

Validated on 2026-10-16 using Node 24.19.0 and OpenJDK 17.0.20.

| Check | Result |
|---|---|
| Frontend `npm install` and lockfile creation | Passed |
| Frontend `npm run lint` | Passed |
| Frontend `npm run build` | Passed |
| Backend `./mvnw verify` | Passed; executable Spring Boot JAR built |
| Spring Boot/MockMvc security smoke tests | 4 passed, 0 failures/errors/skipped |
| OpenAPI parser/schema validation | Passed for OpenAPI 3.0.3 |
| API inventory | Exactly 82 unique operations/IDs, all `planned` |
| Module assignment | Each of 82 operations assigned to exactly one backend module |

The backend tests verify public health, no health details, blocked planned login/catalog and blocked provider callback before signature verification exists. They do not validate unimplemented business functionality.

No database, real account, payment provider, delivery provider or AI service was connected. Business endpoint implementation remains **0/82**. Draft success responses and operation-specific request/response schemas still require team review.

Mockito subclass mock-maker configuration is documented under `backend/src/test/README.md`; it avoids JVM self-attachment in restricted containers without changing runtime behavior.
