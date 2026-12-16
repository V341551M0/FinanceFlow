package com.financeflow.simulator.dto;

import java.math.BigDecimal;

public record DebtComparisonResponse(
        SystemSummary price,
        SystemSummary sac,
        BigDecimal interestSavingsWithSac
) {
    public record SystemSummary(
            BigDecimal firstInstallment,
            BigDecimal lastInstallment,
            BigDecimal totalInterest,
            BigDecimal totalPaid
    ) {}
}
