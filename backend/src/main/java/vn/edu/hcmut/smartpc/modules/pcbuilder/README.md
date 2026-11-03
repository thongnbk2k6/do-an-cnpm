# pcbuilder

Status: skeleton only. Business controllers, DTOs, use cases and persistence are not implemented.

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

- [ ] Agree request/response DTOs and state transitions with `docs/openapi.yaml`.
- [ ] Add domain model and rules without Spring/JPA dependencies.
- [ ] Define use cases and outbound ports required by the first workflow.
- [ ] Implement typed HTTP controllers with Bean Validation.
- [ ] Add permission and resource ownership checks.
- [ ] Add persistence adapters after approved migrations.
- [ ] Test success, invalid input, permissions and relevant business failures.
- [ ] Update API status and documentation.

Other modules may call only the explicit `api` boundary. Do not import their repositories, JPA entities or web DTOs. Keep transactions in the application boundary.
