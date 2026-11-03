# commerce

Status: skeleton only. Business controllers, DTOs, use cases and persistence are not implemented.

## Assigned endpoints

| ID | Endpoint | Status |
|---|---|---|
| API-35 | `GET /cart` | TODO |
| API-36 | `POST /cart/items` | TODO |
| API-37 | `PATCH /cart/items/{itemId}` | TODO |
| API-38 | `DELETE /cart/items/{itemId}` | TODO |
| API-39 | `DELETE /cart/items` | TODO |
| API-40 | `PUT /cart/promotion` | TODO |
| API-41 | `DELETE /cart/promotion` | TODO |
| API-42 | `POST /cart/price-confirmations` | TODO |
| API-43 | `POST /checkout/previews` | TODO |
| API-44 | `POST /orders` | TODO |
| API-45 | `POST /orders/{orderId}/payment-attempts` | TODO |
| API-46 | `GET /orders` | TODO |
| API-47 | `GET /orders/{orderId}` | TODO |
| API-48 | `POST /orders/{orderId}/cancellations` | TODO |
| API-63 | `GET /admin/promotions` | TODO |
| API-64 | `GET /admin/promotions/{promotionId}` | TODO |
| API-65 | `POST /admin/promotions` | TODO |
| API-66 | `PATCH /admin/promotions/{promotionId}` | TODO |
| API-67 | `PATCH /admin/promotions/{promotionId}/status` | TODO |
| API-81 | `GET /integrations/payments/vnpay/ipn` | TODO |
| API-29 | `POST /cart/builds` | TODO |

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
