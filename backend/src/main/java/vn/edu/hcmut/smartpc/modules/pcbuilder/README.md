# pcbuilder

Status: Compatibility Phases 1–2 and stateless Builder Phase 3 are implemented. Saved builds and rule administration remain TODO.

## Implemented guest endpoints

| Method | Endpoint | Purpose |
|---|---|---|
| POST | `/api/v1/builds/validations` | Evaluate a stateless build and return completeness, compatibility and price. |
| POST | `/api/v1/builds/alternatives` | Find available, compatible replacements for one product in a stateless build. |

Catalog product reads use the public `catalog.api` boundary. Availability is derived from the current `product.stock_quantity` column.

## Assigned endpoints

| ID | Endpoint | Status |
|---|---|---|
| API-18 | `POST /builds` | TODO |
| API-19 | `GET /builds` | TODO |
| API-20 | `GET /builds/{buildId}` | TODO |
| API-21 | `PATCH /builds/{buildId}` | TODO |
| API-22 | `DELETE /builds/{buildId}` | TODO |
| API-23 | `POST /builds/{buildId}/copies` | TODO |
| API-24 | `POST /builds/{buildId}/items` | TODO |
| API-25 | `PATCH /builds/{buildId}/items/{itemId}` | TODO |
| API-26 | `DELETE /builds/{buildId}/items/{itemId}` | TODO |
| API-27 | `GET /builds/{buildId}/items/{itemId}/alternatives` | TODO |
| API-28 | `POST /builds/{buildId}/validations` | TODO |
| API-56 | `GET /admin/compatibility-rules` | TODO |
| API-57 | `GET /admin/compatibility-rules/{ruleId}` | TODO |
| API-58 | `PATCH /admin/compatibility-rules/{ruleId}/parameters` | TODO |
| API-59 | `POST /admin/compatibility-rules/{ruleId}/test-cases` | TODO |
| API-60 | `DELETE /admin/compatibility-rules/{ruleId}/test-cases/{testCaseId}` | TODO |
| API-61 | `POST /admin/compatibility-rules/{ruleId}/test-runs` | TODO |
| API-62 | `PATCH /admin/compatibility-rules/{ruleId}/status` | TODO |

## Implementation checklist

- [ ] Agree remaining request/response DTOs and state transitions with `docs/openapi.yaml`.
- [x] Add stateless composition, completeness and validity rules without Spring/JPA dependencies.
- [x] Define the evaluation use case and Catalog outbound port.
- [x] Implement guest evaluation endpoints with Bean Validation.
- [x] Permit only the two stateless guest endpoints; saved-build routes still require authentication.
- [ ] Add persistence adapters after approved migrations.
- [ ] Implement saved-build ownership, management and rule administration.
- [x] Update module API status.

Other modules may call only the explicit `api` boundary. Do not import their repositories, JPA entities or web DTOs. Keep transactions in the application boundary.
