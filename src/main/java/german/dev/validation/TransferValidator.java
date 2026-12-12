package german.dev.validation;

import german.dev.domain.Transfer;
import jakarta.validation.ConstraintViolation;
import org.springframework.stereotype.Component;
import java.util.Set;
import jakarta.validation.Validator;

@Component
public final class TransferValidator {

    private final jakarta.validation.Validator validator;

    public TransferValidator(jakarta.validation.Validator validator) {
        this.validator = validator;
    }
    public void validateForSave(Transfer transfer) {
        if (transfer == null) {
            throw new IllegalArgumentException("Перевод не может быть null");
        }
        if (transfer.getId() != null) {
            throw new IllegalStateException("ID перевода уже присвоен");
        }
        Set<ConstraintViolation<Transfer>> violations = validator.validate(transfer);

        if(!violations.isEmpty()){
            String errorMessage = violations.iterator().next().getMessage();
            throw new IllegalArgumentException(errorMessage);
        }

        if (transfer.getFromAccount().getId() == null) {
            throw new IllegalArgumentException("Счёт отправителя отсутствует");
        }
        if (transfer.getToAccount().getId() == null) {
            throw new IllegalArgumentException("Счёт получателя отсутствует");
        }
    }
}
