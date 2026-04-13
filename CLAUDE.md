# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

The Expense Manager is a full-stack web application designed for personal finance management. Its core functionality includes uploading bank statements (Excel files), parsing transactions, and displaying monthly expense summaries with total debit/credit tracking.

## Architecture

The project follows a layered architecture:

- **Frontend:** Built with React 18 and Vite for a fast development experience. It handles user interface, file uploads, and data visualization.
- **Backend:** Developed using Java Spring Boot 3.x, responsible for business logic, API endpoints, and database interactions.
- **Database:** PostgreSQL, managed via Docker Compose for easy setup and development.
- **File Parsing:** Apache POI is used for reading and parsing Excel files.

## Key Files and Directories

- **`docker-compose.yml`**: Defines the Docker setup for the PostgreSQL database.
- **`pom.xml`**: Maven project configuration, including dependencies for Spring Boot, PostgreSQL, Apache POI, and Lombok.
- **`src/main/java/com/example/expenseapp/`**: Contains the backend Java code.
    - `ExpenseAppApplication.java`: The main Spring Boot application entry point.
    - `controller/TransactionController.java`: Handles incoming API requests for transactions.
    - `model/Transaction.java`: Represents the `Transaction` entity with JPA annotations.
    - `repository/TransactionRepository.java`: Defines data access methods for `Transaction` entities, including custom queries for deduplication and monthly retrieval.
    - `service/TransactionService.java`: Contains the core business logic for file processing, transaction management, and data aggregation.
- **`src/main/resources/application.properties`**: Spring Boot configuration, including database connection details and JPA/Hibernate settings.
-   **`expense-app-frontend/`**: Contains the React frontend application.
    - `src/App.jsx`: The main application component, orchestrating UI elements and API calls.
    - `src/components/UploadZone.jsx`: A reusable component for handling file uploads.
    - `index.css` / `App.css`: Basic styling.
-   **`src/test/java/com/example/expenseapp/service/TransactionServiceTest.java`**: Unit tests for the TransactionService.
-   **`src/test/java/com/example/expenseapp/repository/TransactionRepositoryTest.java`**: Integration tests for the TransactionRepository, using the actual PostgreSQL database via Docker.

## Common Commands

### Backend (Java Spring Boot)

- **Build Project:**
    ```bash
    cd /Users/ashiksunny/Desktop/projects/expense-app/
    mvn clean package
    ```
-   **Run Application:**
    ```bash
    cd /Users/ashiksunny/Desktop/projects/expense-app/
    mvn spring-boot:run
    ```
-   **Run Tests:** (This will run all tests defined in the project)
    ```bash
    cd /Users/ashiksunny/Desktop/projects/expense-app/
    mvn test
    ```
    -   **Code Coverage Goal:** Aim for a minimum of 70% code coverage for backend services using JUnit 5 and Mockito.
-   **Run a Specific Test:** (Requires navigating to the test file and running with a test runner, or using IDE-specific commands. For command line, typically requires `mvn test -Dtest=com.example.expenseapp.YourTestClass#yourTestMethod`)

### Frontend (React + Vite)

-   **Install Dependencies:**
    ```bash
    cd /Users/ashiksunny/Desktop/projects/expense-app/expense-app-frontend/
    npm install
    ```
-   **Run Development Server:**
    ```bash
    cd /Users/ashiksunny/Desktop/projects/expense-app/expense-app-frontend/
    npm run dev
    ```
-   **Build for Production:**
    ```bash
    cd /Users/ashiksunny/Desktop/projects/expense-app/expense-app-frontend/
    npm run build
    ```
-   **Run Tests:** (Vite's React template typically uses Vitest or Jest)
    ```bash
    cd /Users/ashiksunny/Desktop/projects/expense-app/expense-app-frontend/
    npm test
    ```

### Database (PostgreSQL via Docker)

-   **Start Database:**
    ```bash
    cd /Users/ashiksunny/Desktop/projects/expense-app/
    docker compose up -d
    ```
-   **Stop Database:**
    ```bash
    cd /Users/ashiksunny/Desktop/projects/expense-app/
    docker compose down
    ```
-   **Access Database (using psql):**
    ```bash
    docker exec -it expense-app-db psql -U expense_user -d expense_db
    ```

## API Endpoints

-   **`POST /api/transactions/upload`**: Upload and parse an Excel file.
-   **`GET /api/transactions/monthly`**: Get all transactions for a specific month and year (query params: `year`, `month`).
-   **`GET /api/transactions/monthly/summary`**: Get monthly summary (total debit/credit) for a specific month and year (query params: `year`, `month`).
-   **`DELETE /api/transactions`**: Clear all transactions.

## Key Considerations

-   **Deduplication:** Transactions are deduplicated based on "Transaction Date", "Particulars", "Debit", and "Credit" both within an upload batch and against existing database records.
-   **Error Handling:** Basic error handling is implemented for file uploads, API requests, and data parsing.
-   **Currency Formatting:** Amounts are displayed with '₹' and formatted to two decimal places on the frontend. Backend returns `BigDecimal`.
-   **Unit Testing:** Backend services are targeted for unit testing with JUnit 5 and Mockito, aiming for a minimum of 70% code coverage.
-   **Integration Testing:** Repository integration tests run against PostgreSQL (test profile). REST APIs should also have integration tests (prefer `@SpringBootTest` + MockMvc) covering each controller endpoint.
