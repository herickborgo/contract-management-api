CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE customers (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name VARCHAR(150) NOT NULL,
    document VARCHAR(11) NOT NULL,
    email VARCHAR(150) NOT NULL,
    phone VARCHAR(20),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_customers_document UNIQUE (document),
    CONSTRAINT chk_customers_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT chk_customers_document_digits CHECK (document ~ '^[0-9]{11}$')
);

CREATE TABLE contracts (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id UUID NOT NULL REFERENCES customers(id),
    parent_contract_id UUID REFERENCES contracts(id),
    contract_number VARCHAR(30) NOT NULL,
    principal_amount NUMERIC(19,2) NOT NULL,
    interest_rate NUMERIC(9,6) NOT NULL DEFAULT 0,
    installment_count INTEGER NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_contracts_number UNIQUE (contract_number),
    CONSTRAINT chk_contracts_status CHECK (status IN ('ACTIVE', 'OVERDUE', 'PAID', 'RENEGOTIATED', 'CANCELLED')),
    CONSTRAINT chk_contracts_principal_positive CHECK (principal_amount > 0),
    CONSTRAINT chk_contracts_installment_count_positive CHECK (installment_count > 0)
);

CREATE INDEX idx_contracts_customer_id ON contracts(customer_id);
CREATE INDEX idx_contracts_status ON contracts(status);
CREATE INDEX idx_contracts_parent_contract_id ON contracts(parent_contract_id);

CREATE TABLE installments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    contract_id UUID NOT NULL REFERENCES contracts(id),
    installment_number INTEGER NOT NULL,
    amount NUMERIC(19,2) NOT NULL,
    due_date DATE NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_installments_contract_number UNIQUE (contract_id, installment_number),
    CONSTRAINT chk_installments_status CHECK (status IN ('PENDING', 'PARTIALLY_PAID', 'PAID', 'OVERDUE', 'RENEGOTIATED', 'CANCELLED')),
    CONSTRAINT chk_installments_amount_positive CHECK (amount > 0),
    CONSTRAINT chk_installments_number_positive CHECK (installment_number > 0)
);

CREATE INDEX idx_installments_due_date_status ON installments(due_date, status);
CREATE INDEX idx_installments_contract_id ON installments(contract_id);

CREATE TABLE payments (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    installment_id UUID NOT NULL REFERENCES installments(id),
    amount NUMERIC(19,2) NOT NULL,
    payment_date TIMESTAMPTZ NOT NULL,
    external_reference VARCHAR(100),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT chk_payments_status CHECK (status IN ('CONFIRMED', 'REVERSED')),
    CONSTRAINT chk_payments_amount_positive CHECK (amount > 0)
);

CREATE INDEX idx_payments_installment_status ON payments(installment_id, status);
CREATE INDEX idx_payments_external_reference ON payments(external_reference);

CREATE TABLE renegotiations (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    original_contract_id UUID NOT NULL REFERENCES contracts(id),
    new_contract_id UUID NOT NULL REFERENCES contracts(id),
    original_balance NUMERIC(19,2) NOT NULL,
    new_contract_amount NUMERIC(19,2) NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT uk_renegotiations_original UNIQUE (original_contract_id),
    CONSTRAINT uk_renegotiations_new UNIQUE (new_contract_id),
    CONSTRAINT chk_renegotiations_status CHECK (status IN ('CREATED', 'CANCELLED'))
);

CREATE TABLE audit_logs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    entity_type VARCHAR(50) NOT NULL,
    entity_id UUID NOT NULL,
    action VARCHAR(50) NOT NULL,
    performed_by UUID,
    details JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_logs_entity ON audit_logs(entity_type, entity_id);
CREATE INDEX idx_audit_logs_created_at ON audit_logs(created_at);

CREATE TABLE idempotency_keys (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    idempotency_key VARCHAR(100) NOT NULL,
    operation VARCHAR(50) NOT NULL,
    request_hash VARCHAR(64) NOT NULL,
    status VARCHAR(20) NOT NULL,
    response_status INTEGER,
    response_body JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    completed_at TIMESTAMPTZ,
    CONSTRAINT uk_idempotency_key_operation UNIQUE (idempotency_key, operation),
    CONSTRAINT chk_idempotency_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED'))
);

CREATE INDEX idx_idempotency_created_at ON idempotency_keys(created_at);
