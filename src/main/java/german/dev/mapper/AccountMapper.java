package german.dev.mapper;

import german.dev.domain.Account;
import german.dev.dto.AccountResponse;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Component
public final class AccountMapper {

    public AccountResponse toResponse(Account account) {
        return new AccountResponse(
                account.getId(),
                account.getClient().getId(),
                account.getClient().getFullName(),
                account.getAccountNumber(),
                account.getCurrency().name(),
                account.getBalance(),
                account.getStatus(),
                toUtcDateTime(account.getOpenedAt()),
                toUtcDateTime(account.getClosedAt())
        );
    }

    private LocalDateTime toUtcDateTime(Instant timestamp) {
        return timestamp == null ? null : LocalDateTime.ofInstant(timestamp, ZoneOffset.UTC);
    }
}
