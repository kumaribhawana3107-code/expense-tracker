# Viva Preparation Notes — Student Expense Tracker

This guide summarizes every Java class, every OOP concept demonstrated in the project, and how the browser frontend communicates with the Java backend.

---

## 1. Class-by-Class Explanation

| File / Type | Role in Project |
| :--- | :--- |
| `Transaction.java` (`abstract class`) | Base blueprint for any financial entry. Stores `title`, `amount`, and `date` privately, validates them in the constructor, exposes getters, and declares `abstract String getType()`. |
| `Expense.java` (`class`) | Concrete subclass of `Transaction` that adds a `Category` field and implements `getType()` returning `"EXPENSE"`. |
| `Category.java` (`enum`) | Fixed set of valid student expense categories: `FOOD`, `TRAVEL`, `BOOKS`, `ENTERTAINMENT`, `OTHER`. |
| `InvalidAmountException.java` (`class`) | Custom unchecked exception (`extends RuntimeException`) thrown when `amount <= 0` or not a valid number. |
| `Storage.java` (`interface`) | Defines the persistence contract: `save(List<Expense>)` and `load()`. |
| `FileStorage.java` (`class`) | Implements `Storage` to read and write expenses in `expenses.csv` using Java NIO (`BufferedReader` / `BufferedWriter`) with CSV escaping. |
| `ExpenseManager.java` (`class`) | Holds the in-memory `List<Expense>`, loads initial data on startup, updates `Storage` on changes, and calculates `getTotal()` and `totalByCategory()`. |
| `WebServer.java` (`class`) | Entry point (`main()`). Starts Java's built-in `HttpServer` on port `8080`, handles `/api/*` endpoints, builds hand-written JSON, and safely serves static files from `web/`. |

---

## 2. Where Each OOP Concept Is Used

1. **Abstraction**
   - `abstract class Transaction` defines what every transaction has (`title`, `amount`, `date`, `getType()`) without knowing how specific subclasses behave.
   - `interface Storage` hides *how* data is saved (CSV file today, could be a database tomorrow) behind `save()` and `load()`.
2. **Encapsulation**
   - `Transaction` keeps `title`, `amount`, and `date` `private` and only allows read access via `getTitle()`, `getAmount()`, and `getDate()`, validating inputs in the constructor.
   - `ExpenseManager` keeps the `expenses` list `private` so external code can only modify it through `add()` and `remove()` (which also keep `expenses.csv` in sync).
3. **Inheritance**
   - `Expense extends Transaction` inherits `title`, `amount`, `date`, and their getter methods using `super(title, amount, date)`, adding `category`.
   - `InvalidAmountException extends RuntimeException` inherits standard Java exception behavior.
4. **Polymorphism**
   - **Runtime / Interface Polymorphism:** In `WebServer.java`, `Storage storage = new FileStorage("expenses.csv");` stores a `FileStorage` object in a `Storage` reference, and `ExpenseManager` works with `Storage` without knowing the concrete class.
   - **Method Overriding:** `Expense` overrides `@Override public String getType()` from `Transaction`, and `FileStorage` overrides `save()` and `load()` from `Storage`.
5. **Custom Exception**
   - `InvalidAmountException` is thrown when someone submits `0`, a negative number, or non-numeric text as an amount. `WebServer` catches it and responds with HTTP `400 Bad Request` and `{"error": "..."}`.
6. **File Handling**
   - `FileStorage` uses `Files.newBufferedWriter` and `Files.newBufferedReader` with UTF-8 encoding to persist records to `expenses.csv`.

---

## 3. How the Frontend Talks to the Backend

Both the frontend and backend run on the **same origin** (`http://localhost:8080`), so no CORS setup is needed.

1. **Initial Page Load:**
   - Browser requests `GET /` -> `WebServer.handleStaticFiles()` reads `web/index.html` (and then `style.css`, `script.js`), blocking any `..` path traversal outside `web/`.
   - `script.js` loads the saved monthly budget from `localStorage` (`studentMonthlyBudget`) and calls `fetch("/api/expenses")` and `fetch("/api/summary")`.
2. **Adding an Expense:**
   - User submits the form -> `script.js` validates inputs, builds `URLSearchParams`, and sends `POST /api/expenses` with `Content-Type: application/x-www-form-urlencoded`.
   - `WebServer` parses the form fields, creates an `Expense` object, calls `manager.add(expense)` (which writes `expenses.csv`), and returns HTTP `201` with JSON (or `400` `{"error": "..."}` if invalid).
   - `script.js` refreshes the summary cards, Doughnut chart, and table.
3. **Deleting an Expense:**
   - Clicking **Delete** sends `DELETE /api/expenses/{index}`.
   - `WebServer` calls `manager.remove(index)` (which updates `expenses.csv`) and returns `200`, then the frontend re-fetches `/api/expenses` and `/api/summary`.

---

## 4. Common Viva Questions & Short Answers

- **Q: Why did you make `Transaction` abstract instead of a normal class?**
  - *A:* A generic "transaction" shouldn't be instantiated directly — only specific types like `Expense` (or future `Income`) make sense, and making `getType()` abstract forces every subclass to identify itself.
- **Q: Why use the `Storage` interface instead of calling `FileStorage` directly in `ExpenseManager`?**
  - *A:* Loose coupling and polymorphism. If we later switch from `expenses.csv` to SQLite (`DatabaseStorage implements Storage`), `ExpenseManager` doesn't need to change.
- **Q: Why does `WebServer` check `targetPath.startsWith(WEB_ROOT)`?**
  - *A:* To prevent **path traversal attacks** (like `GET /../src/WebServer.java` or `GET /../expenses.csv`) from reading files outside the `web/` folder.
- **Q: Where is the monthly budget stored?**
  - *A:* In the browser's `localStorage` (`studentMonthlyBudget`), so it persists across page refreshes without needing a separate backend config file.
