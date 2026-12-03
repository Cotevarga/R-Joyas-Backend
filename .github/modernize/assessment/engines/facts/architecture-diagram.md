# Architecture Diagram

R Joyas de Plata is a browser-based storefront backed by a single Spring Boot API. The frontend and backend are independently deployable and communicate through versioned REST endpoints and static image URLs.

## Application Architecture

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart TD
    subgraph ClientLayer["Client Layer"]
        Browser["Web Browser"]
        React["React and Vite"]
        Cart["Browser localStorage"]
    end
    subgraph AppLayer["Application Layer - Spring Boot"]
        Api["REST API version 1"]
        Security["JWT and role security"]
        Domain["Store and administration services"]
        Media["Image storage service"]
    end
    subgraph DataLayer["Data Layer"]
        Jpa["Spring Data JPA"]
        Database[("H2 or MariaDB")]
        Photos["Fotos directory"]
    end
    subgraph ExternalLayer["External Services"]
        Flow["Flow payment platform"]
        Google["Google token verification"]
        Cloudinary["Optional Cloudinary"]
    end

    Browser -->|"Render pages"| React
    React -->|"Persist cart and access token"| Cart
    React -->|"REST and image requests"| Api
    Api -->|"Authenticate requests"| Security
    Security -->|"Authorized calls"| Domain
    Domain -->|"Repository operations"| Jpa
    Jpa -->|"SQL transactions"| Database
    Domain -->|"Payment create and status"| Flow
    Domain -->|"Verify identity token"| Google
    Domain -->|"Upload image"| Media
    Media -->|"Store locally"| Photos
    Media -->|"Store remotely when configured"| Cloudinary
```

### Technology Stack Summary

| Layer | Technology | Version | Purpose |
|---|---|---|---|
| Browser | React | `^19.3.1` | Storefront, cart, checkout and admin UI |
| Frontend tooling | Vite | `^8.4.0` | Development proxy and production assets |
| API | Spring Boot | `3.5.0` | REST services and application configuration |
| Runtime | Java | `21` | Backend runtime |
| Persistence | Spring Data JPA and Hibernate | Hibernate `6.6.15.Final` in test run | Relational persistence and transactions |
| Development database | H2 | `2.3.232` in test run | Local and automated test database |
| Production database option | MariaDB JDBC driver | Managed dependency | Configurable external relational database |
| Payments | Flow REST API | External service | Signed payment creation and status verification |
| Identity | Google token info endpoint | External service | Server-side ID-token verification |
| Media | Local filesystem or Cloudinary | Optional | Product and editorial image storage |

### Data Storage & External Services

The backend uses JPA with H2 in its default local configuration and tests; MariaDB is available through the runtime driver and datasource environment variables. Product photos are served from the backend `Fotos` directory, while image uploads can use the local store or Cloudinary. Flow handles payment sessions and payment-status queries, and Google verifies external identity tokens. No cache or message broker is configured.

### Key Architectural Decisions

- The backend is a single deployable service with controller, service, repository and entity layers.
- The backend recomputes order totals and uses transactional row locks for stock changes.
- The frontend stores the cart locally; the backend remains authoritative for inventory, shipping and final totals.

## Component Relationships

<!-- mermaid-checked: no \n, no em-dash/en-dash, no {} in labels, subgraphs are id["label"], arrows are -->|"label"|, all subgraphs closed by end, ids unique -->
```mermaid
flowchart LR
    subgraph PresentationLayer["Presentation"]
        cReact["React pages and components"]
        cAdmin["Admin panel pages"]
        cApiControllers["Spring REST controllers"]
    end
    subgraph BusinessLayer["Business Logic"]
        cAuth["Authentication services"]
        cProducts["Product service"]
        cOrders["Order and payment services"]
        cContent["Editorial content services"]
        cLogistics["Logistics and reporting services"]
    end
    subgraph DataAccessLayer["Data Access"]
        cRepositories["Spring Data repositories"]
        cEntities["JPA entities"]
        cDatabase[("Relational database")]
    end
    subgraph InfrastructureLayer["Infrastructure"]
        cJwt["JWT filter and role rules"]
        cMedia["Image storage"]
        cFlow["Flow API"]
        cGoogle["Google token verification"]
    end

    cReact -->|"Public and customer requests"| cApiControllers
    cAdmin -->|"Authenticated admin requests"| cApiControllers
    cJwt -.->|"Protects admin operations"| cApiControllers
    cApiControllers -->|"Delegates requests"| cAuth
    cApiControllers -->|"Delegates catalog operations"| cProducts
    cApiControllers -->|"Delegates order operations"| cOrders
    cApiControllers -->|"Delegates content operations"| cContent
    cApiControllers -->|"Delegates settings and reports"| cLogistics
    cAuth -->|"Read and save accounts"| cRepositories
    cProducts -->|"Read and update catalog"| cRepositories
    cOrders -->|"Read and update orders and stock"| cRepositories
    cContent -->|"Read and save editorial content"| cRepositories
    cLogistics -->|"Read and save rates and reports"| cRepositories
    cRepositories -->|"Maps entities"| cEntities
    cEntities -->|"Persist data"| cDatabase
    cOrders -->|"Signed payment calls"| cFlow
    cAuth -->|"Verify Google identity"| cGoogle
    cApiControllers -->|"Upload media"| cMedia
```

### Component Inventory

| Component | Layer | Type | Responsibility |
|---|---|---|---|
| React pages and components | Presentation | SPA | Public storefront, search, cart and checkout |
| Admin panel pages | Presentation | SPA | Product, user, order, logistics, reports and CMS workflows |
| Spring REST controllers | Presentation | REST API | Translate HTTP requests to service calls |
| Authentication services | Business Logic | Service | Registration, login, OAuth identity and JWT issuance |
| Product service | Business Logic | Service | Public product DTOs and administrator catalog changes |
| Order and payment services | Business Logic | Services | Order totals, stock locking, Flow requests and confirmation |
| Editorial content services | Business Logic | Services | About page and Blog post persistence and publication |
| Logistics and reporting services | Business Logic | Services | Commune rates, tax configuration and XLSX reports |
| Spring Data repositories | Data Access | Repository | CRUD and custom relational queries |
| JPA entities | Data Access | Persistence model | Relational records and order relationships |
| JWT filter and role rules | Infrastructure | Security | Validate bearer tokens and enforce current role and account status |
| Image storage | Infrastructure | Service | Local image writes or Cloudinary upload |
