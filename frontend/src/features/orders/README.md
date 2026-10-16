# orders

Status: planned. API-46–48.

TODO: Order history, detail/tracking and eligible cancellation.

Add `api/`, `components/`, `hooks/` and feature state only when the first screen needs them. Keep business validation authoritative on the backend. Use `shared/api/httpClient.js`; do not duplicate fetch/error/token logic.
