package german.dev.validation;

import german.dev.domain.Account;
import german.dev.domain.Transfer;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TransferValidatorTest {

    @Mock
    private Validator validator;

    @Mock
    private Transfer transfer;

    @Mock
    private Account fromAccount;

    @Mock
    private Account toAccount;

    @Mock
    private ConstraintViolation<Transfer> violation;

    @InjectMocks
    private TransferValidator transferValidator;

    @Test
    void shouldRejectNullTransfer() {
        assertThrows(IllegalArgumentException.class, () ->
                transferValidator.validateForSave(null)
        );

        verifyNoInteractions(validator);
    }

    @Test
    void shouldRejectTransferWithExistingId() {
        when(transfer.getId()).thenReturn(1L);

        assertThrows(IllegalStateException.class, () ->
                transferValidator.validateForSave(transfer)
        );

        verifyNoInteractions(validator);
    }

    @Test
    void shouldRejectTransferWithValidationViolations() {
        when(transfer.getId()).thenReturn(null);
        when(validator.validate(transfer)).thenReturn(Set.of(violation));
        when(violation.getMessage()).thenReturn("Некорректный перевод");

        var exception = assertThrows(IllegalArgumentException.class, () ->
                transferValidator.validateForSave(transfer)
        );

        assertEquals("Некорректный перевод", exception.getMessage());
    }

    @Test
    void shouldRejectMissingSenderAccountId() {
        when(transfer.getId()).thenReturn(null);
        when(validator.validate(transfer)).thenReturn(Set.of());
        when(transfer.getFromAccount()).thenReturn(fromAccount);
        when(fromAccount.getId()).thenReturn(null);

        assertThrows(IllegalArgumentException.class, () ->
                transferValidator.validateForSave(transfer)
        );
    }

    @Test
    void shouldRejectMissingReceiverAccountId() {
        when(transfer.getId()).thenReturn(null);
        when(validator.validate(transfer)).thenReturn(Set.of());
        when(transfer.getFromAccount()).thenReturn(fromAccount);
        when(fromAccount.getId()).thenReturn(1L);
        when(transfer.getToAccount()).thenReturn(toAccount);
        when(toAccount.getId()).thenReturn(null);

        assertThrows(IllegalArgumentException.class, () ->
                transferValidator.validateForSave(transfer)
        );
    }

    @Test
    void shouldAcceptValidTransfer() {
        when(transfer.getId()).thenReturn(null);
        when(validator.validate(transfer)).thenReturn(Set.of());
        when(transfer.getFromAccount()).thenReturn(fromAccount);
        when(fromAccount.getId()).thenReturn(1L);
        when(transfer.getToAccount()).thenReturn(toAccount);
        when(toAccount.getId()).thenReturn(2L);

        assertDoesNotThrow(() ->
                transferValidator.validateForSave(transfer)
        );

        verify(validator).validate(transfer);
    }
}