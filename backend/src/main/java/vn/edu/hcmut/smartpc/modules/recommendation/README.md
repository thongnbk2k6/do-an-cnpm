# Recommendation

Phase 7 implements Core backend orchestration. AI proposes product IDs from a bounded catalog pool; Core owns catalog access, current prices, availability and deterministic validation. The external AI service and frontend remain separate work.

| ID | Endpoint | Success |
|---|---|---|
| API-30 | `POST /api/v1/recommendation-requests` | 201 `NEEDS_CONFIRMATION`, or 200 `FALLBACK` |
| API-31 | `GET /api/v1/recommendation-requests/{requestId}` | 200 |
| API-32 | `POST /api/v1/recommendation-requests/{requestId}/confirmations` | 200 |
| API-33 | `POST /api/v1/recommendation-requests/{requestId}/refinements` | 200 |
| API-34 | `POST /api/v1/recommendation-requests/{requestId}/guided-fallback` | 200 |

## Input and states

Start with either `{"mode":"PROMPT","prompt":"A quiet gaming PC"}` or `{"mode":"GUIDED","guidedValues":{"budgetVnd":20000000,"useCase":"GAMING"}}`. Do not send both prompt and guided values. Optional constraints are `useCase` (`GAMING`, `OFFICE`, `CONTENT`, `PROGRAMMING`, `GENERAL`), `resolution`, `preferredBrands` and `priorities` (component category codes). Budget is an integer within 1..1,000,000,000 VND and is required at confirmation. Brand and category preferences are sent to AI; they are not guaranteed performance or hard product restrictions.

Confirm or refine using `{"constraints":{"budgetVnd":20000000,"useCase":"GAMING"}}`. These operations replace the complete constraints; omitted optional fields are cleared. Confirmation is available from `NEEDS_CONFIRMATION`, `FALLBACK`, `COMPLETED` and `NO_VALID_BUILD`. Refinement requires `COMPLETED` or `NO_VALID_BUILD`. Guided fallback is available from any state, is idempotent, clears previous results and returns the preserved prompt and constraints as form prefill. Confirmation can retry from fallback after AI becomes available.

`COMPLETED` contains only complete, compatible builds with sufficient current stock and a total within budget. Technical `validation.valid` retains the PC Builder meaning; `validation.withinBudget` and `validation.available` report the additional recommendation constraints. `NO_VALID_BUILD` contains unsuccessful candidates and their validation results, or an empty list when the catalog pool is empty. `fullyVerified` retains PC Builder's missing-data semantics; warnings remain visible.

## Ownership

Authenticated requests use the `CUSTOMER` ID from the JWT. A different user or guest receives 404. Guest creation returns a 256-bit `X-Guest-Token` response header. Send that token in the same header for subsequent operations. The database stores only its SHA-256 hash. Request UUIDs alone do not grant access. Guest requests remain token-owned after login; automatic transfer to an account is outside this phase. Keep tokens out of URLs and logs.

## Pool and repair

Catalog selection ranks products within each of eight categories by distance to a category budget target and then UUID, limits each category to 15 products, and loads product/spec snapshots in batches. Only products with stock and unit price within the total budget are included. The existing catalog schema has no active flag; products present in the catalog are treated as listed. Category targets use CPU 25%, GPU 30%, motherboard 12%, memory 8%, storage 8%, PSU 7%, case 5% and cooler 5% as selection heuristics. AI receives the full user constraints.

Core rejects malformed AI output, unknown IDs, mismatched categories, duplicate lines, insufficient pool stock, multiple single-slot components and category quantity totals above eight for memory/storage. It accepts at most three candidates with sixteen lines each. Each candidate is evaluated through `pcbuilder.api.PcBuilderFacade`; returned item prices and totals come from that same evaluation rather than the earlier pool snapshot.

Repair makes at most three changes per candidate and re-evaluates after every change. Each step replaces one implicated product with a same-category, unused, non-rejected product that has enough stock. It prefers the most expensive option within the remaining pool-based budget, otherwise the cheapest, with the smaller UUID breaking ties. It handles blocking findings and stock issues, stops when no replacement exists, and never assumes a replacement is compatible. Missing categories and budget-only failures are returned for refinement. This bounded heuristic may fail to find an existing valid build. After a change, the old AI explanation is replaced with a neutral repair note. Duplicate final configurations are omitted.

## AI transport

The adapter implements the following HTTP contract, based on the supplied Phase 7 draft. It still needs end-to-end confirmation with the deployed AI service:

- `POST {AI_BASE_URL}/v1/constraints:extract`: `{"prompt":"..."}` → a constraints object at the JSON root.
- `POST {AI_BASE_URL}/v1/builds:recommend`: `{constraints, candidatePool, maxCandidates:3}` → `{candidates:[{explanation,lines:[{category,productId,quantity}]}]}`. Each pool item includes `productId`, `category`, `name`, `brand`, `unitPriceVnd`, `availableQuantity` and `specs`. Quantities must be integers and IDs must come from the pool.
- Optional authentication: `Authorization: Bearer {AI_API_KEY}`. No automatic retries or redirects.

Environment settings: `AI_BASE_URL` and `AI_API_KEY` default to empty; `AI_CONNECT_TIMEOUT` defaults to `PT0.5S` and `AI_TOTAL_TIMEOUT` to `PT1.5S` per HTTP request. These are configurable transport limits, not a measured end-to-end latency guarantee. Empty base URL, network errors, timeouts, non-2xx responses and invalid AI output produce HTTP 200 `FALLBACK`. Prompt and submitted constraints are persisted for manual use. Internal catalog/database failures are not classified as AI failures.

Database reads and writes use short transactions; AI calls, pool loading and validation run outside the request transaction. Saving uses the version loaded before the AI call, returning 409 `CONCURRENT_UPDATE` if another operation changed or deleted the request. Results are snapshots; purchase-time validation still belongs to PC Builder/Commerce.

Candidates whose products are deleted, recategorized into an invalid composition or become impossible to price during the AI call are rejected through the public PC Builder error contract. Other valid candidates can still complete; if none survives, Core returns fallback with the submitted constraints. Unexpected database or engine failures still propagate as internal errors.

## Verification

The unit suite focuses on AI output validation, pool eligibility, replacement selection and orchestration decisions: bounded repair, budget/stock admission, transaction lifetime and concurrent updates. Constructor/getter checks, formatting-only cases and repeated lifecycle/ownership checks are omitted. HTTP tests own transport and authorization contracts; database tests own SQL, persistence and migration behavior.

Tests use real Jackson and Spring MVC/security. `RecommendationPersistenceIntegrationTest` uses a disposable PostgreSQL 16 container by default, covering migration, JSONB, optimistic locking, catalog selection, guest authorization and orchestration through the real PC Builder facade. Alternatively, use an empty disposable database with `-Dtest.postgres.url=jdbc:postgresql://localhost:PORT/DATABASE`, plus `-Dtest.postgres.user` and `-Dtest.postgres.password`. Never use an application database for these tests.
