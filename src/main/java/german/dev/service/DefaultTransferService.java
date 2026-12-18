package german.dev.service;

import german.dev.config.BankProperties;
import german.dev.domain.Account;
import german.dev.domain.AccountStatus;
import german.dev.domain.Transfer;
import german.dev.event.TransferFailedEvent;
import german.dev.event.TransferSucceededEvent;
import german.dev.exception.AccountBlockedException;
import german.dev.exception.AccountNotFoundException;
import german.dev.exception.InvalidTransferException;
import german.dev.exception.NotEnoughMoneyException;
import german.dev.exception.SameAccountTransferException;
import german.dev.repository.AccountRepository;
import german.dev.repository.TransferRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.math.BigDecimal;

@Slf4j
@Service
@RequiredArgsConstructor
public class DefaultTransferService implements TransferService {

    private final AccountRepository accountRepository;
    private final TransferRepository transferRepository;
    private final BankProperties bankProperties;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional
    public void transfer(String fromAccountNumber, String toAccountNumber, BigDecimal amount, String comment) {
        try {
            if (amount == null) {
                throw new InvalidTransferException("Должна быть указана сумма перевода");
            }
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                throw new InvalidTransferException("Сумма перевода должна быть больше 0");
            }
            if (comment != null && comment.codePointCount(0, comment.length()) > 255) {
                throw new InvalidTransferException(
                        "Комментарий к переводу не должен превышать 255 символов");
            }
            if (amount.stripTrailingZeros().scale() > 2) {
                throw new InvalidTransferException("Сумма перевода должна иметь не более двух знаков после запятой");
            }
            BigDecimal maxTransferAmount = bankProperties.transfer().maxAmount();
            if (amount.compareTo(maxTransferAmount) > 0) {
                throw new InvalidTransferException("Сумма перевода превышает установленный лимит " + maxTransferAmount.toPlainString());
            }
            if (fromAccountNumber == null || fromAccountNumber.isBlank()) {
                throw new InvalidTransferException("Номер счёта отправителя не может быть null или пустой строкой");
            }
            if (toAccountNumber == null || toAccountNumber.isBlank()) {
                throw new InvalidTransferException("Номер счёта получателя не может быть null или пустой строкой");
            }
            if (fromAccountNumber.equals(toAccountNumber)) {
                throw new SameAccountTransferException("Номера счетов отправителя и получателя должны быть разными");
            }
            performTransfer(fromAccountNumber, toAccountNumber, amount, comment);
        } catch (RuntimeException exception) {
            String reason = failureReason(exception);

            log.debug("Перевод отклонён. Тип исключения: {}",
                    exception.getClass().getSimpleName());

            eventPublisher.publishEvent(new TransferFailedEvent(
                    fromAccountNumber, toAccountNumber, amount, reason));
            throw exception;
        }
    }

    private String failureReason(RuntimeException exception) {
        if (exception instanceof InvalidTransferException
                || exception instanceof AccountNotFoundException
                || exception instanceof NotEnoughMoneyException) {
            return exception.getMessage();
        }
        return "Техническая ошибка при переводе";
    }

    private void performTransfer(String fromAccountNumber, String toAccountNumber, BigDecimal amount, String comment) {
        String firstAccountNumber;
        String secondAccountNumber;
        if (fromAccountNumber.compareTo(toAccountNumber) < 0) {
            firstAccountNumber = fromAccountNumber;
            secondAccountNumber = toAccountNumber;
        } else {
            firstAccountNumber = toAccountNumber;
            secondAccountNumber = fromAccountNumber;
        }
        Account firstAccount = accountRepository.findByAccountNumberForUpdate(firstAccountNumber)
                .orElseThrow(() -> new AccountNotFoundException("Первый счёт не найден"));
        Account secondAccount = accountRepository.findByAccountNumberForUpdate(secondAccountNumber)
                .orElseThrow(() -> new AccountNotFoundException("Второй счёт не найден"));
        Account fromAccount;
        Account toAccount;
        if (firstAccountNumber.equals(fromAccountNumber)) {
            fromAccount = firstAccount;
            toAccount = secondAccount;
        } else {
            fromAccount = secondAccount;
            toAccount = firstAccount;
        }
        if (fromAccount.getStatus() == AccountStatus.BLOCKED) {
            throw new AccountBlockedException("Счёт отправителя заблокирован");
        }
        if (fromAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new InvalidTransferException("Счёт отправителя не активен");
        }
        if (toAccount.getStatus() == AccountStatus.BLOCKED) {
            throw new AccountBlockedException("Счёт получателя заблокирован");
        }
        if (toAccount.getStatus() != AccountStatus.ACTIVE) {
            throw new InvalidTransferException("Счёт получателя не активен");
        }
        if (bankProperties.transfer().allowSameCurrencyOnly()
                && fromAccount.getCurrency() != toAccount.getCurrency()) {
            throw new InvalidTransferException(
                    "Переводы между счетами с разной валютой не поддерживаются"
            );
        }
        if (fromAccount.getBalance().compareTo(amount) < 0) {
            throw new NotEnoughMoneyException("Недостаточно средств на счёте");
        }
        BigDecimal newFromBalance = fromAccount.getBalance().subtract(amount);
        BigDecimal newToBalance = toAccount.getBalance().add(amount);
        accountRepository.updateBalance(fromAccount.getId(), newFromBalance);
        accountRepository.updateBalance(toAccount.getId(), newToBalance);
        Transfer transfer = new Transfer(fromAccount, toAccount, amount, comment);
        transfer.markSuccess();
        Transfer savedTransfer = transferRepository.save(transfer);
        eventPublisher.publishEvent(new TransferSucceededEvent(
                savedTransfer.getId(),
                fromAccount.getId(),
                toAccount.getId(),
                fromAccount.getAccountNumber(),
                amount
        ));
    }
}