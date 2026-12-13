/**
 * OOP Concepts: ABSTRACTION and ENCAPSULATION
 * - Abstraction: 'abstract class Transaction' defines the common blueprint for
 *   any financial transaction and declares the abstract method getType(),
 *   forcing subclasses to provide their specific transaction type.
 * - Encapsulation: Fields (title, amount, date) are 'private' and can only be
 *   read through public getter methods after validation in the constructor.
 */
public abstract class Transaction {

    // Private fields (Encapsulation)
    private final String title;
    private final double amount;
    private final String date;

    public Transaction(String title, double amount, String date) {
        if (title == null || title.trim().isEmpty()) {
            throw new IllegalArgumentException("Title cannot be empty.");
        }
        if (Double.isNaN(amount) || Double.isInfinite(amount) || amount <= 0) {
            throw new InvalidAmountException("Amount must be greater than 0.");
        }
        if (date == null || date.trim().isEmpty()) {
            throw new IllegalArgumentException("Date cannot be empty.");
        }

        this.title = title.trim();
        this.amount = amount;
        this.date = date.trim();
    }

    // Public getters (Encapsulation)
    public String getTitle() {
        return title;
    }

    public double getAmount() {
        return amount;
    }

    public String getDate() {
        return date;
    }

    // Abstract method (Abstraction): subclasses must implement this
    public abstract String getType();
}
