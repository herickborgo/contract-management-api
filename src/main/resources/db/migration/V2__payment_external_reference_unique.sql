-- External reference, when provided, must be unique for confirmed/reversed payment records to avoid duplicate external registrations.
CREATE UNIQUE INDEX uk_payments_external_reference_not_null ON payments(external_reference) WHERE external_reference IS NOT NULL;
