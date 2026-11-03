# fulfillment

Status: skeleton only. Business controllers, DTOs, use cases and persistence are not implemented.

## Assigned endpoints

| ID | Endpoint | Status |
|---|---|---|
| API-68 | `GET /admin/orders` | TODO |
| API-69 | `PATCH /admin/orders/{orderId}/status` | TODO |
| API-70 | `POST /admin/orders/{orderId}/shipments` | TODO |
| API-71 | `POST /admin/orders/{orderId}/delivery-syncs` | TODO |
| API-72 | `POST /admin/payments/{paymentId}/cod-confirmations` | TODO |
| API-73 | `POST /admin/payments/{paymentId}/refund-confirmations` | TODO |
| API-82 | `POST /integrations/delivery/{provider}/webhook` | TODO |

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
