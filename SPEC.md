# Expense Management App Specification

## 1. Project Overview

**Project Name:** Expense Manager
**Type:** Full-stack Web Application
**Core Functionality:** Upload bank account statements (Excel files), parse transactions, and view monthly expense summaries with total debit/credit tracking.
**Target Users:** Single user personal finance management

---

## 2. Technology Stack

| Layer | Technology |
|-------|------------|
| Frontend | React 18 + Vite |
| Backend | Java Spring Boot 3.x |
| Database | PostgreSQL (via Docker) |
| File Parsing | Apache POI (Excel) |

---

## 3. Data Model

### Transaction Entity
| Field | Type | Description |
|-------|------|-------------|
| id | Long (PK) | Auto-generated ID |
| transactionDate | LocalDate | Date of transaction |
| valueDate | LocalDate | Value date |
| particulars | String | Transaction description |
| merchant | String | Extracted merchant name from particulars (4th segment split by '/') |
| chequeNo | String | Cheque number (nullable) |
| debit | BigDecimal | Debit amount (0 if null) |
| credit | BigDecimal | Credit amount (0 if null) |
| balance | BigDecimal | Running balance |
| importBatchId | String | Identifier for deduplication |
| createdAt | LocalDateTime | Record creation time |

---

## 4. API Endpoints

| Method | Endpoint                  | Description                                                  |
|--------|---------------------------|--------------------------------------------------------------|
| POST | /api/transactions/upload  | Upload and parse Excel file                                  |
| GET | /api/transactions/monthly | Get monthly transactions for a specific month (debit/credit) |
| DELETE | /api/transactions         | Clear all transactions                                       |
| DELETE | /api/transactions/month   | Clear all transactions in specific month                     |

---

## 5. Excel File Format

- **Sample File Location:** Root directory
- **Sample File Name:** `IDFCFIRSTBankstatement_10033483462.xlsx`
- **Sheet Name:** `Account Statement`
- **Data Starts:** Row 22
- **Column Headers:**
  1. Transaction Date (format: DD-MMM-YYYY, e.g., 14-Mar-2026)
  2. Value Date
  3. Particulars
  4. Cheque No.
  5. Debit
  6. Credit
  7. Balance

---

## 6. UI/UX Specification

### Pages

#### 1. Dashboard (Home)
- Header with app title
- Upload card with drag-drop zone
- Monthly summary cards (last 6 months)
- Recent transactions table (last 10)

#### 2. Transactions Page
- Filter bar (month selector, search)
- Data table with all transactions
- Pagination

### Components

1. **UploadZone**
   - Dashed border, teal accent on hover
   - Drag-drop support
   - File type validation (.xlsx)
   - Progress indicator
   - Success/error feedback

2. **SummaryCard**
   - Month label
   - Total Debit (red)
   - Total Credit (green)
   - Net (difference)

3. **TransactionTable**
   - Sortable columns
   - Date, Particulars, Debit, Credit, Balance
   - Alternating row colors

4. **MonthSelector**
   - Dropdown with year-month options
   - Default to current month

---

## 7. Acceptance Criteria

1. ✅ Can upload an Excel file via drag-drop or file picker
2. ✅ Transactions are parsed correctly starting from row 22
3. ✅ Dates parsed as DD-MMM-YYYY format
4. ✅ Duplicate transactions are skipped on re-upload by uniqueness of "Transaction Date", "Particulars", "Debit" and "Credit" column values
5. ✅ Dashboard shows monthly summary with total debit/credit
6. ✅ Transaction list is viewable with pagination
7. ✅ All amounts display with proper currency formatting (₹)
8. ✅ Responsive design works on mobile
9. ✅ Error handling for invalid files
11. ✅ Unit tests are implemented for backend services, aiming for a minimum of 70% code coverage.

## 🧩 Feature: Merchant Extraction

### Description
Extract merchant name from the `particulars` field during Excel parsing and store it separately.

---

### Requirements
- Extract merchant name from `particulars`
- Format: split string by '/'
- Merchant name = 4th segment (index 3)
- Store extracted value in new field `merchant`

---

### Data Model Update

#### Transaction Entity
- Add new field:
    - merchant (String)

- Remove existing field:
    - particulars (String)

---

### Processing Logic

- During Excel parsing:
    1. Read `particulars`
    2. Split using '/'
    3. Extract 4th element
    4. Trim and store in `merchant`
    5. If extraction fails → set `merchant = "UNKNOWN"`

---

### Edge Cases
- Less than 4 segments → merchant = "UNKNOWN"
- Null or empty `particulars`
- Unexpected format changes

---

### Impact Analysis

- Affects: File parsing logic (Apache POI processing)
- No changes to existing APIs
- Backward compatible
- Existing data will have null merchant unless backfilled

---

## 🧩 Feature: Transaction Category (NEW)

### Description
Ability to categorize the transactions.

---

### Requirements
- Add transactions to a category based on Merchant name.
- Ability to creat a new category and update and existing category.
- A category should have capability to add multiple Merchant names in it.
- During a category creation/updation all transaction should be scanned and updated if it has a matching Merchant name.
- when new transactions are added, check which category it belongs and set the category accordingly or default to NULL.
- User should have the ability to manually set a category to a transaction from the the transactions table in the UI. 
- When the user manually set a category to a transaction, the category should be updated with that transaction's 'Merchant name'

---

### Data Model Update

#### Category Entity(New)
- CategoryName(String)
- MerchantList(Text Array)

#### Transaction Entity
- Add new field:
    - Category (ManyToOne Reference to Category table)(Nullable)

---

### Processing Logic

#### Category Creation
- New Category creation with Category name and Multiple Merchant names
- When a new category is created or updated scan all transaction to see if it has a matching Merchant name. 
- update the matching transaction's category as the created/updated category. 

#### Uploading transactions
- When new transactions are uploaded check each transaction to see if there is a matching category and set the category otherwise set as NULL.

#### Manually setting category to transactions
- add an action in each transaction which can update the transactions category by opening a dialog with category selector.
- In the backend service layer, set the category to the transaction and update the category by adding the transaction's merchant name into the category's MerchantList field

### API Endpoints

- POST /api/categories
- GET /api/categories
- PUT /api/categories/{id}


### Impact Analysis

- Existing transaction data will have null category.
- Add a new field in UI to show the transaction category.