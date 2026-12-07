# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [0.16.0]

### Added

- **Product details**: add dedicated product pages with size and quantity selection, related products, and a size-aware cart and checkout (SF-160).
- **Size-aware inventory**: track product sizes through stock adjustments, receiving, orders, delivery, and returns while retaining support for unsized products and historical orders (SF-160).
- **Catalog**: add product categories and descriptions, including clearly labeled demo products (SF-160).

### Changed

- **Product advisory**: use 9Router for chat responses while retaining Gemini embeddings for catalog search (SF-160).

## [0.15.0]

### Changed

- **Authentication**: persist HTTP sessions in PostgreSQL across backend restarts (SF-104).
- **Backend architecture QA**: document the completed architecture acceptance and verification evidence (SF-139).

## [0.14.5]

### Changed

- **Delivery and returns**: batch child reads to avoid per-order queries while preserving response ordering (SF-136).

## [0.14.4]

### Changed

- **Backend build**: remove unused Lombok/MapStruct dependencies and annotation processors while retaining Spring Boot configuration metadata processing (SF-132).

## [0.14.3]

### Changed

- **Authentication QA**: reconcile customer authentication and account self-service acceptance with the released behavior, owner-confirmed Google/OTP flows, and dated automated/live evidence; preserve historical rollout records and remaining verification limits (SF-149, SF-156).

## [0.14.2]

### Changed

- **Storefront**: remove the introduction banner and benefit tiles so customers reach the product list directly (SF-158).
- **Customer copy**: simplify bilingual storefront, checkout, account and authentication messages; replace customer-facing payment debug controls with one payment action (SF-158).

### Fixed

- **Payment status**: update the checkout summary from the confirmed result for the current order, translate order states and keep unresolved payments pending instead of displaying raw status codes (SF-159).

## [0.14.1]

### Fixed

- **Checkout layout**: constrain long product names and delivery fields to their grid columns, keep the order action reachable on mobile, and separate the dialog close button from the header total (SF-157).

## [0.14.0]

### Added

- **Account settings**: keyboard-accessible account menu, sign-out, and server-derived capabilities; retain shared demo credentials and staff workspace access (SF-150, SF-151).
- **Private delivery details**: save, edit or remove one default address per verified-email account; prefill checkout while keeping per-order edits and historical shipping snapshots separate (SF-152, SF-153).
- **Password management**: change a local password with current-password proof, or set a first password for an authenticated Google-only account using a separate, session-bound email OTP purpose (SF-154, SF-155).
- **Rollout evidence**: security, OTP concurrency, browser and PostgreSQL17 V7/V9 backup/restore checks; no production deployment included (SF-156).

### Changed

- **Credential changes**: atomically increment the account credential version, consume/invalidate credential challenges and require all existing sessions to sign in again; preserve cart product IDs and quantities while clearing private client state (SF-154, SF-155).

### Fixed

- **Authentication guidance**: replace technical password-size wording with clear bilingual guidance and a specific message for passwords that are too long (SF-156).
- **Verification emails**: emphasize a large centered code, simplify instructions and prefer Be Vietnam Pro with email-safe font fallbacks while preserving the white ShopFlow banner (SF-156).
- **Deployment validation**: bundle SQL and Java migrations in the preflight image so applied V8 remains resolvable on subsequent deploys; retain missing-migration and checksum validation (SF-156).

## [0.13.0]

### Added

- **Authentication rollout evidence**: rehearse V6/V7 pg_dump/restore with preserved legacy/demo data, record provider/env readiness and keep live Google/Inbox and production approval gates explicit (SF-149).

- **Persistent guest carts**: retain product IDs and quantities across login and OAuth navigation, reload current catalog data, handle unavailable storage/items and clear private checkout state on account changes (SF-147).

- **Google sign-in**: add validated OIDC login and explicit password-confirmed linking for email collisions, with fixed callbacks on both storefront domains and bilingual UI (SF-146).

