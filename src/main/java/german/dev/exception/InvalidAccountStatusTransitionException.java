package german.dev.exception;

public class InvalidAccountStatusTransitionException extends IllegalStateException {

    public InvalidAccountStatusTransitionException(String message) {
        super(message);
    }
}
