# RetailFlow Backend (Spring Boot + MySQL)

Backend API for the supplied RetailFlow React frontend. Uses Java 17+, Spring Boot 3.4.5, Spring Data JPA, MySQL, BCrypt password hashing and JWT bearer authentication.

## Run locally

1. Install JDK 17 or later, Maven 3.9+, and MySQL 8+.
2. Create a MySQL user/database or allow the configured MySQL user to create `retailflow`.
3. Copy `.env.example` values into your IDE Run Configuration environment variables (or set them in your shell). Set `DB_PASSWORD` and replace `JWT_SECRET` with a strong random secret.
4. From this folder run `mvn clean spring-boot:run`.
5. Start the Vite frontend on `http://localhost:5173`; its `/api` proxy targets `http://localhost:8080`.

Hibernate `ddl-auto=update` creates/updates tables for local development. For production, use Flyway/Liquibase migrations and set schema management to `validate`.

## Registration and login

`POST /api/auth/register` accepts `companyName`, `tenantSlug`, `ownerName`, `email`, `phone`, `password` (frontend may also send `confirmPassword`). It creates a tenant and OWNER user and returns `{ accessToken, user, tenant }`.

`POST /api/auth/login` accepts `{ tenantSlug, email, password }` and returns the same shape. Authenticated requests must include `Authorization: Bearer <accessToken>`.

## Frontend API routes

- Auth: `/api/auth/register`, `/login`, `/me`, `/logout`, `/forgot-password`, `/reset-password`
- Products: `/api/products`, `/products/search`, `/products/categories`, `/products/barcode`, `/products/{id}`
- POS/Sales: `/api/sales`, `/sales/{id}`, `/sales/{id}/verify`, `/sales/{id}/cancel`, `/sales/{id}/invoice`, `/sales/invoice/{invoiceNumber}`, `/sales/summary`, `/sales/{id}/refunds`
- Customers: `/api/customers`, `/customers/search`, `/customers/{id}`, `/customers/{id}/purchases`, `/customers/{id}/summary`
- Employees: `/api/employees`, `/employees/{id}`, `/employees/{id}/role`, `/employees/{id}/stores`
- Suppliers/Purchases: `/api/suppliers`, `/suppliers/search`, `/suppliers/{id}`, `/suppliers/{id}/purchases`, `/api/purchases`, `/purchases/{id}`, `/purchases/{id}/receive`, `/purchases/{id}/cancel`, `/purchases/supplier/{supplierId}`
- Inventory: `/api/inventory`, `/inventory/products/{id}`, `/inventory/low-stock`, `/inventory/out-of-stock`, `/inventory/adjustments`, `/inventory/products/{id}/movements`
- Dashboard: `/api/dashboard/overview`, `/sales-chart`, `/recent-sales`, `/low-stock`, `/top-products`, `/payment-summary`
- Reports: `/api/reports/sales`, `/profit-loss`, `/inventory`, `/top-products`, `/payments`, `/tax`, `/{type}/export`
- Stores: `/api/stores`, `/stores/{id}`, `/stores/{id}/select`
- Settings: `/api/settings/business`, `/invoice`, `/tax`, `/notifications`
- Subscriptions: `/api/subscriptions/plans`, `/current`, `/subscribe`, `/cancel`, `/invoices`, `/usage`

## Core business behavior

- Every business record is tenant-scoped using the tenant ID in the signed JWT; clients cannot choose another tenant ID.
- Product SKU is unique per tenant. Product creation uses `openingStock` to initialize stock.
- Cash sales are marked PAID and decrement stock in a database transaction. UPI/Card sales create Razorpay orders and remain PENDING; the frontend verifies the payment signature at `/sales/{id}/verify`. Configure Razorpay test keys before testing online payment.
- Cancelling a pending POS payment restores reserved stock. Refund endpoint currently marks a paid sale REFUNDED and restores quantities; integrate a real payment-provider refund before using it for live money movement.
- Receiving a draft purchase increases stock and updates product purchase cost. Partial receipts are not supported yet.
- Employee creation returns a generated temporary password once; store it securely and ask the employee to change it after sign-in.

## Explicit limitations

- Password reset email delivery and reset-token workflow are not implemented. Forgot-password returns a generic response only; reset-password returns HTTP 501.
- Subscription payment order/verification is not implemented; only local plan metadata and usage endpoints are available. Do not accept subscription payments through this build.
- Multi-store stock transfer endpoint is not implemented; store directory and store selection endpoints are present, but stock is currently tenant-wide rather than per-store.
- Settings are persisted as tenant JSON documents. Account password change is not implemented.
- Reports are basic summaries; date filters, tax/accounting reconciliation, export variants, and detailed audit trails need production hardening.
- No production-grade rate limiting, refresh-token rotation, email verification, audit log, or database migration scripts are included.

## Security note

This is a development integration baseline, not a production-certified POS/payment system. Use test Razorpay keys and a non-production database until you complete integration tests, security review, migrations, backup/restore tests, and payment/refund reconciliation.
