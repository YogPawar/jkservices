-- ============================================================
-- JKServices
-- V1: Initial database schema
-- Database: MySQL 8.0.16+
-- Engine: InnoDB | Charset: utf8mb4
--
-- Architecture:
-- Organization -> Businesses -> Business-scoped data
-- Global users -> Organization memberships -> Business memberships
--
-- Domains:
-- 1. Farming Services
-- 2. Event Management
-- 3. Shared customer and financial infrastructure
--
-- Financial model:
-- - payments records actual customer receipts.
-- - payment_allocations applies receipts to invoices.
-- - payment_reversals records receipt reversals/compensations.
-- - invoice_adjustments records post-issue discounts, waivers,
--   write-offs and compensations.
-- - Financial transactions are append-only by application policy.
-- - Settlement balances/statuses are derived, not stored here.
-- ============================================================

SET NAMES utf8mb4;

-- ============================================================
-- 1. ORGANIZATIONS
-- ============================================================

CREATE TABLE organizations (
                               id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                               organization_name VARCHAR(150) NOT NULL,
                               invite_code VARCHAR(50) NOT NULL,
                               active BOOLEAN NOT NULL DEFAULT TRUE,
                               created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                               updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                               PRIMARY KEY (id),
                               UNIQUE KEY uk_organizations_invite_code (invite_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- 2. APP USERS
-- ============================================================

CREATE TABLE app_users (
                           id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                           full_name VARCHAR(150) NOT NULL,
                           email VARCHAR(255) NOT NULL,
                           password_hash VARCHAR(255) NOT NULL,
                           active BOOLEAN NOT NULL DEFAULT TRUE,
                           created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                           updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                           PRIMARY KEY (id),
                           UNIQUE KEY uk_app_users_email (email),
                           KEY idx_app_users_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- 3. REFRESH TOKENS
-- ============================================================

CREATE TABLE refresh_tokens (
                                id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                                user_id BIGINT UNSIGNED NOT NULL,
                                token_hash CHAR(64) NOT NULL,
                                token_family_id CHAR(36) NOT NULL,
                                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                expires_at DATETIME(6) NOT NULL,
                                last_used_at DATETIME(6) NULL,
                                revoked_at DATETIME(6) NULL,
                                replaced_by_token_hash CHAR(64) NULL,
                                PRIMARY KEY (id),
                                UNIQUE KEY uk_refresh_tokens_hash (token_hash),
                                KEY idx_refresh_tokens_user (user_id),
                                KEY idx_refresh_tokens_family (token_family_id),
                                KEY idx_refresh_tokens_expiry (expires_at),
                                CONSTRAINT fk_refresh_tokens_user
                                    FOREIGN KEY (user_id) REFERENCES app_users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- 4. ORGANIZATION MEMBERS
-- ============================================================

CREATE TABLE organization_members (
                                      id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                                      organization_id BIGINT UNSIGNED NOT NULL,
                                      user_id BIGINT UNSIGNED NOT NULL,
                                      role VARCHAR(30) NOT NULL,
                                      membership_status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
                                      joined_at TIMESTAMP NULL DEFAULT NULL,
                                      created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                      updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                      PRIMARY KEY (id),
                                      UNIQUE KEY uk_org_member_user (organization_id, user_id),
                                      UNIQUE KEY uk_org_member_id_org (id, organization_id),
                                      KEY idx_org_members_user (user_id),
                                      KEY idx_org_members_status (organization_id, membership_status),
                                      CONSTRAINT fk_org_members_organization
                                          FOREIGN KEY (organization_id) REFERENCES organizations (id),
                                      CONSTRAINT fk_org_members_user
                                          FOREIGN KEY (user_id) REFERENCES app_users (id),
                                      CONSTRAINT chk_org_member_role
                                          CHECK (role IN ('OWNER', 'ADMIN', 'MEMBER')),
                                      CONSTRAINT chk_org_member_status
                                          CHECK (membership_status IN ('ACTIVE', 'INVITED', 'SUSPENDED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- 5. BUSINESSES
-- ============================================================

CREATE TABLE businesses (
                            id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                            organization_id BIGINT UNSIGNED NOT NULL,
                            business_name VARCHAR(150) NOT NULL,
                            business_type VARCHAR(40) NOT NULL,
                            business_code VARCHAR(50) NOT NULL,
                            contact_number VARCHAR(20) NULL,
                            email VARCHAR(255) NULL,
                            address TEXT NULL,
                            currency_code CHAR(3) NOT NULL DEFAULT 'INR',
                            active BOOLEAN NOT NULL DEFAULT TRUE,
                            created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                            PRIMARY KEY (id),
                            UNIQUE KEY uk_business_code (organization_id, business_code),
                            UNIQUE KEY uk_business_id_org (id, organization_id),
                            KEY idx_businesses_organization (organization_id, active),
                            CONSTRAINT fk_businesses_organization
                                FOREIGN KEY (organization_id) REFERENCES organizations (id),
                            CONSTRAINT chk_business_type
                                CHECK (business_type IN ('FARMING_SERVICES', 'EVENT_MANAGEMENT')),
                            CONSTRAINT chk_business_currency
                                CHECK (currency_code REGEXP '^[A-Z]{3}$')
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- 6. BUSINESS MEMBERS
-- ============================================================

CREATE TABLE business_members (
                                  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                                  organization_id BIGINT UNSIGNED NOT NULL,
                                  business_id BIGINT UNSIGNED NOT NULL,
                                  organization_member_id BIGINT UNSIGNED NOT NULL,
                                  role VARCHAR(30) NOT NULL,
                                  membership_status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE',
                                  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                  PRIMARY KEY (id),
                                  UNIQUE KEY uk_business_member (business_id, organization_member_id),
                                  KEY idx_business_members_org (organization_id),
                                  KEY idx_business_members_status (business_id, membership_status),
                                  CONSTRAINT fk_business_members_business
                                      FOREIGN KEY (business_id, organization_id)
                                          REFERENCES businesses (id, organization_id),
                                  CONSTRAINT fk_business_members_org_member
                                      FOREIGN KEY (organization_member_id, organization_id)
                                          REFERENCES organization_members (id, organization_id),
                                  CONSTRAINT chk_business_member_role
                                      CHECK (role IN ('BUSINESS_ADMIN', 'MANAGER', 'OPERATOR', 'VIEWER')),
                                  CONSTRAINT chk_business_member_status
                                      CHECK (membership_status IN ('ACTIVE', 'INVITED', 'SUSPENDED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- 7. CUSTOMERS
-- ============================================================

CREATE TABLE customers (
                           id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                           business_id BIGINT UNSIGNED NOT NULL,
                           customer_code VARCHAR(50) NOT NULL,
                           name VARCHAR(150) NOT NULL,
                           phone VARCHAR(20) NULL,
                           email VARCHAR(255) NULL,
                           address TEXT NULL,
                           active BOOLEAN NOT NULL DEFAULT TRUE,
                           created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                           updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                           PRIMARY KEY (id),
                           UNIQUE KEY uk_customer_code (business_id, customer_code),
                           UNIQUE KEY uk_customer_id_business (id, business_id),
                           KEY idx_customers_business_name (business_id, name),
                           KEY idx_customers_business_phone (business_id, phone),
                           CONSTRAINT fk_customers_business
                               FOREIGN KEY (business_id) REFERENCES businesses (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- 8. FARMERS
-- ============================================================

CREATE TABLE farmers (
                         id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                         business_id BIGINT UNSIGNED NOT NULL,
                         customer_id BIGINT UNSIGNED NOT NULL,
                         farmer_code VARCHAR(50) NOT NULL,
                         village VARCHAR(120) NULL,
                         created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                         updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                         PRIMARY KEY (id),
                         UNIQUE KEY uk_farmer_customer (customer_id),
                         UNIQUE KEY uk_farmer_code (business_id, farmer_code),
                         UNIQUE KEY uk_farmers_id_business (id, business_id),
                         UNIQUE KEY uk_farmer_id_business_customer (id, business_id, customer_id),
                         KEY idx_farmers_customer_business (customer_id, business_id),
                         CONSTRAINT fk_farmers_customer
                             FOREIGN KEY (customer_id, business_id)
                                 REFERENCES customers (id, business_id),
                         CONSTRAINT fk_farmers_business
                             FOREIGN KEY (business_id) REFERENCES businesses (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- 9. WORK ENTRIES
-- customer_id is deliberately carried from farmers to enforce
-- customer consistency for invoiceable work.
-- ============================================================

CREATE TABLE work_entries (
                              id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                              business_id BIGINT UNSIGNED NOT NULL,
                              farmer_id BIGINT UNSIGNED NOT NULL,
                              customer_id BIGINT UNSIGNED NOT NULL,
                              work_date DATE NOT NULL,
                              location VARCHAR(255) NULL,
                              notes TEXT NULL,
                              created_by BIGINT UNSIGNED NOT NULL,
                              created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                              updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                              version BIGINT UNSIGNED NOT NULL DEFAULT 0,
                              PRIMARY KEY (id),
                              UNIQUE KEY uk_work_entry_id_business_customer (id, business_id, customer_id),
                              KEY idx_work_entries_business_date (business_id, work_date),
                              KEY idx_work_entries_farmer_date (farmer_id, work_date),
                              KEY idx_work_entries_farmer_business_date (farmer_id, business_id, work_date),
                              KEY idx_work_entries_creator (created_by),
                              CONSTRAINT fk_work_entries_business
                                  FOREIGN KEY (business_id) REFERENCES businesses (id),
                              CONSTRAINT fk_work_entries_farmer_customer
                                  FOREIGN KEY (farmer_id, business_id, customer_id)
                                      REFERENCES farmers (id, business_id, customer_id),
                              CONSTRAINT fk_work_entries_creator
                                  FOREIGN KEY (created_by) REFERENCES app_users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE work_entry_items (
                                  id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                                  work_entry_id BIGINT UNSIGNED NOT NULL,
                                  business_id BIGINT UNSIGNED NOT NULL,
                                  customer_id BIGINT UNSIGNED NOT NULL,
                                  line_number SMALLINT UNSIGNED NOT NULL,
                                  work_type VARCHAR(100) NOT NULL,
                                  work_subtype VARCHAR(100) NULL,
                                  total_work DECIMAL(14,3) NOT NULL,
                                  amount DECIMAL(14,2) NOT NULL,
                                  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                  updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                  PRIMARY KEY (id),
                                  UNIQUE KEY uk_work_entry_item_line (work_entry_id, line_number),
                                  UNIQUE KEY uk_work_entry_item_id_business_customer (id, business_id, customer_id),
                                  KEY idx_work_entry_items_entry (work_entry_id, business_id, customer_id),
                                  KEY idx_work_entry_items_type (business_id, work_type),
                                  CONSTRAINT fk_work_entry_items_entry
                                      FOREIGN KEY (work_entry_id, business_id, customer_id)
                                          REFERENCES work_entries (id, business_id, customer_id),
                                  CONSTRAINT chk_work_entry_items_quantity CHECK (total_work > 0),
                                  CONSTRAINT chk_work_entry_items_amount CHECK (amount >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- 10. EVENTS
-- ============================================================

CREATE TABLE events (
                        id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                        business_id BIGINT UNSIGNED NOT NULL,
                        event_code VARCHAR(50) NOT NULL,
                        event_name VARCHAR(180) NOT NULL,
                        event_type VARCHAR(100) NULL,
                        event_date DATE NOT NULL,
                        end_date DATE NULL,
                        venue VARCHAR(255) NULL,
                        expected_guests INT UNSIGNED NULL,
                        status VARCHAR(30) NOT NULL DEFAULT 'PLANNED',
                        notes TEXT NULL,
                        created_by BIGINT UNSIGNED NOT NULL,
                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                        updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                        PRIMARY KEY (id),
                        UNIQUE KEY uk_event_code (business_id, event_code),
                        UNIQUE KEY uk_event_id_business (id, business_id),
                        KEY idx_events_business_date (business_id, event_date),
                        KEY idx_events_business_status (business_id, status),
                        KEY idx_events_creator (created_by),
                        CONSTRAINT fk_events_business
                            FOREIGN KEY (business_id) REFERENCES businesses (id),
                        CONSTRAINT fk_events_creator
                            FOREIGN KEY (created_by) REFERENCES app_users (id),
                        CONSTRAINT chk_events_dates CHECK (end_date IS NULL OR end_date >= event_date),
                        CONSTRAINT chk_events_status
                            CHECK (status IN ('PLANNED', 'CONFIRMED', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- 11. EVENT BOOKINGS
-- ============================================================

CREATE TABLE event_bookings (
                                id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                                business_id BIGINT UNSIGNED NOT NULL,
                                customer_id BIGINT UNSIGNED NOT NULL,
                                event_id BIGINT UNSIGNED NULL,
                                booking_number VARCHAR(50) NOT NULL,
                                booking_date DATE NOT NULL,
                                service_description TEXT NOT NULL,
                                agreed_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00,
                                status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
                                notes TEXT NULL,
                                created_by BIGINT UNSIGNED NOT NULL,
                                created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                                PRIMARY KEY (id),
                                UNIQUE KEY uk_booking_number (business_id, booking_number),
                                UNIQUE KEY uk_booking_id_business_customer (id, business_id, customer_id),
                                KEY idx_bookings_business_date (business_id, booking_date),
                                KEY idx_bookings_customer_business_date (customer_id, business_id, booking_date),
                                KEY idx_bookings_event (event_id, business_id),
                                KEY idx_bookings_status (business_id, status),
                                KEY idx_bookings_creator (created_by),
                                CONSTRAINT fk_bookings_business
                                    FOREIGN KEY (business_id) REFERENCES businesses (id),
                                CONSTRAINT fk_bookings_customer
                                    FOREIGN KEY (customer_id, business_id)
                                        REFERENCES customers (id, business_id),
                                CONSTRAINT fk_bookings_event
                                    FOREIGN KEY (event_id, business_id)
                                        REFERENCES events (id, business_id),
                                CONSTRAINT fk_bookings_creator
                                    FOREIGN KEY (created_by) REFERENCES app_users (id),
                                CONSTRAINT chk_bookings_amount CHECK (agreed_amount >= 0),
                                CONSTRAINT chk_bookings_status
                                    CHECK (status IN ('PENDING', 'CONFIRMED', 'COMPLETED', 'CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- 12. INVOICES
-- status is the document lifecycle only. Settlement state and
-- overdue state are derived from invoice/payment/adjustment data.
-- ============================================================

CREATE TABLE invoices (
                          id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                          business_id BIGINT UNSIGNED NOT NULL,
                          customer_id BIGINT UNSIGNED NOT NULL,
                          invoice_number VARCHAR(50) NOT NULL,
                          invoice_date DATE NOT NULL,
                          due_date DATE NULL,
                          billing_period_start DATE NULL,
                          billing_period_end DATE NULL,
                          currency_code CHAR(3) NOT NULL,
                          subtotal_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00,
                          discount_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00,
                          adjustment_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00,
                          tax_label VARCHAR(100) NULL,
                          tax_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00,
                          total_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00,
                          status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
                          notes TEXT NULL,
                          terms TEXT NULL,
                          business_name_snapshot VARCHAR(150) NULL,
                          business_address_snapshot TEXT NULL,
                          business_phone_snapshot VARCHAR(20) NULL,
                          business_email_snapshot VARCHAR(255) NULL,
                          customer_name_snapshot VARCHAR(150) NULL,
                          customer_address_snapshot TEXT NULL,
                          customer_phone_snapshot VARCHAR(20) NULL,
                          issued_at TIMESTAMP NULL,
                          cancelled_at TIMESTAMP NULL,
                          cancelled_by BIGINT UNSIGNED NULL,
                          cancellation_reason VARCHAR(1000) NULL,
                          created_by BIGINT UNSIGNED NOT NULL,
                          created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                          PRIMARY KEY (id),
                          UNIQUE KEY uk_invoice_number (business_id, invoice_number),
                          UNIQUE KEY uk_invoice_id_business_customer (id, business_id, customer_id),
                          KEY idx_invoices_business_date (business_id, invoice_date),
                          KEY idx_invoices_customer_business_date (customer_id, business_id, invoice_date),
                          KEY idx_invoices_business_status (business_id, status),
                          KEY idx_invoices_due_date (business_id, due_date, status),
                          KEY idx_invoices_creator (created_by),
                          KEY idx_invoices_cancelled_by (cancelled_by),
                          CONSTRAINT fk_invoices_business
                              FOREIGN KEY (business_id) REFERENCES businesses (id),
                          CONSTRAINT fk_invoices_customer
                              FOREIGN KEY (customer_id, business_id)
                                  REFERENCES customers (id, business_id),
                          CONSTRAINT fk_invoices_creator
                              FOREIGN KEY (created_by) REFERENCES app_users (id),
                          CONSTRAINT fk_invoices_cancelled_by
                              FOREIGN KEY (cancelled_by) REFERENCES app_users (id),
                          CONSTRAINT chk_invoices_amounts
                              CHECK (
                                  subtotal_amount >= 0 AND discount_amount >= 0
                                      AND adjustment_amount >= 0 AND tax_amount >= 0
                                      AND total_amount >= 0
                                  ),
                          CONSTRAINT chk_invoices_total_calculation
                              CHECK (
                                  total_amount = subtotal_amount - discount_amount
                                      + adjustment_amount + tax_amount
                                  ),
                          CONSTRAINT chk_invoices_currency
                              CHECK (currency_code REGEXP '^[A-Z]{3}$'),
    CONSTRAINT chk_invoices_dates
        CHECK (
            (due_date IS NULL OR due_date >= invoice_date)
            AND (
                billing_period_start IS NULL
                OR billing_period_end IS NULL
                OR billing_period_end >= billing_period_start
            )
        ),
    CONSTRAINT chk_invoices_status
        CHECK (status IN ('DRAFT', 'ISSUED', 'CANCELLED')),
    CONSTRAINT chk_invoice_cancellation_fields
        CHECK (
            (status <> 'CANCELLED')
            OR (cancelled_at IS NOT NULL AND cancelled_by IS NOT NULL
                AND cancellation_reason IS NOT NULL
                AND CHAR_LENGTH(TRIM(cancellation_reason)) > 0)
        )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE invoice_sequences (
                                   business_id BIGINT UNSIGNED NOT NULL,
                                   financial_year VARCHAR(9) NOT NULL,
                                   last_sequence BIGINT UNSIGNED NOT NULL DEFAULT 0,
                                   PRIMARY KEY (business_id, financial_year),
                                   CONSTRAINT fk_invoice_sequences_business
                                       FOREIGN KEY (business_id) REFERENCES businesses (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- 13. INVOICE ITEMS
-- Exactly one source may be selected: work item, event booking,
-- or neither for a manual line. Source snapshots are immutable
-- after invoice issue by application policy.
-- ============================================================

CREATE TABLE invoice_items (
                               id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                               business_id BIGINT UNSIGNED NOT NULL,
                               customer_id BIGINT UNSIGNED NOT NULL,
                               invoice_id BIGINT UNSIGNED NOT NULL,
                               work_entry_item_id BIGINT UNSIGNED NULL,
                               event_booking_id BIGINT UNSIGNED NULL,
                               line_number SMALLINT UNSIGNED NOT NULL,
                               description VARCHAR(500) NOT NULL,
                               work_date DATE NULL,
                               location VARCHAR(255) NULL,
                               quantity DECIMAL(14,3) NOT NULL,
                               amount DECIMAL(14,2) NOT NULL,
                               created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                               PRIMARY KEY (id),
                               UNIQUE KEY uk_invoice_item_line (invoice_id, line_number),
    -- Deliberately unique: one event booking can be invoiced once,
    -- including after cancellation. Remove this if re-invoicing is required.
                               UNIQUE KEY uk_invoice_item_event_booking (event_booking_id),
                               KEY idx_invoice_items_invoice (invoice_id, business_id, customer_id),
                               KEY idx_invoice_items_work_item (work_entry_item_id, business_id, customer_id),
                               KEY idx_invoice_items_booking (event_booking_id, business_id, customer_id),
                               CONSTRAINT fk_invoice_items_invoice
                                   FOREIGN KEY (invoice_id, business_id, customer_id)
                                       REFERENCES invoices (id, business_id, customer_id),
                               CONSTRAINT fk_invoice_items_work_item
                                   FOREIGN KEY (work_entry_item_id, business_id, customer_id)
                                       REFERENCES work_entry_items (id, business_id, customer_id),
                               CONSTRAINT fk_invoice_items_event_booking
                                   FOREIGN KEY (event_booking_id, business_id, customer_id)
                                       REFERENCES event_bookings (id, business_id, customer_id),
                               CONSTRAINT chk_invoice_item_source
                                   CHECK (NOT (work_entry_item_id IS NOT NULL AND event_booking_id IS NOT NULL)),
                               CONSTRAINT chk_invoice_item_quantity CHECK (quantity > 0),
                               CONSTRAINT chk_invoice_item_amount CHECK (amount >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- 14. PAYMENTS
-- Actual money received. Not tied to a specific invoice.
-- A receipt can remain unallocated or be allocated later.
-- ============================================================

CREATE TABLE payments (
                          id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                          business_id BIGINT UNSIGNED NOT NULL,
                          customer_id BIGINT UNSIGNED NOT NULL,
                          payment_date DATE NOT NULL,
                          amount DECIMAL(14,2) NOT NULL,
                          payment_mode VARCHAR(30) NOT NULL,
                          reference_number VARCHAR(100) NULL,
                          idempotency_key VARCHAR(100) NOT NULL,
                          request_hash CHAR(64) NOT NULL,
                          currency_code CHAR(3) NOT NULL,
                          notes TEXT NULL,
                          created_by BIGINT UNSIGNED NOT NULL,
                          created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                          PRIMARY KEY (id),
                          UNIQUE KEY uk_payment_id_business_customer (id, business_id, customer_id),
                          UNIQUE KEY uk_payment_idempotency (business_id, idempotency_key),
                          KEY idx_payments_customer_business_date (customer_id, business_id, payment_date),
                          KEY idx_payments_business_date (business_id, payment_date),
                          KEY idx_payments_reference (business_id, reference_number),
                          KEY idx_payments_creator (created_by),
                          CONSTRAINT fk_payments_business
                              FOREIGN KEY (business_id) REFERENCES businesses (id),
                          CONSTRAINT fk_payments_customer
                              FOREIGN KEY (customer_id, business_id)
                                  REFERENCES customers (id, business_id),
                          CONSTRAINT fk_payments_creator
                              FOREIGN KEY (created_by) REFERENCES app_users (id),
                          CONSTRAINT chk_payments_amount CHECK (amount > 0),
                          CONSTRAINT chk_payments_currency CHECK (currency_code REGEXP '^[A-Z]{3}$'),
    CONSTRAINT chk_payments_mode
        CHECK (payment_mode IN ('CASH', 'UPI', 'BANK_TRANSFER', 'CHEQUE', 'CARD', 'OTHER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- 15. PAYMENT ALLOCATIONS
--
-- ALLOCATION: initial positive application of payment to invoice.
-- COMPENSATION: reverses the effect of the exact referenced row.
--
-- A COMPENSATION may reference an ALLOCATION or another
-- COMPENSATION. The application validates transaction-chain
-- semantics and aggregate limits.
-- ============================================================

CREATE TABLE payment_allocations (
                                     id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                                     business_id BIGINT UNSIGNED NOT NULL,
                                     customer_id BIGINT UNSIGNED NOT NULL,
                                     payment_id BIGINT UNSIGNED NOT NULL,
                                     invoice_id BIGINT UNSIGNED NOT NULL,
                                     transaction_type VARCHAR(20) NOT NULL,
                                     related_transaction_id BIGINT UNSIGNED NULL,
                                     allocated_amount DECIMAL(14,2) NOT NULL,
                                     idempotency_key VARCHAR(100) NOT NULL,
                                     request_hash CHAR(64) NOT NULL,
                                     created_by BIGINT UNSIGNED NOT NULL,
                                     created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                     PRIMARY KEY (id),
                                     UNIQUE KEY uk_payment_allocation_composite
                                         (id, payment_id, invoice_id, business_id, customer_id),
                                     UNIQUE KEY uk_payment_allocation_idempotency (business_id, idempotency_key),
                                     KEY idx_payment_allocations_payment (payment_id, business_id, customer_id),
                                     KEY idx_payment_allocations_invoice (invoice_id, business_id, customer_id),
                                     KEY idx_payment_allocations_related
                                         (related_transaction_id, payment_id, invoice_id, business_id, customer_id),
                                     KEY idx_payment_allocations_creator (created_by),
                                     CONSTRAINT fk_payment_allocations_payment
                                         FOREIGN KEY (payment_id, business_id, customer_id)
                                             REFERENCES payments (id, business_id, customer_id),
                                     CONSTRAINT fk_payment_allocations_invoice
                                         FOREIGN KEY (invoice_id, business_id, customer_id)
                                             REFERENCES invoices (id, business_id, customer_id),
                                     CONSTRAINT fk_payment_allocations_related
                                         FOREIGN KEY (related_transaction_id, payment_id, invoice_id, business_id, customer_id)
                                             REFERENCES payment_allocations (id, payment_id, invoice_id, business_id, customer_id),
                                     CONSTRAINT fk_payment_allocations_creator
                                         FOREIGN KEY (created_by) REFERENCES app_users (id),
                                     CONSTRAINT chk_payment_allocation_amount CHECK (allocated_amount > 0),
                                     CONSTRAINT chk_payment_allocation_type
                                         CHECK (transaction_type IN ('ALLOCATION', 'COMPENSATION')),
                                     CONSTRAINT chk_payment_allocation_related
                                         CHECK (
                                             (transaction_type = 'ALLOCATION' AND related_transaction_id IS NULL)
                                                 OR (transaction_type = 'COMPENSATION' AND related_transaction_id IS NOT NULL)
                                             )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- 16. PAYMENT REVERSAL TRANSACTIONS
--
-- REVERSAL: initial transaction reducing the net received amount.
-- COMPENSATION: reverses the effect of the exact referenced row.
-- COMPENSATION rows can themselves be compensated, allowing an
-- auditable correction chain without editing historical records.
-- ============================================================

CREATE TABLE payment_reversals (
                                   id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                                   business_id BIGINT UNSIGNED NOT NULL,
                                   customer_id BIGINT UNSIGNED NOT NULL,
                                   payment_id BIGINT UNSIGNED NOT NULL,
                                   transaction_type VARCHAR(20) NOT NULL,
                                   related_transaction_id BIGINT UNSIGNED NULL,
                                   transaction_date DATE NOT NULL,
                                   amount DECIMAL(14,2) NOT NULL,
                                   transaction_mode VARCHAR(30) NULL,
                                   reference_number VARCHAR(100) NULL,
                                   reason VARCHAR(1000) NOT NULL,
                                   idempotency_key VARCHAR(100) NOT NULL,
                                   request_hash CHAR(64) NOT NULL,
                                   created_by BIGINT UNSIGNED NOT NULL,
                                   created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                   PRIMARY KEY (id),
                                   UNIQUE KEY uk_payment_reversal_composite
                                       (id, payment_id, business_id, customer_id),
                                   UNIQUE KEY uk_payment_reversal_idempotency (business_id, idempotency_key),
                                   KEY idx_payment_reversals_payment (payment_id, business_id, customer_id),
                                   KEY idx_payment_reversals_date (business_id, transaction_date),
                                   KEY idx_payment_reversals_related
                                       (related_transaction_id, payment_id, business_id, customer_id),
                                   KEY idx_payment_reversals_creator (created_by),
                                   CONSTRAINT fk_payment_reversals_payment
                                       FOREIGN KEY (payment_id, business_id, customer_id)
                                           REFERENCES payments (id, business_id, customer_id),
                                   CONSTRAINT fk_payment_reversals_related
                                       FOREIGN KEY (related_transaction_id, payment_id, business_id, customer_id)
                                           REFERENCES payment_reversals (id, payment_id, business_id, customer_id),
                                   CONSTRAINT fk_payment_reversals_creator
                                       FOREIGN KEY (created_by) REFERENCES app_users (id),
                                   CONSTRAINT chk_payment_reversal_amount CHECK (amount > 0),
                                   CONSTRAINT chk_payment_reversal_type
                                       CHECK (transaction_type IN ('REVERSAL', 'COMPENSATION')),
                                   CONSTRAINT chk_payment_reversal_related
                                       CHECK (
                                           (transaction_type = 'REVERSAL' AND related_transaction_id IS NULL)
                                               OR (transaction_type = 'COMPENSATION' AND related_transaction_id IS NOT NULL)
                                           ),
                                   CONSTRAINT chk_payment_reversal_mode
                                       CHECK (
                                           transaction_mode IS NULL
                                               OR transaction_mode IN ('CASH', 'UPI', 'BANK_TRANSFER', 'CHEQUE', 'CARD', 'OTHER')
                                           ),
                                   CONSTRAINT chk_payment_reversal_reason
                                       CHECK (CHAR_LENGTH(TRIM(reason)) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- 17. INVOICE ADJUSTMENTS
--
-- ADJUSTMENT: initial reduction of invoice receivable (DISCOUNT,
--             WAIVER, BAD_DEBT_WRITE_OFF).
-- COMPENSATION: reverses the effect of the exact referenced row.
-- Compensation chains allow a mistaken compensation to be corrected.
-- The application validates type compatibility and aggregate limits.
-- ============================================================

CREATE TABLE invoice_adjustments (
                                     id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                                     business_id BIGINT UNSIGNED NOT NULL,
                                     customer_id BIGINT UNSIGNED NOT NULL,
                                     invoice_id BIGINT UNSIGNED NOT NULL,
                                     transaction_type VARCHAR(20) NOT NULL,
                                     adjustment_type VARCHAR(30) NOT NULL,
                                     related_transaction_id BIGINT UNSIGNED NULL,
                                     adjustment_date DATE NOT NULL,
                                     amount DECIMAL(14,2) NOT NULL,
                                     reason VARCHAR(1000) NOT NULL,
                                     idempotency_key VARCHAR(100) NOT NULL,
                                     request_hash CHAR(64) NOT NULL,
                                     created_by BIGINT UNSIGNED NOT NULL,
                                     created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                     PRIMARY KEY (id),
                                     UNIQUE KEY uk_invoice_adjustment_composite
                                         (id, invoice_id, business_id, customer_id, adjustment_type),
                                     UNIQUE KEY uk_invoice_adjustment_idempotency (business_id, idempotency_key),
                                     KEY idx_invoice_adjustments_invoice
                                         (invoice_id, business_id, customer_id, adjustment_date),
                                     KEY idx_invoice_adjustments_type (business_id, adjustment_type, adjustment_date),
                                     KEY idx_invoice_adjustments_related
                                         (related_transaction_id, invoice_id, business_id, customer_id, adjustment_type),
                                     KEY idx_invoice_adjustments_creator (created_by),
                                     CONSTRAINT fk_invoice_adjustments_invoice
                                         FOREIGN KEY (invoice_id, business_id, customer_id)
                                             REFERENCES invoices (id, business_id, customer_id),
                                     CONSTRAINT fk_invoice_adjustments_related
                                         FOREIGN KEY (
                                                      related_transaction_id, invoice_id, business_id, customer_id, adjustment_type
                                             )
                                             REFERENCES invoice_adjustments (
                                                                             id, invoice_id, business_id, customer_id, adjustment_type
                                                 ),
                                     CONSTRAINT fk_invoice_adjustments_creator
                                         FOREIGN KEY (created_by) REFERENCES app_users (id),
                                     CONSTRAINT chk_invoice_adjustment_amount CHECK (amount > 0),
                                     CONSTRAINT chk_invoice_adjustment_transaction_type
                                         CHECK (transaction_type IN ('ADJUSTMENT', 'COMPENSATION')),
                                     CONSTRAINT chk_invoice_adjustment_type
                                         CHECK (adjustment_type IN ('DISCOUNT', 'WAIVER', 'BAD_DEBT_WRITE_OFF')),
                                     CONSTRAINT chk_invoice_adjustment_related
                                         CHECK (
                                             (transaction_type = 'ADJUSTMENT' AND related_transaction_id IS NULL)
                                                 OR (transaction_type = 'COMPENSATION' AND related_transaction_id IS NOT NULL)
                                             ),
                                     CONSTRAINT chk_invoice_adjustment_reason
                                         CHECK (CHAR_LENGTH(TRIM(reason)) > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- 18. AUDIT LOGS
-- ============================================================

CREATE TABLE audit_logs (
                            id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
                            organization_id BIGINT UNSIGNED NOT NULL,
                            business_id BIGINT UNSIGNED NULL,
                            actor_user_id BIGINT UNSIGNED NULL,
                            action VARCHAR(100) NOT NULL,
                            entity_type VARCHAR(100) NOT NULL,
                            entity_id VARCHAR(100) NULL,
                            details JSON NULL,
                            created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                            PRIMARY KEY (id),
                            KEY idx_audit_org_time (organization_id, created_at),
                            KEY idx_audit_business_time (business_id, created_at),
                            KEY idx_audit_business_org (business_id, organization_id),
                            KEY idx_audit_entity (entity_type, entity_id),
                            KEY idx_audit_actor (actor_user_id, created_at),
                            CONSTRAINT fk_audit_organization
                                FOREIGN KEY (organization_id) REFERENCES organizations (id),
                            CONSTRAINT fk_audit_business
                                FOREIGN KEY (business_id, organization_id)
                                    REFERENCES businesses (id, organization_id),
                            CONSTRAINT fk_audit_actor
                                FOREIGN KEY (actor_user_id) REFERENCES app_users (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- ============================================================
-- END OF JKServices V1 INITIAL SCHEMA
-- ============================================================

-- IMPORTANT APPLICATION-LEVEL INVARIANTS (not expressible as
-- ordinary MySQL CHECK constraints across multiple rows):
--
-- 1. All invoice/payment currencies must equal business currency.
-- 2. Only ISSUED invoices can receive allocations/adjustments.
-- 3. A payment's net allocations must not exceed its net receipt.
-- 4. A payment's net receipt reversal must not exceed its amount.
-- 5. Allocation/adjustment compensations cannot exceed the
--    remaining uncompensated amount of the referenced transaction.
-- 6. All transaction chains must be type-compatible and scoped
--    to the same payment/invoice/business/customer.
-- 7. Lock payment and invoice rows (PESSIMISTIC_WRITE) and perform
--    aggregate validation + insert in one database transaction.
-- 8. Reused idempotency key with a different request_hash is a conflict.
-- 9. Financial tables are append-only through application permissions
--    and service policy; never UPDATE/DELETE posted financial rows.
-- 10. On invoice cancellation, define a policy for existing allocations
--     and adjustments. Do not silently discard or cascade-delete them.