- **Password recovery**: add session-bound email OTP reset with atomic password/version updates, invalidation of old sessions and a bilingual recovery screen; requesting a code leaves current sessions active (SF-145).
- **Customer registration**: add email/password signup with session-bound verification codes, persistent OTP quotas, Resend delivery state and bilingual registration screens; create CUSTOMER accounts only after proof (SF-144).
- **Transactional email foundation**: add a bounded Resend client, website-selected English/Vietnamese verification/recovery messages and password-change notices; wire sender/key into the production backend without requiring them for catalog or demo login (SF-143).
- **Customer identity foundation**: add verified email/Google identity constraints, OTP challenge and quota tables, and nullable order account ownership while preserving legacy data and demo accounts (SF-142).

### Changed
- **Authenticated checkout**: require login to place orders, bind ownership from the server session and restrict simulated payments to that account; preserve legacy owner-null orders without releasing their stock (SF-148).
- **Session cookies**: use SameSite=Lax for the Google GET callback while retaining Secure in production, HttpOnly and CSRF protection for writes (SF-146).
- **Login**: accept verified customer email alongside legacy demo usernames, preserve session rotation, normalize attempt limits and validate internal return paths (SF-144).
- **Session validation**: recheck account activity and credential version on authenticated requests so a later password reset can invalidate existing sessions (SF-142).

### Fixed

- **Login interface**: display the official Google icon, show bounded account names instead of Workspace and keep narrow headers readable without distorting the ShopFlow logo (SF-146).

## [0.12.1] - 2026-10-19

### Changed
- **Backend architecture**: separate Spring MVC controllers, business services, JPA/JDBC repositories, models, DTOs, security, exception handlers and external integrations; preserve API contracts and transactional workflows (SF-130).

## [0.12.0] - 2026-10-18

### Added
- **Product advisory chat**:
  - Add guest-accessible catalog-grounded chat with Gemma 4 31B / 26B fallback, Minimal thinking, bounded AI-attempt quota and current catalog product cards (SF-76, SF-97–SF-100).
  - Add Vietnamese/English desktop/mobile chat, recoverable errors and product-detail navigation while preserving storefront checkout.
  - Validate active candidate IDs, refresh product card facts from the database, enforce CSRF and bound conversation history and external calls.
- **Catalog vector index**:
  - Add owner-only Gemini Embedding 2 indexing and semantic retrieval with a persistent, private Qdrant service; keep storefront search unchanged (SF-75, SF-93–SF-96).
  - Add authenticated manual indexing and semantic-search APIs with 768-dimensional vectors; preserve the index across container recreation.
- **Owner dashboard**:
  - Add owner-only sales and inventory aggregates, Vietnamese calendar filters, shadcn-vue/Unovis charts and top-selling products with exact VND values (SF-129).
  - Show paid order value by first successful payment, creation-date order counts, current processing/low-stock snapshots and an accessible data table.

### Changed
- **Product advisory chat**:
  - Rename the launcher to "Tư vấn sản phẩm" / "Product advice" for a clearer storefront label (SF-76).
  - Remove redundant panel copy, compact the header and widen the desktop panel by 25% while preserving full-width mobile layout and accessible dialog naming (SF-76).

### Fixed
- **Storefront startup**: serve Be Vietnam Pro locally so a stalled Google Fonts stylesheet cannot block application startup; preserve existing font weights and Vietnamese glyphs (SF-76, SF-100).

## [0.11.0] - 2026-10-17

### Added
- **Catalog**:
  - Load products in batches of 20 as customers scroll, with a manual load-more control, loading/error states and retry support (SF-127).
  - Search active products across the full catalog on the server while preserving cart selections when the search changes (SF-127).

### Changed
- **Catalog API**:
  - **Breaking:** `GET /products` now returns `{items, nextCursor}` instead of an array and accepts `limit` (1–100, default 20), `after` and `q` parameters. API consumers must read products from `items` and follow `nextCursor` for subsequent pages (SF-127).
