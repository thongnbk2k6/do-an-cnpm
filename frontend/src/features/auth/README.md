# auth

Status: planned. API-01–06.

TODO: Login/register/reset/refresh; decide token transport and persistence first.

Add `api/`, `components/`, `hooks/` and feature state only when the first screen needs them. Keep business validation authoritative on the backend. Use `shared/api/httpClient.js`; do not duplicate fetch/error/token logic.
