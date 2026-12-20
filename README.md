# Gestion Budgétaire — Personal Budget Manager

A desktop application for managing personal finances: bank accounts, transactions, budgets and financial reports. Built with **Java 17**, **JavaFX 21** and **SQLite**.

The user interface is in French.

![Dashboard](docs/screenshots/dashboard.png)

---

## Screenshots

> Captured from the application with demo data.

| Login | Accounts |
|:---:|:---:|
| ![Login](docs/screenshots/login.png) | ![Accounts](docs/screenshots/accounts.png) |

| Transactions | New transaction |
|:---:|:---:|
| ![Transactions](docs/screenshots/transactions.png) | ![New transaction](docs/screenshots/add-transaction.png) |

| Budgets | User management (admin) |
|:---:|:---:|
| ![Budgets](docs/screenshots/budgets.png) | ![User management](docs/screenshots/users.png) |

| Reports: expenses by category | Reports: monthly trend |
|:---:|:---:|
| ![Reports by category](docs/screenshots/reports-categories.png) | ![Monthly report](docs/screenshots/reports-monthly.png) |

---

## Features

### Users
- Log in, or create an account from the login screen (passwords are stored as SHA-256 hashes).
- Change your password from the dashboard.
- **Administrators** get a user management screen: create users, change a user's role, reset passwords and delete users. The app always keeps at least one administrator.

### Dashboard
- Total balance of active accounts (grouped by currency).
- Income, expenses and net result for the current month.
- Chart of the month's expenses by category.
- Progress of active budgets, with alerts when a budget reaches its threshold or is exceeded.
- The 10 most recent transactions.

### Accounts
- Two account types:
  - **Current account (Compte courant):** authorized overdraft and monthly fees.
  - **Savings account (Compte épargne):** annual interest rate, minimum balance and maximum withdrawals per month.
- Create, edit, deactivate/reactivate and delete accounts.
- Shows the available balance (overdraft included, or minus the minimum balance) and the estimated yearly interest.
- Double-click an account to see its transactions.

### Transactions
- Expenses, income and transfers between your own accounts.
- Account rules are checked before saving: overdraft limit, minimum balance, withdrawal limit, inactive account.
- Transfer fees are recorded as a separate expense so they show up in reports.
- Optional details (merchant, payment method, income source, payer…), tags and notes.
- Live search and filters by account, type, category and date range, with totals for the filtered rows.
- Deleting a transaction corrects the account balance (for a transfer, both sides are removed).
- CSV export (UTF-8, `;`-separated, opens directly in Excel).

### Budgets
- Monthly, quarterly, yearly or custom periods.
- Spending limit = planned income − savings target.
- Track all accounts or only some of them.
- Rules: allow or block overspending, alert threshold (%), grace period (days).
- Spent / remaining amounts and a progress bar for each budget; archive or delete budgets.

### Reports
- Period selector (current month, last 3 or 12 months, current year, all time).
- Income, expenses, net result and savings rate.
- Pie chart and table of expenses by category.
- Monthly income vs. expenses chart.
- CSV export of the report and its transactions.

---

## Requirements

- **JDK 17** or newer
- Maven: not needed, the project includes the Maven Wrapper (`mvnw` / `mvnw.cmd`)

## Getting started

```bash
# Windows
.\mvnw.cmd javafx:run

# Linux / macOS
./mvnw javafx:run
```

On first start, the app creates `gestion.db` in the working directory, along with a default administrator:

| Username | Password   |
|----------|------------|
| `admin`  | `admin123` |

Change this password after your first login.

### Sample data (optional)

`com.example.gestion.TestDataLoader` **deletes the database** and fills it with sample users, accounts and transactions:

| Username | Password      | Role          |
|----------|---------------|---------------|
| admin    | admin123      | Administrator |
| john     | password123   | User          |
| alice    | alicepass     | User          |
| emma     | emma123       | User          |

Run it from your IDE (it is a plain `main` class).

---

## Project structure

```
src/main/java/com/example/gestion/
├── Launcher.java              # JavaFX entry point
├── Database.java              # SQLite connection, schema creation and migrations, date helpers
├── PasswordUtils.java         # Password hashing
├── TestDataLoader.java        # Sample data (resets the database)
├── User/                      # User, UserRole
├── account/                   # Account (sealed), CurrentAccount, SavingsAccount, enums
├── transaction/               # Transaction, statuses, filter/mapper interfaces
├── budgetisation/             # Budget, BudgetRules, BudgetPeriod, Category, ...
├── Analysis/                  # Financial analyzer and CSV exporter
├── exception/                 # Business exceptions (insufficient funds, budget exceeded, ...)
├── service/                   # Database access: UserService, AccountService, TransactionService, BudgetService
└── controllers/               # JavaFX controllers, plus UiUtils (shared UI helpers)

src/main/resources/com/example/gestion/
├── *.fxml                     # One file per screen
└── styles.css                 # Shared stylesheet
```

### Architecture
- **Model:** domain classes hold the business rules, for example `Account.addTransaction` checks the withdrawal rules and `Budget.checkExpense` enforces the budget.
- **Services:** singletons that read and write SQLite with JDBC. A transaction and the balance updates it causes are saved in a single database transaction.
- **Controllers / FXML:** one controller per screen. Windows open as modal dialogs through `UiUtils.openWindow`, and the dashboard refreshes when they close.

### Database
SQLite file `gestion.db` with 4 tables: `users`, `accounts`, `transactions` and `budgets`. Deleting a user removes their accounts, transactions and budgets (cascade). Missing columns are added automatically at startup, so databases created by older versions keep working.

---

## Notes
- Amounts in different currencies are added up without conversion; the reports screen warns when your accounts use several currencies.
- Transfers between accounts with different currencies are not supported.
