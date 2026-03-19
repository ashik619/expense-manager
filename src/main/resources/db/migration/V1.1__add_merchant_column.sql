-- Add merchant column to transaction table
-- This migration adds support for extracting and storing merchant information
-- extracted from the particulars field during Excel file parsing

ALTER TABLE transaction ADD COLUMN merchant VARCHAR(255) DEFAULT 'UNKNOWN';

-- Update existing transactions to have merchant = 'UNKNOWN' for consistency
UPDATE transaction SET merchant = 'UNKNOWN' WHERE merchant IS NULL;
