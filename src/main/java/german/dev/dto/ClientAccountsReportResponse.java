package german.dev.dto;

import java.util.List;

public record ClientAccountsReportResponse(
        Long clientId,
        String clientName,
        List<AccountResponse> accounts
) {
}