- **Product image management**:
  - Load owner product lists incrementally while retaining image upload and replacement behavior (SF-127).

### Fixed
- **Production deployment**:
  - Isolate stdin for Flyway validation and internal health probes so Docker Compose cannot consume the remaining SSH deployment script and report success without completing rollout or verification (SF-128).

## [0.10.1] - 2026-10-17

### Fixed
- **Catalog**:
  - Keep product detail dialogs within the viewport with desktop/mobile margins, scrollable long descriptions and an accessible close control and price/cart footer (SF-126).

## [0.10.0] - 2026-10-16

### Added
- **Product images**:
  - Allow shop owners to upload or replace one JPEG/PNG image per active product using Cloudflare R2, with backend format, size and pixel-limit validation (SF-74, SF-89, SF-90).
  - Add an owner image-management screen and display product images in catalog cards, product details and cart rows, preserving the existing placeholder when an image is missing or fails to load (SF-91).

### Changed
- **Catalog API and schema**:
  - Add nullable `imageUrl` to catalog responses and Flyway migration V6 for nullable `products.image_key`; retain existing product prices and stock behavior (SF-90).
- **Documentation and verification**:
  - Maintain catalog/order API contracts entirely in the repository, removing their dependency on Confluence (SF-125).
  - Add repeatable TLS rejection checks, image upload/rollback and browser coverage, and recorded real R2 smoke evidence (SF-119, SF-120, SF-92).

### Fixed
- **Production routing**:
  - Preserve the existing WNC reverse-proxy routes in the tracked Caddyfile so deploying ShopFlow does not remove the two neighbouring sites (SF-74).

## [0.9.4] - 2026-08-04

### Fixed
- **Catalog**:
  - Normalized legacy production prices to the VND whole-amount format, consistent with new data (SF-122).

## [0.9.3] - 2026-08-02

### Added
- **Access**:
  - Rate-limit repeated failed sign-ins for the same username and return `429` with `Retry-After`.

### Fixed
- **Production deployment**:
  - Validate existing Flyway migration history with the application credentials before rebuilding the stack, and fail deployment on credential or migration drift (SF-121).
  - Separate the local Caddy health probe from the public HTTPS check and reap healthcheck child processes so repeated probes do not exhaust the frontend container (SF-121).

## [0.9.2] - 2026-07-27

### Fixed
- **Access**:
  - The browser can complete state-changing requests again. Since 0.9.0 the CSRF configuration named the token store but not the token reader, so Spring Security's default handler demanded a masked header while the cookie carried the raw token. Guest checkout answered 401 and every staff write answered 403, with the whole test suite green throughout (SF-101).
  - A read request now issues the CSRF cookie, so a visitor's first write no longer has to fail once to obtain a token (SF-101).
- **Warehouse screens**:
  - Realigned the stock table headings with their data and stopped the card clipping its third action, which was unreachable in Vietnamese (SF-88).
  - The delivery stepper no longer draws its connecting line across the neighbouring circle and through its tick (SF-88).

### Changed
- **Testing**:
  - Added a regression test that completes the CSRF cookie-to-header round trip the way a browser does. The existing authorization tests use a helper that bypasses the configured token handler, so they pass against a configuration that rejects every real request (SF-101).

## [0.9.1] - 2026-07-26

### Fixed
- **Storefront**:
  - Added a way into the workspace from the storefront header. The sign-in control only rendered on routes that require a session, so a visitor landing on the storefront had no link to the login page at all (SF-87).

## [0.9.0] - 2026-07-26

### Added
- **Access**:
  - Added user accounts with BCrypt-hashed passwords, three seeded demo accounts, and login, logout and current-session endpoints backed by an HttpOnly session cookie (SF-72).
  - Added the login screen, session restore on start-up, and a sign-out control that clears cached data (SF-72).
  - Added role-based authorization across every endpoint, with catalog, order creation and guest payment left open, and route guards that send anonymous visitors to sign in and bounce wrong-role visitors to their own workspace (SF-73).
  - Added a content-dependent check so warehouse staff can restock a return but cannot approve or reject one (SF-73).

