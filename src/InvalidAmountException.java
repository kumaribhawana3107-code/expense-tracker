/**
 * OOP Concept: CUSTOM EXCEPTION (Inheritance from RuntimeException)
 * Thrown whenever a transaction receives an invalid amount (such as <= 0 or NaN).
 * Extending RuntimeException lets us signal domain validation errors cleanly.
 */
public class InvalidAmountException extends RuntimeException {

    public InvalidAmountException(String message) {
        super(message);
    }
}
