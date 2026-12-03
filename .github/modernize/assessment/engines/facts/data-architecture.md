# Data Architecture & Persistence Layer

The backend persists the store catalog, user accounts, orders, shipping configuration, editorial content and operational messages in a relational database. JPA/Hibernate provides the persistence layer, with H2 used by default for local development and tests and MariaDB available for a configured deployment.

## Database Configuration

| Service/Module | DB Type | Profile | Driver | Connection | Migration Tool |
|---|---|---|---|---|---|
| Backend | H2 file database | Default local runtime | H2 runtime driver | Local file under backend data directory | Hibernate schema update |
| Backend tests | H2 in-memory | Test runtime | H2 runtime driver | `jdbc:h2:mem:rjoyas-test` in tests | Hibernate schema update |
| Backend deployment | MariaDB | Environment-configured | MariaDB JDBC runtime driver | `SPRING_DATASOURCE_*` environment values | Hibernate schema update |

There are no Flyway or Liquibase migration scripts. Startup runners seed the catalog, default administrator configuration, logistics rates, About content and initial Blog posts when their respective data is absent.

## Data Ownership per Service

| Service | Tables Owned | ORM Framework | Caching | Notes |
|---|---|---|---|---|
| R Joyas backend | `users`, `products`, `orders`, `order_items`, `credit_notes`, `credit_note_items`, `shipping_config`, `commune_shipping_rates`, `payment_settings`, `contact_messages`, `about_content`, `blog_posts` | Spring Data JPA and Hibernate | None | Single backend owns the complete database |

## Entity Model

The following entities are defined under `src/main/java/cl/rjoyas/entity/`. Order and credit-note line relationships are bidirectional; `PurchaseOrder.addItem` and `CreditNote.addItem` maintain the owning side.

<!-- mermaid-checked: every attribute is `<type> <name> [<key>] ["<description>"]` with at most one of PK/FK/UK, no \n in descriptions, no {} in descriptions, every relationship label is double-quoted -->
```mermaid
erDiagram
    PurchaseOrder ||--o{ OrderLine : "contains"
    Product ||--o{ OrderLine : "appears in"
    PurchaseOrder ||--o{ CreditNote : "may receive"
    CreditNote ||--o{ CreditNoteLine : "contains"
    OrderLine ||--o{ CreditNoteLine : "returned from"
    User {
        long id PK
        string email UK
        string role
        boolean enabled
    }
    Product {
        long id PK
        string sku UK
        string slug UK
        decimal price
        decimal costPrice
        int stock
    }
    PurchaseOrder {
        long id PK
        string saleCode UK
        string buyerEmail
        string status
        decimal totalAmount
    }
    OrderLine {
        long id PK
        long orderId FK
        long productId FK
        int quantity
        decimal subtotal
    }
    CreditNote {
        long id PK
        string code UK
        long orderId FK
        decimal amount
    }
    CreditNoteLine {
        long id PK
        long creditNoteId FK
        long orderItemId FK
        int quantity
    }
    StoreLogisticsConfig {
        long id PK
        boolean shippingEnabled
        boolean vatEnabled
        decimal vatRatePercent
    }
    CommuneShippingRate {
        long id PK
        string region
        string commune
        decimal shippingCost
    }
    PaymentSettings {
        long id PK
        string environment
        string apiKeyEncrypted
        string secretKeyEncrypted
    }
    ContactMessage {
        long id PK
        string email
        string type
        string status
    }
    AboutContent {
        long id PK
        string heroTitle
        string historyTitle
        datetime updatedAt
    }
    BlogPost {
        long id PK
        string slug UK
        string category
        boolean published
    }
```

| Entity | Source | Persistence role |
|---|---|---|
| `User` | `entity/User.java` | Customer/admin identity, role and active state |
| `Product` | `entity/Product.java` | Catalog, pricing, images, stock and material data |
| `PurchaseOrder` | `entity/PurchaseOrder.java` | Buyer and delivery snapshot, amounts and payment state |
| `OrderLine` | `entity/OrderLine.java` | Purchased product snapshot and quantity |
| `CreditNote` | `entity/CreditNote.java` | Return document linked to a sale |
| `CreditNoteLine` | `entity/CreditNoteLine.java` | Returned quantity and refund snapshot |
| `StoreLogisticsConfig` | `entity/StoreLogisticsConfig.java` | Global shipping and tax switches |
| `CommuneShippingRate` | `entity/CommuneShippingRate.java` | Per-region and commune rate and coverage |
| `PaymentSettings` | `entity/PaymentSettings.java` | Flow environment and encrypted credentials |
| `ContactMessage` | `entity/ContactMessage.java` | Customer questions and claims |
| `AboutContent` | `entity/AboutContent.java` | Editable About page fields |
| `BlogPost` | `entity/BlogPost.java` | Blog content and publication state |

## Key Repository Methods

| Service | Repository | Notable Methods | Purpose |
|---|---|---|---|
| Catalog | `ProductRepository` | `findBySlug`, `findBySku`, `findByIdForUpdate` | Resolve public product identifiers and lock inventory rows |
| Authentication | `UserRepository` | `findByEmail` | Resolve login identity and current enabled/role values |
| Orders | `OrderRepository` | `findBySaleCode`, `findByFlowToken`, `findBySaleCodeForUpdate` | Resolve sale or Flow token and lock order state |
| Returns | `CreditNoteLineRepository` | `returnedQuantity(orderLineId)` | Sum prior returns to enforce the remaining quantity |
| Shipping | `CommuneShippingRateRepository` | `findAllByOrderByRegionAscCommuneAsc`, `findByRegionIgnoreCaseAndCommuneIgnoreCase` | List rates and resolve a selected commune |
| CMS | `BlogPostRepository` | `findByPublishedTrueOrderByCreatedAtAsc`, `findAllByOrderByUpdatedAtDesc`, `findBySlug` | Public published feed, admin list and slug lookup |
| About CMS | `AboutContentRepository` | `findFirstByOrderByIdAsc` | Read or update the single About content record |
| Reports and messages | `ContactMessageRepository`, `CreditNoteRepository` | Inherited CRUD operations | Report and administer persisted messages and notes |

## Caching Strategy

No application cache, Redis, cache annotations or second-level Hibernate cache is configured. The frontend persists the shopping cart and access token in browser `localStorage`; that is client state, not a server-side data cache.

## Data Ownership Boundaries

The solution is not a microservice system: one Spring Boot deployment owns the relational tables and calls repositories directly. Flow and Google are external APIs; Cloudinary is an optional remote image store. Order and credit-note data snapshots preserve item names, SKUs and prices independently from later product edits. Orders store buyer and delivery details directly and do not have a user foreign key.

### Data Classification & Sensitivity

| Entity | Sensitive Fields | Classification | Controls in Place |
|---|---|---|---|
| `User` | Name, email, RUT, phone, address | PII | Password is BCrypt-hashed; account role and active state checked on each bearer request. Field-level PII encryption and database encryption-at-rest are not configured by the application. |
| `PurchaseOrder` | Buyer name, email, phone, RUT, address | PII | Administrative access is role-protected; no field-level encryption configured. |
| `ContactMessage` | Name, email, phone and message | PII | Administrative access is role-protected; no field-level encryption configured. |
| `PaymentSettings` | Flow API key and secret | Credentials | Stored values use AES-GCM; encryption key is supplied outside the database. |
| `Product` | No sensitive personal fields | None | Public DTO excludes cost and margin. |

No payment-card numbers are stored by the application; payment entry is handled by Flow.
