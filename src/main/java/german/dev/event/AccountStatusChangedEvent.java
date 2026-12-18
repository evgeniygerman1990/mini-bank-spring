package german.dev.event;

import german.dev.domain.AccountStatus;

public record AccountStatusChangedEvent(
        Long accountId,
        String accountNumber,
        AccountStatus previousStatus,
        AccountStatus newStatus
) {
}