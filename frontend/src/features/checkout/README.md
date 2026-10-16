# checkout

Status: planned. API-43–45.

TODO: Preview, order creation, payment redirection and retries.

Add `api/`, `components/`, `hooks/` and feature state only when the first screen needs them. Keep business validation authoritative on the backend. Use `shared/api/httpClient.js`; do not duplicate fetch/error/token logic.
