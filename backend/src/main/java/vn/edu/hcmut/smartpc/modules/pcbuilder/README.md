# PC Builder

Status: compatibility Phases 1–2, stateless evaluation Phase 3, and saved-build management Phase 4 are implemented. Compatibility-rule administration remains TODO.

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
| API-28 | POST | `/api/v1/builds/{buildId}/validations` | CUSTOMER; evaluates a saved build |

Saved-build routes take the owner ID from the authenticated JWT. `itemId` is the product UUID because `build_item` uses `(build_id, product_id)` as its primary key. Mutations accept an optional numeric `If-Match` entity tag and return the new version in `ETag`; JPA optimistic locking detects concurrent writes when the header is omitted.

Catalog reads use the public `catalog.api` boundary. Availability is derived from the current `product.stock_quantity` column. `V3__backfill_build_item_category.sql` backfills existing item categories before the persistence adapter reads them.

## Still TODO

| ID | Endpoint | Status |
|---|---|---|
| API-27 | `GET /builds/{buildId}/items/{itemId}/alternatives` | TODO |
| API-56–62 | Compatibility-rule administration | TODO |

Transactions are run through the `UnitOfWork` port and implemented by the persistence adapter. Other modules may call only the explicit `api` boundary; do not import their repositories, JPA entities or web DTOs.
