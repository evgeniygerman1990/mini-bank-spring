package german.dev.exception;

public class SameAccountTransferException extends InvalidTransferException {

    public SameAccountTransferException(String message) {
        super(message);
    }
}
