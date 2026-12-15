SELECT NEW german.dev.repository.dto.ClientBalanceSummary(
    c.fullName,
    COUNT(a.id),
    CAST(COALESCE(SUM(a.balance), 0) AS BigDecimal),
    CAST(ROUND(COALESCE(AVG(a.balance), 0), 2) AS BigDecimal)
)
FROM Client c
LEFT JOIN c.accounts a
GROUP BY c.id, c.fullName
HAVING COALESCE(SUM(a.balance), 0) > :minTotalBalance