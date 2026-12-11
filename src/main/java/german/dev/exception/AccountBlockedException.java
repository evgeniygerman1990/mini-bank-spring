package german.dev.exception;

public class AccountBlockedException extends InvalidTransferException {
    public AccountBlockedException(String message) {
        super(message);
    }
}
