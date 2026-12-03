# Core Business Workflows

R Joyas de Plata sells silver jewelry through a public catalog and checkout, with administrators managing inventory, payment operations, returns, delivery rules and editorial content.

## Domain Entities

| Entity | Service / Bounded Context | Description | Key Relationships |
|---|---|---|---|
| `Product` | Catalog | Sellable jewelry and inventory item | Appears in order lines and return lines |
| `User` | Identity and Access | Customer or administrator account | Role and active state govern access |
| `PurchaseOrder` | Sales | Buyer, delivery, payment state and sale total | Contains order lines; may receive credit notes |
| `OrderLine` | Sales | Product snapshot, quantity and calculated subtotal | Belongs to one order and one product |
| `CreditNote` | Returns | Internal partial or total return record | Belongs to one paid order |
| `CreditNoteLine` | Returns | Returned quantity and refund for an order line | Belongs to one note and one order line |
| `StoreLogisticsConfig` | Logistics | Global shipping and tax switches | Used with commune rates during quote |
| `CommuneShippingRate` | Logistics | Region, commune, amount and coverage | Referenced by region and commune values |
| `PaymentSettings` | Payments | Flow environment and encrypted credentials | Used by payment integration |
| `BlogPost` | Editorial | Public or draft advice article | Standalone content aggregate |
| `AboutContent` | Editorial | Editable company story and material content | Single store-level record |
| `ContactMessage` | Customer Support | Customer question or claim and status | Standalone support record |

## Service-to-Domain Mapping

| Service | Domain Context | Owned Entities | External Dependencies |
|---|---|---|---|
| Spring Boot backend | Identity, Catalog, Sales, Payments, Returns, Logistics, Editorial and Support | All persisted domain entities | Flow, Google token verification and optional Cloudinary |
| React frontend | Customer and Admin experience | Browser cart and UI session state | Backend REST API |

The application is a modular monolith, not a set of independently deployed domain services. The relational database is the source of truth for users, products, order state, settings and editorial content.

## Primary Workflows

### Workflow 1: Customer discovers and purchases a product

1. The browser loads public product DTOs and filters them by category and search text.
2. The cart holds product and variant selections in browser localStorage.
3. Checkout validates the customer RUT and delivery selection, then sends buyer details and product identifiers to the payment API.
4. The backend reloads prices and discounts, resolves the commune tariff, validates coverage and uses row locks to verify stock.
5. The backend saves a pending order and calls Flow with sorted parameters signed using HMAC-SHA256. Without Flow credentials in sandbox, it returns a demo payment flow.
6. On confirmation, the backend queries Flow for authoritative payment status. Only an approved payment is confirmed and stock is decremented within a transaction.
7. The client returns to the receipt route and loads the invoice view by sale code.

### Workflow 2: Administrator issues a partial or total return

1. An administrator selects a paid order and identifies the original order lines and quantities to return.
2. The backend locks the order, validates that the return is positive and does not exceed previously unreturned quantities, and locks each affected product.
3. The service calculates refund amounts from the original discounted line subtotal, saves the credit note and replenishes stock in one transaction.
4. If every purchased unit has been returned, the order moves to `DEVUELTA_NC`; otherwise the paid state remains.

### Workflow 3: Administrator manages store content and coverage

Administrators update Blog and About records through protected endpoints. Public pages request persisted content and only display published Blog posts. The logistics screen reads the global switches and commune directory, then persists rate and coverage changes that the next checkout reads.

## Cross-Service Data Flows

There are no backend-to-backend microservice calls or API gateway aggregation. The browser composes UI data from individual REST endpoints. The backend composes payment totals from current products, shipping configuration and commune rates, then persists an order snapshot. The backend calls Flow synchronously to create payment sessions and verify payment status; no retries or circuit-breaker fallback is configured. Google token verification is also synchronous. Local images are read through a Spring resource handler, while uploaded images can be stored in Cloudinary when configured.

## Business Workflow Sequence

<!-- mermaid-checked: every participant uses `participant Id as "Label"`, no \n in aliases/messages/notes, every alt/opt/loop closed by end, no `:` inside any alias -->
```mermaid
sequenceDiagram
    participant Customer as "Customer"
    participant Frontend as "React Checkout"
    participant FlowApi as "Flow Controller"
    participant FlowService as "Flow Payment Service"
    participant OrderService as "Order Service"
    participant Logistics as "Logistics Service"
    participant Database as "Relational Database"
    participant Flow as "Flow Platform"

    Customer->>Frontend: Submit cart and delivery details
    Frontend->>FlowApi: POST payment create request
    FlowApi->>FlowService: Create payment
    FlowService->>OrderService: Validate and create pending order
    OrderService->>Logistics: Quote shipping and tax configuration
    Logistics-->>OrderService: Delivery amount and tax settings
    OrderService->>Database: Lock products and verify stock
    Database-->>OrderService: Catalog values and current stock
    OrderService->>Database: Save pending sale without decrement
    Database-->>OrderService: Sale code and order token
    alt Flow credentials configured
        FlowService->>Flow: Create HMAC signed payment
        Flow-->>Frontend: Payment URL and token
        Customer->>Flow: Authorize payment
    else Demo mode without Flow credentials
        FlowService-->>Frontend: Return demo payment instructions
        Customer->>Frontend: Confirm demo payment
    end
    Flow->>FlowApi: Confirm callback with payment token
    FlowApi->>FlowService: Verify current payment status
    FlowService->>Flow: Query payment status
    Flow-->>FlowService: Approved payment and commerce order
    FlowService->>OrderService: Confirm approved payment
    OrderService->>Database: Lock order and decrement stock
    Database-->>OrderService: Persist paid sale
    OrderService-->>Frontend: Paid sale code
    Frontend-->>Customer: Show printable receipt
```

## Business Rules & Decision Logic

- **Authentication and authorization:** email is normalized to lowercase; passwords are BCrypt encoded. JWT requests resolve the user from storage, reject disabled accounts and use the current database role. Admin operations require `ADMIN`.
- **Catalog pricing:** the backend recalculates discounts and totals from persisted product values; the frontend total is informational.
- **Stock state:** pending orders do not reduce stock. Confirmation locks the order and products and rejects insufficient stock. Credit-note issue restores the returned quantity.
- **Delivery:** pickup costs zero. Paid shipping requires a configured commune rate and coverage when charging is enabled. Pay-on-receipt requires the global switch and commune coverage, and the store charge is zero.
- **Tax:** global configuration controls whether the tax amount is split out from the displayed final amount; the default rate is 19 percent.
- **Order state:** payment starts as pending, confirmation sets `pagada`, admin cancellation sets `CANCELADA`, and a fully returned order becomes `DEVUELTA_NC`.
- **Returns:** the returned quantity across all notes cannot exceed the purchased quantity for the source order line.
- **Transactions:** order confirmation, return calculations, stock updates and note persistence are transactional. Pessimistic row locks protect order and product stock.
- **External failures:** Flow and Google calls are synchronous; there is no queue, retry policy or circuit breaker. Errors are surfaced to the API caller.
- **Refresh sessions:** `/auth/refresh` currently responds with 501; no refresh-token mechanism exists.