### Changed
- **Security**:
  - Unknown, wrong-password and deactivated accounts now fail identically in status, message and response time (SF-72).
  - CSRF protection is enabled for state-changing requests, and the API documentation endpoints are switched off in the staging profile (SF-73).

### Fixed
- **Payment**:
  - Orders are now addressed by an unguessable reference when paying. The sequential order id in the payment path let anyone mark a stranger's order paid, or fail it and release the stock it was holding (SF-85).

### Breaking
- Warehouse and shop owner areas now require signing in. Demo credentials are listed in the README.
- `POST /orders/{orderId}/payments` is replaced by `POST /orders/{orderRef}/payments`; the reference comes from the order creation response.

## [0.8.0] - 2026-07-26

### Added
- **Localization**:
  - Added English and Vietnamese message catalogs covering the storefront, checkout, inventory, delivery, return and shell screens, with a compact language selector in both the storefront and operations headers (SF-69).
  - Added locale resolution that follows a stored manual choice, then the browser language, falling back to English, and keeps the document language attribute in sync (SF-69).

### Changed
- **Frontend**:
  - Client-side validation messages and date formatting now follow the active locale; prices stay in VND and backend error messages are shown as returned (SF-69).

## [0.7.0] - 2026-07-26

### Added
- **Customer Returns**:
  - Added the customer return API contract covering the `REQUESTED` → `APPROVED`/`REJECTED` → `RESTOCKED` lifecycle (SF-18).
  - Added return creation for delivered orders with partial quantities, a purchased-quantity cap across non-rejected returns, and transactional restock that raises on-hand stock and writes a `RETURN_RESTOCK` movement per item (SF-17).
  - Added the shared Warehouse and Shop Owner return management UI with review, restock decision and restock confirmation (SF-63).
  - Added controller, PostgreSQL concurrency and browser scenario coverage with QA evidence (SF-19).
- **Low Stock Alerts**:
  - Added the low stock alert contract deriving `lowStock` from the per-product threshold at read time (SF-64).
  - Added `lowStockThreshold` and `lowStock` to the inventory read model, a threshold update endpoint, and the alert banner, badge and threshold dialog in the Inventory UI (SF-65).
  - Added controller and browser scenario coverage with QA evidence (SF-66).

### Fixed
- **Customer Returns**:
  - Lock the product row before restocking so the lazy inventory insert is serialised and the lock order matches every other stock path, removing a PostgreSQL deadlock against the threshold endpoint (SF-67).
  - Scope the returnable-items aggregate by order so return lookups stop summing every non-rejected return item row per delivered order (SF-67).
- **Inventory**:
  - Always report a low stock threshold failure, including network errors that carry no error body (SF-67).

## [0.6.1] - 2026-07-22

### Added
- **Catalog**:
  - Added 36 active, in-stock demo products with Vietnamese descriptions and whole-VND prices to populate the production storefront and Warehouse workflows (SF-61).

## [0.6.0] - 2026-07-22

### Added
- **Supplier Receiving**:
  - Added the receiving API contract, transactional `POST /receivings` backend, inventory update, and `STOCK_RECEIVED` audit movement (SF-7).
  - Added the Warehouse receiving workflow with validation, retryable errors, and refreshed inventory.
  - Added controller, PostgreSQL concurrency and rollback, and browser scenario coverage with QA evidence.

### Changed
- **Frontend**:
  - Use Be Vietnam Pro as the default UI typeface for Vietnamese text while preserving system-font fallbacks (SF-59).

## [0.5.0] - 2026-07-22

### Added
- **Customer Orders**:
  - Added the customer order API contract, order data model, stock validation and reservation, order creation, checkout UI, and end-to-end scenario coverage (SF-3).
