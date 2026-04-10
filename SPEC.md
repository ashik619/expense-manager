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
| category | Category (FK) | Reference to Category (nullable) - for transaction classification |
| chequeNo | String | Cheque number (nullable) |
| debit | BigDecimal | Debit amount (0 if null) |
| credit | BigDecimal | Credit amount (0 if null) |
| balance | BigDecimal | Running balance |
| importBatchId | String | Identifier for deduplication |
| createdAt | LocalDateTime | Record creation time |

### Category Entity
| Field | Type | Description |
|-------|------|-------------|
| id | Long (PK) | Auto-generated ID |
| categoryName | String | Unique category name (e.g., "Groceries", "Utilities") |
| merchants | MerchantCategory[] | One-to-many relationship to MerchantCategory |
| createdAt | LocalDateTime | Record creation time |

### MerchantCategory Entity (Junction Table)
| Field | Type | Description |
|-------|------|-------------|
| id | Long (PK) | Auto-generated ID |
| merchant | String | Merchant keyword/name for category matching |
| category | Category (FK) | Reference to parent Category |
| createdAt | LocalDateTime | Record creation time |
| Constraint | Composite Unique | (category_id, merchant) - prevents duplicate merchants per category |

---

## 4. API Endpoints

### Transaction Endpoints
| Method | Endpoint                     | Description                                                  |
|--------|------------------------------|--------------------------------------------------------------|
| POST   | /api/transactions/upload     | Upload and parse Excel file, auto-categorize transactions   |
| GET    | /api/transactions/monthly    | Get monthly transactions for a specific month (debit/credit) |
| POST   | /api/transactions/{id}/category | Assign category to a transaction, add merchant to category |
| DELETE | /api/transactions            | Clear all transactions                                       |
| DELETE | /api/transactions/month      | Clear all transactions in specific month                     |

### Category Endpoints
| Method | Endpoint           | Description                                          |
|--------|-------------------|------------------------------------------------------|
| POST   | /api/categories    | Create new category with merchants, auto-categorize transactions |
| GET    | /api/categories    | Retrieve all categories with their merchant lists   |
| PUT    | /api/categories/{id} | Update category name and merchants, rescan transactions |
| DELETE | /api/categories/{id} | Delete category, set transactions to NULL            |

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

## 🧩 Feature: Transaction Category

### Description
Ability to categorize the transactions.

---

### Requirements
- Add transactions to a category based on Merchant name.
- Ability to creat a new category and update and existing category.
- A category should have capability to add multiple Merchant names in it.
- During a category creation/updation all transaction should be scanned and updated if it has a matching Merchant name.
- when new transactions are added, check which category it belongs and set the category accordingly or default to NULL.
- User should have the ability to manually set a category to a transaction from the transactions table in the UI. 
- When the user manually set a category to a transaction, the category should be updated with that transaction's 'Merchant name'

---

### Data Model Update

#### Category Entity (New)
- id (Long PK) - Auto-generated ID
- categoryName (String) - Unique category name
- merchants (OneToMany) - Relationship to MerchantCategory table
- createdAt (LocalDateTime) - Record creation time

#### MerchantCategory Entity (New Junction Table)
- id (Long PK) - Auto-generated ID
- merchant (String) - Merchant name
- category (ManyToOne) - Reference to Category
- createdAt (LocalDateTime) - Record creation time
- Constraint: Composite unique constraint on (category_id, merchant) to prevent duplicate merchants per category

#### Transaction Entity (Updated)
- Add new field:
    - category (ManyToOne Reference to Category table) - Nullable, default NULL

---

### Processing Logic

#### Category Creation
- Create a new Category with categoryName and list of merchants
- Automatically scan all uncategorized transactions to find matches
- Transaction matching uses **partial/contains logic**: transaction merchant must contain (case-sensitive) any merchant keyword in the category
  - Example: Category "Groceries" with merchant "AMAZON" matches a transaction with merchant "AMAZON PAY STORE"
- Update matching transactions' category field to the newly created category

#### Category Update
- Update existing category name and merchants list
- Remove all previous merchants from the category
- Add new merchants to the category
- Reset category to NULL for all previously categorized transactions from this category
- Rescan all uncategorized transactions for matches with the updated merchant list

#### Category Deletion
- Delete the category
- Set category field to NULL for all transactions that were assigned to this category

#### Uploading New Transactions
- When new transactions are uploaded, extract merchant name from particulars field
- For each transaction, check all categories to find a matching category using partial merchant matching
- If a match is found, assign the transaction to that category
- If no match is found, leave category as NULL

#### Manually Assigning Category to Transaction
- User can assign a category to a transaction via UI action button
- In backend, set the category on the transaction
- Check if the transaction's merchant already exists in the category's merchant list
- If merchant does not already exist, add it to the category (prevent duplicates)
  - This allows users to expand a category's merchant rules through manual assignment

### API Endpoints

- **POST /api/categories** - Create new category with merchants, auto-categorizes matching transactions
- **GET /api/categories** - Retrieve all categories with their merchant lists
- **PUT /api/categories/{id}** - Update category name and merchants, rescans and re-categorizes transactions
- **DELETE /api/categories/{id}** - Delete category, sets transactions to NULL
- **POST /api/transactions/{id}/category** - Manually assign category to a transaction

### Matching Strategy

- **Merchant Matching**: Partial/contains match (case-sensitive)
  - "AMAZON" matches "AMAZON PAY", "AMAZON FRESH", "AMAZON PAY STORE"
  - "UBER" matches "UBER", "UBER EATS"
  - Not case-insensitive to avoid false positives
- **Auto-categorization Priority**: First matching category wins (assigned only to one category)
- **No Default Category**: Unmatched transactions remain with NULL category

### Impact Analysis

- Existing transaction data will have NULL category
- Database migration (V2.0) creates category and merchant_category tables with proper constraints
- Add category column in UI transaction table to display the assigned category
- Frontend supports category assignment via dialog selector component
- Backward compatible: existing API endpoints and transaction functionality unchanged

## 🧩 Feature: Transaction Analytics

### Description
Build view showing analysis of Transactions. 

---

### Requirements
- Barchart and pie chart of transactions based on categories
- Create the charts in the 'monthly summary' section in frontend.
- Optimize the existing getMonthlySummary service function to do summary calculation like total debit and total credit as a DB query.
- Increase the height of the transactions table view in frontend app.
- Add sorting feature in transactions table view on debit and credit column.

---

## 🧩 Feature: Manually Assigning Category to Transaction side effect

### Description
When a transaction is assigned with category manually, update other transactions with matching category.

---

### Requirements
- When a transaction is assigned with category manually, In current state we update that category to include the merchant of that transaction.
- We need to check if there are any other transaction that matches this category, if yes update those transactions with this category.

## 🧩 Feature: Edit Category(NEW)

### Description
Edit an exiting category

---

### Requirements
- Edit category name
- Add new merchant.
- Delete an existing merchant
