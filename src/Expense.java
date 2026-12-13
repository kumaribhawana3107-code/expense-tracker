/**
 * OOP Concepts: INHERITANCE and POLYMORPHISM (Method Overriding)
 * - Inheritance: 'Expense extends Transaction' reuses title, amount, date, and
 *   their getters from the parent Transaction class, while adding a Category.
 * - Method Overriding: Provides a concrete implementation of getType().
 */
public class Expense extends Transaction {

    private final Category category;

    public Expense(String title, double amount, String date, Category category) {
        // Call parent constructor using super()
        super(title, amount, date);
        if (category == null) {
            throw new IllegalArgumentException("Category cannot be null.");
        }
        this.category = category;
    }

    public Category getCategory() {
        return category;
    }

    @Override
    public String getType() {
        return "EXPENSE";
    }
}
