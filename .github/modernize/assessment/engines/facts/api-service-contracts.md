# API & Service Communication Contracts

R Joyas exposes 45 versioned REST endpoints for identity, catalog, orders, payments, content and store administration. The browser makes synchronous HTTP requests; the backend also calls Flow, Google token verification and optionally Cloudinary.

## Service Catalog

| Service | Port | Category | Purpose |
|---|---:|---|---|
| `r-joyas-frontend` | 5173 local | Client | Storefront and admin interface; development proxy for API and images |
| `r-joyas-backend` | 8080 | API Layer and Business | Versioned API for identity, catalog, checkout, CMS and administration |
| Flow | External HTTPS | External payment | Payment creation and status verification |
| Google token info | External HTTPS | External identity | Verify Google ID tokens |
| Cloudinary | External HTTPS, optional | External media | Remote image uploads |

## API Endpoints Inventory

The complete request and response examples are maintained in `docs-proyecto/Documentacion_APIs_R_Joyas.md`. The endpoints below are grouped by controller; paths are relative to `/api/v1`.

| Service | Method | Path | Request Type | Response Type |
|---|---|---|---|---|
| Auth | POST | `/auth/register` | `RegisterRequest` JSON | Session map and access cookie |
| Auth | POST | `/auth/login` | `LoginRequest` JSON | Session map and access cookie |
| Auth | POST | `/auth/google` | `GoogleRequest` JSON | Session map and access cookie |
| Auth | POST | `/auth/logout` | No body | 204 and expired cookie |
| Auth | POST | `/auth/refresh` | No body | 501; not implemented |
| Products | GET | `/products` | None | `ProductPublicDTO[]` |
| Products | GET | `/products/recommendations` | None | `ProductPublicDTO[]` |
| Products | GET | `/products/{slug}` | Path parameter | `ProductPublicDTO` |
| Admin products | GET, POST, PUT, DELETE | `/admin/products[/{id}]` | `ProductAdminDTO` for writes | Admin product DTO or 204 |
| Blog | GET | `/blog` | None | Published `BlogView[]` |
| Blog | GET | `/blog/{slug}` | Path parameter | Published `BlogView` |
| About content | GET | `/content/about` | None | `AboutView` |
| Admin CMS | GET, POST, PUT, DELETE | `/admin/blog[/{id}]` | `BlogRequest` for writes | Blog DTO or 204 |
| Admin CMS | PUT | `/admin/content/about` | `AboutRequest` | `AboutView` |
| Payments | POST | `/payments/flow/create` | `CreateFlowOrderRequest` | `PaymentStart` |
| Payments | POST | `/payments/flow/confirm` | Token query | 200 empty response |
| Payments | GET | `/payments/flow/return` | Token query | Redirect to receipt |
| Orders | GET | `/orders/{saleCode}/invoice` | Path parameter | `InvoiceView` |
| Admin orders | GET, PATCH | `/admin/orders[/{saleCode}/cancel]` | Optional status query | `AdminOrderView[]` or `AdminOrderView` |
| Admin credit notes | GET | `/admin/credit-notes[/{code}]` | Optional path parameter | Credit note DTO |
| Admin credit notes | POST | `/admin/orders/{saleCode}/credit-notes` | `IssueRequest` | `CreditNoteView` |
| Logistics | GET | `/logistics/config` | None | Public config |
| Admin logistics | GET, PUT | `/admin/logistics[/{config}]` | Config update | Admin config |
| Admin logistics | PUT | `/admin/logistics/rates/{id}` | Rate update | Rate DTO |
| Contact | POST | `/contact-messages` | `MessageRequest` | 201 `MessageView` |
| Admin messages | GET, PATCH | `/admin/contact-messages[/{id}]` | Optional status query | Message list or updated DTO |
| Admin users | GET, POST, PUT, DELETE | `/admin/users[/{id}]` | `UserRequest` for writes | User DTO or 204 |
| Admin media | POST | `/admin/media/images` | Multipart image | Stored image URL and storage kind |
| Admin payments | GET, PUT | `/admin/payment-settings` | `SettingsRequest` | Masked settings view |
| Admin reports | GET | `/admin/reports/export.xlsx` | Optional date range | Four-sheet XLSX |
| Admin reports | GET | `/admin/reports/sales.xlsx` | None | Sales XLSX |

