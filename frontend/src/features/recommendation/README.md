# recommendation

Status: planned. API-30–34.

TODO: Input, constraint confirmation, status, refinement and fallback.

Add `api/`, `components/`, `hooks/` and feature state only when the first screen needs them. Keep business validation authoritative on the backend. Use `shared/api/httpClient.js`; do not duplicate fetch/error/token logic.
