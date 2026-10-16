# recommendation

Status: skeleton only. Business controllers, DTOs, use cases and persistence are not implemented.

## Assigned endpoints

| ID | Endpoint | Status |
|---|---|---|
| API-30 | `POST /recommendation-requests` | TODO |
| API-31 | `GET /recommendation-requests/{requestId}` | TODO |
| API-32 | `POST /recommendation-requests/{requestId}/confirmations` | TODO |
| API-33 | `POST /recommendation-requests/{requestId}/refinements` | TODO |
| API-34 | `POST /recommendation-requests/{requestId}/guided-fallback` | TODO |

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
