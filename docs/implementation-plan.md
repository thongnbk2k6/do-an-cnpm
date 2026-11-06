# Implementation plan

## Current status

- [x] React/Vite entry point and build/lint configuration.
- [x] Spring Boot entry point, health endpoint and fail-closed security scaffold.
- [x] Module/package responsibilities and feature placeholders.
- [x] Inventory of 82 planned endpoints and draft OpenAPI.
- [ ] Agree request/response DTOs, exact success statuses and errors for each operation.
- [ ] Complete all 82 business APIs. Phase 7 now implements the Core recommendation endpoints API-30–34; see the module README and OpenAPI for contracts and verification. Other modules retain their own progress.
- [ ] Add database, migrations, auth, provider integration and product UI.

## Work in vertical slices

1. Review Task 3.1 and cross-model issues; finalize DTOs and interfaces for the first slice.
2. Authentication and catalog: API-01–17; add persistence and authorization deliberately.
3. Manual builder: API-18–29; owned components, completeness, compatibility and versioning.
4. Cart, checkout and COD: API-35–48; atomic stock handling and repeat-safe checkout.
5. Provider integrations and fulfillment: API-68–73, API-81–82; sandbox contracts and authenticated callbacks.
6. AI: API-30–34; extraction/confirmation, catalog grounding, deterministic validation and fallback.
7. Administration, rules, promotions, users, reports and audit: API-49–67, API-74–80.

Order can overlap between team members after interface agreement. Do not implement all controllers first and call the result an MVP.

## Definition of done per endpoint

- [ ] Use case/source and owner assigned.
- [ ] OpenAPI request, success response, examples and failure responses reviewed.
- [ ] Typed controller/DTO → use case → domain/ports → adapter, as required.
- [ ] Validation, permission and resource ownership enforced on the server.
- [ ] Data persisted or real integration performed, if applicable.
- [ ] Important success/failure tests pass; relevant duplicate/concurrency scenarios covered.
- [ ] `api-design.md` and `x-implementation-status` updated honestly.

## Skeleton versus implementation

Package documentation and TODOs are architecture placeholders, not functionality. Do not add fake `200 OK`, hard-coded tokens, fake payments or an unauthenticated catch-all router for the 82 operations.

Use module README endpoint assignments for splitting work. API-29 is owned by commerce even though it is presented in the PC Builder functional group. API-81 is commerce; API-82 is fulfillment.
