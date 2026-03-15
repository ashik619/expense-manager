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
| chequeNo | String | Cheque number (nullable) |
| debit | BigDecimal | Debit amount (0 if null) |
| credit | BigDecimal | Credit amount (0 if null) |
| balance | BigDecimal | Running balance |
| importBatchId | String | Identifier for deduplication |
| createdAt | LocalDateTime | Record creation time |

---

## 4. API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | /api/transactions/upload | Upload and parse Excel file |
| GET | /api/transactions/monthly | Get monthly transactions for a specific month (debit/credit) |
| DELETE | /api/transactions | Clear all transactions |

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
