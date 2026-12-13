import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * OOP Concepts: ENCAPSULATION, COMPOSITION, and POLYMORPHISM
 * - Manages the in-memory list of Expense objects and delegates persistence
 *   to a Storage interface (polymorphism: works with any Storage implementation).
 * - Exposes clean business methods: add, remove, getAll, getTotal, totalByCategory.
 */
public class ExpenseManager {

    private final List<Expense> expenses;
    private final Storage storage;

    public ExpenseManager(Storage storage) {
        this.storage = storage;
        // Load previously saved expenses on startup
        this.expenses = new ArrayList<>(storage.load());
    }

    public synchronized void add(Expense expense) {
        if (expense == null) {
            throw new IllegalArgumentException("Expense cannot be null.");
        }
        expenses.add(expense);
        storage.save(expenses);
    }

    public synchronized boolean remove(int index) {
        if (index < 0 || index >= expenses.size()) {
            return false;
        }
        expenses.remove(index);
        storage.save(expenses);
        return true;
    }

    public synchronized List<Expense> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(expenses));
    }

    public synchronized double getTotal() {
        double total = 0.0;
        for (Expense expense : expenses) {
            total += expense.getAmount();
        }
        return total;
    }

    public synchronized Map<Category, Double> totalByCategory() {
        Map<Category, Double> totals = new EnumMap<>(Category.class);
        // Initialize every category with 0.0 so the API always returns all categories
        for (Category category : Category.values()) {
            totals.put(category, 0.0);
        }
        for (Expense expense : expenses) {
            Category cat = expense.getCategory();
            totals.put(cat, totals.get(cat) + expense.getAmount());
        }
        return totals;
    }
}
