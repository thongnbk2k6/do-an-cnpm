# identity

Status: skeleton only. Business controllers, DTOs, use cases and persistence are not implemented.

## Assigned endpoints

| ID | Endpoint | Status |
|---|---|---|
| API-01 | `POST /auth/register` | TODO |
| API-02 | `POST /auth/login` | TODO |
| API-03 | `POST /auth/refresh` | TODO |
| API-04 | `POST /auth/logout` | TODO |
| API-05 | `POST /auth/password-reset-requests` | TODO |
| API-06 | `POST /auth/password-resets` | TODO |
| API-07 | `GET /me` | TODO |
| API-08 | `PATCH /me` | TODO |
| API-09 | `PUT /me/password` | TODO |
| API-10 | `GET /me/addresses` | TODO |
| API-11 | `POST /me/addresses` | TODO |
| API-12 | `PATCH /me/addresses/{addressId}` | TODO |
| API-13 | `DELETE /me/addresses/{addressId}` | TODO |
| API-14 | `PUT /me/default-address` | TODO |
| API-74 | `GET /admin/users` | TODO |
| API-75 | `POST /admin/staff` | TODO |
| API-76 | `PATCH /admin/users/{userId}/status` | TODO |
| API-77 | `PUT /admin/staff/{staffId}/permissions` | TODO |

## Implementation checklist

- [ ] Agree request/response DTOs and state transitions with `docs/openapi.yaml`.
- [ ] Add domain model and rules without Spring/JPA dependencies.
- [ ] Define use cases and outbound ports required by the first workflow.
- [ ] Implement typed HTTP controllers with Bean Validation.
- [ ] Add permission and resource ownership checks.
- [ ] Add persistence adapters after approved migrations.
- [ ] Test success, invalid input, permissions and relevant business failures.
- [ ] Update API status and documentation.

Other modules may call only the explicit `api` boundary. Do not import their repositories, JPA entities or web DTOs. Keep transactions in the application boundary.
