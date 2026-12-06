# Architecture decisions

## Accepted for this scaffold

- One repository with `frontend/`, `backend/`, `docs/` and a root README.
- React + Vite, JavaScript; Spring Boot 3.5 on Java 17 with Maven Wrapper.
- The core backend is a modular monolith. The eight packages refine the broader business groups described in Task 3.2; they are not eight deployable services.
- Clean Architecture dependency intent: domain has no Spring/JPA/HTTP imports; application depends on domain and ports; adapters implement ports; configuration wires concrete classes.
- Cross-module calls use an explicit `api` boundary. Share neither repositories nor persistence entities nor HTTP DTOs.
- Use `adapter/inbound/web` for incoming HTTP adapters; use `adapter/out` for outbound integrations and persistence. These names describe direction relative to the application.
- No generic BaseController/BaseService/BaseRepository, event bus, broker, CQRS or premature microservices.
- Avoid empty controllers, dummy DTOs and invented DB entities. Create concrete types when an approved endpoint/use case needs them.

## Runtime scope

The only intended public runtime endpoint is `GET /actuator/health`. All other routes fail closed. There is no JWT implementation, business controller, datasource, provider client, AI execution or production security setup yet.

Frontend development calls relative `/api/v1` paths. Vite proxies `/api` to localhost:8080; no permissive CORS policy is introduced. In Docker Compose, Nginx (`frontend/nginx.conf`) is the same-origin reverse proxy and round-robin load balancer for `backend1`–`backend3`; backends expose no host port (see README, "Load balancing").

## Transaction and integration decisions to make before checkout

- Stock reserve/commit/release and order creation consistency.
- Checkout idempotency keys and provider-reference uniqueness.
- Payment callbacks independent of browser return routes.
- Shipment cardinality/state transitions and duplicate/stale event handling.
- Notifications after commit with a retry strategy; add an outbox only when justified.
- AI service remains a separate deployment according to 3.2. This repository reserves an outbound port/adapter in `recommendation`; no separate service source is created here as requested.

Do not describe any of these future decisions as already implemented.
