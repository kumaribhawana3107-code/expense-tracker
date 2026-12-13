# Student Expense Tracker

A lightweight, full-stack **Student Expense Tracker** built with **core Java 17 (OOP)** on the backend and **HTML, CSS, and vanilla JavaScript** on the frontend — with zero external Java libraries, no Maven, and no frameworks.

## Features

- **Java OOP Backend (`com.sun.net.httpserver.HttpServer`)** running on port `8080`
- **CSV Persistence**: Automatically saves expenses to `expenses.csv` and loads them on startup
- **REST API** (hand-written JSON):
  - `GET /api/expenses` — List all expenses
  - `POST /api/expenses` — Add an expense (`application/x-www-form-urlencoded`: `title`, `amount`, `date`, `category`)
  - `DELETE /api/expenses/{index}` — Delete an expense by index
  - `GET /api/summary` — Get total spending and category-wise totals
- **Dark-Themed Dashboard**:
  - 3 summary cards: **Total Spent**, **Budget Left**, **Top Category**
  - Monthly budget saved in `localStorage` with a red warning banner when exceeded
  - Add-expense form with validation and inline error messages
  - Expenses table with one-click **Delete** per row
  - **Chart.js** doughnut chart for category breakdown

## Project Structure

```text
student-expense-tracker/
├── src/
│   ├── Category.java
│   ├── Expense.java
│   ├── ExpenseManager.java
│   ├── FileStorage.java
│   ├── InvalidAmountException.java
│   ├── Storage.java
│   ├── Transaction.java
│   └── WebServer.java
├── web/
│   ├── index.html
│   ├── style.css
│   └── script.js
├── expenses.csv        (created automatically when you add/delete expenses)
├── README.md
└── VIVA_NOTES.md
```

## How to Compile & Run

1. Open a terminal in the project root folder (`student-expense-tracker`).
2. **Compile** all Java files:
   ```bash
   javac src/*.java
   ```
3. **Run** the web server:
   ```bash
   java -cp src WebServer
   ```
4. Open your browser and visit:
   ```text
   http://localhost:8080
   ```

Press `Ctrl + C` in the terminal to stop the server.