No REST cart endpoint exists; cart state is browser localStorage and order creation is the server-side validation boundary.

## Management & Observability Endpoints

| Service | Endpoint | Custom Metrics |
|---|---|---|
| Backend | `/swagger-ui.html` | None found |
| Backend | `/api-docs` | OpenAPI document |
| Backend | Actuator endpoints | Spring Boot Actuator is not configured |

## DTOs & Contracts

Public product responses use the immutable Java record `ProductPublicDTO`, which intentionally excludes `costPrice`, profit and margin. Administrative catalog uses `ProductAdminDTO`. Authentication request records and session maps cover login and token issuance. `OrderService` owns order request, payment result, invoice and admin-order records. `FlowPaymentService` owns Flow request/result views. `BlogPostService` and `AboutContentService` expose immutable request and response records. `CreditNoteService`, `ContactMessageService`, `LogisticsConfigService`, `PaymentSettingsService` and `AdminUserService` expose their own request/view records. Jackson serializes JSON; Springdoc provides OpenAPI UI and schema.

There is no gateway-level aggregation service and no GraphQL or protobuf contract.

## Communication Patterns

- Client-to-backend calls use synchronous HTTP REST under `/api/v1`. Vite proxies `/api` and `/uploads` during development.
- Services call repositories directly within one process and database. There is no message queue or asynchronous event bus.
- Authentication uses short-lived signed JWT access tokens, with server-side lookup of user active state and role on bearer requests. Google ID tokens are verified through Google's HTTPS token-info endpoint.
- Administrative authorization uses Spring Security role checks and `@PreAuthorize` on catalog endpoints.
- Flow requests use sorted parameters signed with HMAC-SHA256. On Flow confirmation, the backend queries Flow status before applying the transactional stock change.
- No retry policy, circuit breaker, client-side load balancing or service discovery is configured. External API errors propagate to the API error handler or caller.
- HTTPS is used for external provider calls. Local application URLs use HTTP; production TLS must be terminated by the hosting platform or reverse proxy.
- The API refresh endpoint is a placeholder and returns 501; there is no refresh-token exchange.

## Service Technology Matrix

| Service | Web | Data Access | Discovery | Gateway | Actuator | Cache | Metrics |
|---|---|---|---|---|---|---|---|
| Frontend | React and Vite | Browser localStorage | None | Vite dev proxy only | None | Browser cart state | None |
| Backend | Spring MVC | Spring Data JPA | None | None | None | None | None |

## Service Communication Sequence

<!-- mermaid-checked: every participant uses `participant Id as "Label"`, no \n in aliases/messages/notes, every alt/opt/loop closed by end, no `:` inside any alias -->
```mermaid
sequenceDiagram
    participant Browser as "Browser"
    participant React as "React Frontend"
    participant Api as "Spring REST API"
    participant Security as "JWT and Role Security"
    participant Service as "Application Service"
    participant Database as "Relational Database"
    participant Flow as "Flow API"

    Browser->>React: Search catalog or start checkout
    React->>Api: Send versioned REST request
    Api->>Security: Validate bearer token when present
    Security-->>Api: Current role and active account
    Api->>Service: Dispatch authorized operation
    Service->>Database: Read or update store data
    Database-->>Service: Entities and query results
    opt Payment creation or status confirmation
        Service->>Flow: Send signed request over HTTPS
        alt Provider responds successfully
            Flow-->>Service: Return payment session or verified status
        else Provider fails or times out
            Flow-->>Service: Return provider error
            Service-->>Api: Propagate explicit error response
        end
    end
    Service-->>Api: Return DTO or explicit error
    Api-->>React: HTTP response
    React-->>Browser: Render result
```
