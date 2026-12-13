const BUDGET_STORAGE_KEY = "studentMonthlyBudget";

const CATEGORY_LABELS = {
  FOOD: "Food",
  TRAVEL: "Travel",
  BOOKS: "Books",
  ENTERTAINMENT: "Entertainment",
  OTHER: "Other",
};

const CATEGORY_COLORS = {
  FOOD: "#f97316",
  TRAVEL: "#14b8a6",
  BOOKS: "#38bdf8",
  ENTERTAINMENT: "#a855f7",
  OTHER: "#94a3b8",
};

// DOM elements
const budgetInput = document.getElementById("budget-input");
const budgetWarning = document.getElementById("budget-warning");
const budgetWarningText = document.getElementById("budget-warning-text");
const totalSpentEl = document.getElementById("total-spent");
const expenseCountEl = document.getElementById("expense-count");
const budgetLeftEl = document.getElementById("budget-left");
const budgetMetaEl = document.getElementById("budget-meta");
const topCategoryEl = document.getElementById("top-category");
const topCategoryAmountEl = document.getElementById("top-category-amount");

const expenseForm = document.getElementById("expense-form");
const formErrorEl = document.getElementById("form-error");
const titleInput = document.getElementById("title");
const amountInput = document.getElementById("amount");
const dateInput = document.getElementById("date");
const categorySelect = document.getElementById("category");

const expensesTbody = document.getElementById("expenses-tbody");
const tableCountEl = document.getElementById("table-count");
const chartEmptyEl = document.getElementById("chart-empty");

let categoryChart = null;
let latestSummary = { total: 0, byCategory: {} };

function formatCurrency(amount) {
  return "₹" + Number(amount).toFixed(2);
}

function setTodayDate() {
  const today = new Date();
  const yyyy = today.getFullYear();
  const mm = String(today.getMonth() + 1).padStart(2, "0");
  const dd = String(today.getDate()).padStart(2, "0");
  dateInput.value = `${yyyy}-${mm}-${dd}`;
}

function loadBudgetFromStorage() {
  const saved = localStorage.getItem(BUDGET_STORAGE_KEY);
  if (saved !== null && saved !== "") {
    budgetInput.value = saved;
  } else {
    // Default student budget on first visit
    budgetInput.value = "5000";
    localStorage.setItem(BUDGET_STORAGE_KEY, "5000");
  }
}

function getMonthlyBudget() {
  const raw = budgetInput.value.trim();
  if (raw === "") return null;
  const num = Number(raw);
  return Number.isFinite(num) && num >= 0 ? num : null;
}

function updateBudgetDisplay(totalSpent) {
  const budget = getMonthlyBudget();

  if (budget === null) {
    budgetLeftEl.textContent = "—";
    budgetLeftEl.className = "card-value";
    budgetMetaEl.textContent = "Enter a monthly budget above";
    budgetWarning.classList.add("hidden");
    return;
  }

  const remaining = budget - totalSpent;
  budgetLeftEl.textContent = formatCurrency(remaining);

  if (remaining < 0) {
    budgetLeftEl.className = "card-value danger-text";
    budgetMetaEl.textContent = `Budget of ${formatCurrency(budget)} exceeded`;
    budgetWarningText.textContent = `Budget exceeded by ${formatCurrency(
      Math.abs(remaining)
    )}! Try cutting down non-essential spending.`;
    budgetWarning.classList.remove("hidden");
  } else {
    budgetLeftEl.className = "card-value teal-text";
    budgetMetaEl.textContent = `Out of ${formatCurrency(budget)} monthly limit`;
    budgetWarning.classList.add("hidden");
  }
}

function showFormError(message) {
  formErrorEl.textContent = message;
  formErrorEl.classList.remove("hidden");
}

function clearFormError() {
  formErrorEl.textContent = "";
  formErrorEl.classList.add("hidden");
}

async function fetchDashboardData() {
  try {
    const [expensesRes, summaryRes] = await Promise.all([
      fetch("/api/expenses"),
      fetch("/api/summary"),
    ]);

    if (!expensesRes.ok || !summaryRes.ok) {
      throw new Error("Failed to load data from server.");
    }

    const expenses = await expensesRes.json();
    const summary = await summaryRes.json();
    latestSummary = summary;

    renderSummaryCards(expenses, summary);
    renderExpensesTable(expenses);
    renderCategoryChart(summary);
  } catch (err) {
    showFormError("Could not connect to the Java backend server.");
  }
}

function renderSummaryCards(expenses, summary) {
  const total = Number(summary.total || 0);
  totalSpentEl.textContent = formatCurrency(total);
  expenseCountEl.textContent =
    expenses.length === 1 ? "1 expense recorded" : `${expenses.length} expenses recorded`;

  updateBudgetDisplay(total);

  // Find highest-spending category
  const byCat = summary.byCategory || {};
  let topCat = null;
  let topAmount = 0;

  for (const [cat, value] of Object.entries(byCat)) {
    const amount = Number(value);
    if (amount > topAmount) {
      topAmount = amount;
      topCat = cat;
    }
  }

  if (topCat && topAmount > 0) {
    topCategoryEl.textContent = CATEGORY_LABELS[topCat] || topCat;
    topCategoryAmountEl.textContent = `${formatCurrency(topAmount)} spent`;
  } else {
    topCategoryEl.textContent = "—";
    topCategoryAmountEl.textContent = "No spending yet";
  }
}

