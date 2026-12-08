package german.dev.mapper;

import german.dev.domain.Account;
import german.dev.dto.AccountResponse;

public final class AccountMapper {

    private AccountMapper() {
    }

    public static AccountResponse toResponse(Account account) {
        return new AccountResponse(
                account.getId(),
                account.getAccountNumber(),
                account.getBalance(),
                account.getCurrency(),
                account.getStatus(),
                account.getOpenedAt(),
                account.getClosedAt(),
                account.getClient().getId()
        );
    }
}
