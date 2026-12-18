package german.dev.repository.dto;

import german.dev.domain.AccountStatus;

public record AccountStatusUpdateResult(String accountNumber, AccountStatus previousStatus) {
}
