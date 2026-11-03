# administration

Status: planned. API-49–80.

TODO: Compose separate catalog, rule, promotion, order, user, report and audit features as implemented.

Add `api/`, `components/`, `hooks/` and feature state only when the first screen needs them. Keep business validation authoritative on the backend. Use `shared/api/httpClient.js`; do not duplicate fetch/error/token logic.
