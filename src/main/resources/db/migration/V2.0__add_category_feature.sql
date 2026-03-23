-- Add category support to expense app
-- Creates category table, merchant_category junction table, and adds category reference to transaction

-- Create category table
CREATE TABLE category (
    id BIGSERIAL PRIMARY KEY,
    category_name VARCHAR(255) NOT NULL UNIQUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- Create merchant_category junction table
CREATE TABLE merchant_category (
    id BIGSERIAL PRIMARY KEY,
    merchant VARCHAR(255) NOT NULL,
    category_id BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_category FOREIGN KEY (category_id) REFERENCES category(id) ON DELETE CASCADE,
    CONSTRAINT uk_category_merchant UNIQUE (category_id, merchant)
);

-- Add category_id foreign key to transaction table
ALTER TABLE transaction ADD COLUMN category_id BIGINT;
ALTER TABLE transaction ADD CONSTRAINT fk_transaction_category FOREIGN KEY (category_id) REFERENCES category(id) ON DELETE SET NULL;

-- Create index for faster lookups
CREATE INDEX idx_merchant_category_id ON merchant_category(category_id);
CREATE INDEX idx_transaction_category_id ON transaction(category_id);
