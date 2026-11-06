# PC Builder

Status: compatibility Phases 1–2, stateless evaluation Phase 3, saved-build management Phase 4, and PC Builder's Phase 5 alternatives/facade are implemented. Commerce integration and compatibility-rule administration are tracked separately.

## Implemented endpoints

| ID | Method | Endpoint | Access |
|---|---|---|---|
| — | POST | `/api/v1/builds/validations` | Guest stateless evaluation |
| — | POST | `/api/v1/builds/alternatives` | Guest stateless alternatives |
| API-18 | POST | `/api/v1/builds` | CUSTOMER; creates an owned saved build |
| API-19 | GET | `/api/v1/builds` | CUSTOMER; lists only the caller's builds |
| API-20 | GET | `/api/v1/builds/{buildId}` | CUSTOMER; returns build and current evaluation |
| API-21 | PATCH | `/api/v1/builds/{buildId}` | CUSTOMER; updates name and/or target budget |
| API-22 | DELETE | `/api/v1/builds/{buildId}` | CUSTOMER; deletes an owned build |
| API-23 | POST | `/api/v1/builds/{buildId}/copies` | CUSTOMER; copies an owned build |
| API-24 | POST | `/api/v1/builds/{buildId}/items` | CUSTOMER; adds or replaces a component |
| API-25 | PATCH | `/api/v1/builds/{buildId}/items/{itemId}` | CUSTOMER; changes quantity or product |
| API-26 | DELETE | `/api/v1/builds/{buildId}/items/{itemId}` | CUSTOMER; removes a component |
| API-27 | GET | `/api/v1/builds/{buildId}/items/{itemId}/alternatives` | CUSTOMER; alternatives for an owned build item |
| API-28 | POST | `/api/v1/builds/{buildId}/validations` | CUSTOMER; evaluates a saved build |

Saved-build routes take the owner ID from the authenticated JWT. `itemId` is the product UUID because `build_item` uses `(build_id, product_id)` as its primary key. Mutations accept an optional numeric `If-Match` entity tag and return the new version in `ETag`; JPA optimistic locking detects concurrent writes when the header is omitted.

Catalog reads use the public `catalog.api` boundary. Availability is derived from the current `product.stock_quantity` column. `V3__backfill_build_item_category.sql` backfills existing item categories before the persistence adapter reads them.

## Evaluation and alternatives

- A CPU with `integrated_gpu=false` requires a dedicated GPU. Without one, completeness reports a missing GPU and purchase validity is false. Unknown `integrated_gpu` retains the existing missing-data warning policy.
- RAM module count and capacity are checked independently. Known storage counts are checked even when another drive has missing data. A missing-data warning never hides an already-provable capacity violation; both findings may be returned together.
- Guest and saved-build alternatives use `SuggestAlternativesUseCase`. They examine at most 100 available candidates in Catalog's stable price/ID order, independently of the requested result limit (1–20, default 5).
- Candidates must have the correct category, be active, have sufficient stock, and produce no blocking compatibility findings. Incomplete builds can receive suggestions; their evaluation still reports `complete=false`, `valid=false`, and the missing components.
- With a budget, ranking prefers builds within budget, then the smallest budget difference, then total price and product ID. Without a budget, ranking prefers lower total price and product ID. Rankings cover the bounded candidate pool, not the entire Catalog.
- Catalog data is loaded in batches and reused while evaluating substitutes. Each alternative keeps the existing product-plus-full-evaluation HTTP response.

## Module API and Commerce contract

`PcBuilderFacade.validateBuildForPurchase` requires an owned saved build with `valid=true`. Commerce owns API-29 (`POST /cart/builds`) and checks stock and price before purchase.

`validateCartItemsCompatibility` accepts **one PC configuration at a time**, not a combined cart containing multiple PCs. It rejects multiple single-slot products or single-slot quantities above one before running the engine. It checks compatibility only: a partial set of components may be compatible, and this result alone does not authorize a whole-PC purchase. Commerce must retain configuration context and check completeness for whole-PC purchases.

Reporting receives `BuildDemandDto.categoryCode` as a string; public API types do not expose internal domain types. ArchUnit enforces this boundary.

## HTTP errors and diagnostics

PC Builder controllers use Spring MVC's `ResponseEntityExceptionHandler` with the existing `ApiError` envelope. Business errors retain their existing HTTP status codes. User-facing messages, rule names/descriptions, templates and suggested actions use Vietnamese; error codes, JSON fields and template placeholders remain stable English identifiers. `ValidationMessages.properties` supplies Vietnamese Bean Validation messages. Unexpected controller errors return HTTP 500 with `INTERNAL_ERROR` and a generic Vietnamese message; the exception is logged on the server. Authentication and access-denied exceptions remain handled by Spring Security as 401/403. Technical logs and startup diagnostics may remain in English.

Requests under `/api/v1/builds` and `/api/v1/admin/compatibility-rules`, including nested paths, receive a server-generated `X-Request-ID` response header. The same value is placed in the logging MDC as `requestId`, and Spring Boot's log-level pattern includes it. The filter runs before Spring Security so rejected requests also receive the header, and restores the prior MDC value when the request finishes. Caller-provided request IDs are not reused. Other routes retain their existing request handling.

Actuator exposes `health` and `metrics`. Health remains public with details hidden; metrics require a valid `STAFF` or `OWNER` JWT. Use `GET /actuator/metrics/pcbuilder.compatibility.rule.failures` to inspect the counter of failed rule executions during runtime compatibility checks, including checks made while evaluating alternatives or recommendation candidates. Normal incompatibility and missing-spec findings do not increase this counter. Administrator golden/DB test runs use their separate evaluator and do not contribute to the runtime counter. The counter is in memory per application instance and has no product, build or user ID tags.

Spring Boot's existing `http.server.requests` metric remains available for HTTP latency and status analysis. A `RULE_FAILURE` finding can appear in an HTTP 200 evaluation response, so the dedicated counter is needed to identify rule execution errors separately from HTTP failures. Existing rule-cache health checks, cache/engine logs and rule administration audit logs remain in place.

## Golden rule scenarios

The single built-in golden data set lives in `src/main/resources/compatibility/golden`, so it is packaged with the application. CI and the runtime rule gate use the same `GoldenCaseSourceAdapter`, `RuleTestSuite`, and compatibility engine. Test resources contain only test-specific fixtures, not a second copy of the built-in golden files.

Each golden case includes `name`, `tag`, `components`, `expected`, and optional integer `parameters`. Each rule covers `NORMAL`, `EDGE`, `FAILURE`, and `MISSING_DATA`. Parameters explicitly provided by a golden case override the corresponding candidate-rule parameters for that case only; unspecified parameters retain the candidate values. Database test cases always run with the proposed rule configuration. Test overrides never modify the saved configuration or cache.

API-61 reports both database and golden results. A missing, malformed, mismatched or empty golden suite is a failed `GOLDEN` result. Passing database cases cannot hide this failure. Enabling a rule or changing an active rule's parameters is refused with `RULE_TESTS_FAILING` until the whole suite passes.

## Still TODO

| ID | Endpoint | Status |
|---|---|---|
| API-29 / API-43–44 | Commerce calls into the facade for cart/checkout | Integration pending in Commerce |
| API-56–62 | Compatibility-rule administration | TODO |

Transactions are run through the `UnitOfWork` port and implemented by the persistence adapter. Other modules may call only the explicit `api` boundary; do not import their repositories, JPA entities or web DTOs.