- **Payments**:
  - Added simulated payment states, result handling, API contract, and scenario coverage (SF-4).
- **Inventory**:
  - Added stock list and adjustment APIs, owner and warehouse management UI, API contract, and scenario coverage (SF-6).
- **Delivery**:
  - Added delivery status transitions, completion handling, shared management UI, API contract, and scenario coverage (SF-5).
- **CI/CD & DevOps**:
  - Added production Docker images and a Docker Compose stack for the frontend, backend, and PostgreSQL.
  - Added Caddy HTTPS and API routing for both ShopFlow domains.
  - Added automatic VPS deployment after CI passes on `main` (SF-53).

### Changed
- Updated ShopFlow requirements, catalog prices, and currency formatting to use VND (SF-1, SF-45).
- Improved the responsive customer storefront and simplified its messaging (SF-47, SF-48).

### Fixed
- Hardened order validation and payment handoff behavior (SF-46).
- Preserved the VPS environment during deployment bootstrap and routed API requests before the SPA fallback (SF-53).

## [0.4.0] - 2026-07-12

### Added
- **Product Catalog**:
  - Added backend endpoints for listing active products and viewing product details with inventory-based stock status (SF-37).
  - Added development sample data for testing the catalog locally (SF-37).
  - Added a branded customer catalog with product list, stock indicators, detail view, and responsive states (SF-38).
  - Added integration coverage and QA evidence for Product Catalog API and UI scenarios (SF-39).

## [0.3.0] - 2026-07-05

### Added
- **Documentation**:
  - Added the ShopFlow MVP Software Requirements Specification with scope, business rules, lifecycles, acceptance criteria, and Jira traceability.
  - Added the Product Catalog API specification for backend, frontend, and verification work (SF-36).
  - Traced the core domain model requirement to the SRS glossary, lifecycle, and data model sections (SF-10).

### Changed
- **Documentation & Process**:
  - Aligned the README sprint plan with the Jira board.
  - Required agents to derive commit and PR conventions from recent repository history.
  - Required Jira keys in squash merge commit bodies.

## [0.2.0] - 2026-06-10

### Added
- **Frontend**:
  - Set up Tailwind CSS and shadcn-vue component library (SF-27).
  - Added role-based layout, routing, and Pinia state skeleton (SF-28).
  - Added a temporary frontend API client (SF-21).

### Changed
- **Documentation & Process**:
  - Enforced squash merge strategy, release tagging, and added `docs/*` and `chore/*` branch types (SF-31).
  - Added agent coding workflow and PR history review rules (SF-32).
  - Clarified `develop` to `main` release merge strategy uses a merge commit (SF-33).
  - Required PR number suffix in squash merge subject (SF-34).
- **Chore**:
  - Ignore `.omo` directory.

## [0.1.0] - 2026-06-05

### Added
- **Backend**:
  - Initialized Spring Boot backend application (SF-20).
  - Configured PostgreSQL datasource and automated schema migration via Flyway (SF-23).
  - Integrated OpenAPI using Springdoc-OpenAPI/Swagger UI available at `/swagger-ui.html` (SF-24).
  - Configured Spring Boot Actuator health and info endpoints.
- **Frontend**:
  - Initialized Vue 3 frontend project with TypeScript, Vite, Vue Router, and Pinia (SF-26).
- **CI/CD & DevOps**:
  - Set up GitHub Actions CI pipeline running Maven verification for backend and npm lint/build for frontend (SF-25).
  - Configured Spotless code formatting plugin for backend codebase.
  - Implemented pre-commit hooks for automatically applying code style checking.
- **Documentation**:
  - Added git branching strategy, commit convention (Conventional Commits), and PR guidelines in `CONTRIBUTING.md`.
  - Added project README.md and database schema description in `docs/database-schema.md`.

### Changed
- Aligned Spring Boot main class bootstrap setup as `dev.hoangtuan.shopflow.ShopflowApplication` (SF-20).
