import java.util.List;

/**
 * OOP Concept: INTERFACE (Abstraction)
 * Defines a contract for saving and loading expenses without tying the rest
 * of the application to a specific storage mechanism (CSV file, database, etc.).
 */
public interface Storage {

    /**
     * Persists the full list of expenses.
     */
    void save(List<Expense> expenses);

    /**
     * Loads and returns all persisted expenses.
     */
    List<Expense> load();
}