function renderExpensesTable(expenses) {
  tableCountEl.textContent =
    expenses.length === 1 ? "1 item" : `${expenses.length} items`;

  if (expenses.length === 0) {
    expensesTbody.innerHTML = `
      <tr>
        <td colspan="5" class="empty-row">
          No expenses added yet. Use the form above to record your first expense!
        </td>
      </tr>
    `;
    return;
  }

  // Show newest expenses first, while keeping the original backend index for DELETE
  const rowsHtml = expenses
    .map((expense, index) => ({ expense, index }))
    .reverse()
    .map(({ expense, index }) => {
      const safeTitle = escapeHtml(expense.title);
      const safeDate = escapeHtml(expense.date);
      const cat = expense.category;
      const catLabel = CATEGORY_LABELS[cat] || cat;

      return `
        <tr>
          <td>${safeTitle}</td>
          <td><span class="cat-badge cat-${cat}">${catLabel}</span></td>
          <td>${safeDate}</td>
          <td class="align-right">${formatCurrency(expense.amount)}</td>
          <td class="align-center">
            <button type="button" class="btn-delete" data-index="${index}">
              Delete
            </button>
          </td>
        </tr>
      `;
    })
    .join("");

  expensesTbody.innerHTML = rowsHtml;
}

function renderCategoryChart(summary) {
  const byCat = summary.byCategory || {};
  const keys = Object.keys(CATEGORY_LABELS);
  const values = keys.map((k) => Number(byCat[k] || 0));
  const total = values.reduce((acc, v) => acc + v, 0);

  if (total <= 0) {
    chartEmptyEl.classList.remove("hidden");
    if (categoryChart) {
      categoryChart.destroy();
      categoryChart = null;
    }
    return;
  }

  chartEmptyEl.classList.add("hidden");

  if (typeof Chart === "undefined") {
    chartEmptyEl.textContent = "Chart.js CDN unavailable offline.";
    chartEmptyEl.classList.remove("hidden");
    return;
  }

  const labels = keys.map((k) => CATEGORY_LABELS[k]);
  const colors = keys.map((k) => CATEGORY_COLORS[k]);
  const ctx = document.getElementById("category-chart").getContext("2d");

  if (categoryChart) {
    categoryChart.data.labels = labels;
    categoryChart.data.datasets[0].data = values;
    categoryChart.update();
    return;
  }

  categoryChart = new Chart(ctx, {
    type: "doughnut",
    data: {
      labels,
      datasets: [
        {
          data: values,
          backgroundColor: colors,
          borderColor: "#16223b",
          borderWidth: 3,
          hoverOffset: 6,
        },
      ],
    },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      cutout: "64%",
      plugins: {
        legend: {
          position: "bottom",
          labels: {
            color: "#cbd5e1",
            padding: 16,
            usePointStyle: true,
            font: {
              family: "Plus Jakarta Sans, sans-serif",
              size: 12,
            },
          },
        },
        tooltip: {
          callbacks: {
            label: (ctxItem) => ` ${ctxItem.label}: ${formatCurrency(ctxItem.raw)}`,
          },
        },
      },
    },
  });
}

function escapeHtml(text) {
  const div = document.createElement("div");
  div.textContent = text;
  return div.innerHTML;
}

// Handle Add Expense form submission
expenseForm.addEventListener("submit", async (event) => {
  event.preventDefault();
  clearFormError();

  const title = titleInput.value.trim();
  const amount = amountInput.value.trim();
  const date = dateInput.value.trim();
  const category = categorySelect.value;

  if (!title) {
    showFormError("Please enter an expense title.");
    titleInput.focus();
    return;
  }

  const parsedAmount = Number(amount);
  if (!amount || !Number.isFinite(parsedAmount) || parsedAmount <= 0) {
    showFormError("Please enter a valid amount greater than 0.");
    amountInput.focus();
    return;
  }

  if (!date) {
    showFormError("Please select a valid date.");
    dateInput.focus();
    return;
  }

  const formBody = new URLSearchParams({
    title,
    amount,
    date,
    category,
  });

  try {
    const response = await fetch("/api/expenses", {
      method: "POST",
      headers: {
        "Content-Type": "application/x-www-form-urlencoded;charset=UTF-8",
      },
      body: formBody.toString(),
    });

    const data = await response.json();
    if (!response.ok) {
      showFormError(data.error || "Could not add expense.");
      return;
    }

    expenseForm.reset();
    setTodayDate();
    titleInput.focus();
    await fetchDashboardData();
  } catch (err) {
    showFormError("Network error while saving expense.");
  }
});

// Handle Delete button clicks via event delegation
expensesTbody.addEventListener("click", async (event) => {
  const deleteBtn = event.target.closest(".btn-delete");
  if (!deleteBtn) return;

  const index = deleteBtn.getAttribute("data-index");
  if (index === null) return;

  try {
    const response = await fetch(`/api/expenses/${index}`, {
      method: "DELETE",
    });

    if (!response.ok) {
      const data = await response.json();
      showFormError(data.error || "Could not delete expense.");
      return;
    }

    clearFormError();
    await fetchDashboardData();
  } catch (err) {
    showFormError("Network error while deleting expense.");
  }
});

// Persist monthly budget in localStorage and update UI immediately
budgetInput.addEventListener("input", () => {
  const val = budgetInput.value.trim();
  if (val === "") {
    localStorage.removeItem(BUDGET_STORAGE_KEY);
  } else {
    localStorage.setItem(BUDGET_STORAGE_KEY, val);
  }
  updateBudgetDisplay(Number(latestSummary.total || 0));
});

// Initial setup
setTodayDate();
loadBudgetFromStorage();
fetchDashboardData();
