package com.financeflow.simulator.dto;

import java.math.BigDecimal;
import java.util.List;

public record CompoundInterestResponse(
        BigDecimal totalInvested,
        BigDecimal finalNominalAmount,
        BigDecimal totalInterestEarned,
        BigDecimal finalRealAmount,
        BigDecimal monthlyEffectiveRatePercent,
        ScenariosSummary scenarios,
        List<YearlyProjectionPoint> yearlyProjection
) {
    public record ScenariosSummary(
            BigDecimal pessimisticFinalAmount,
            BigDecimal baselineFinalAmount,
            BigDecimal optimisticFinalAmount
    ) {}

    public record YearlyProjectionPoint(
            int year,
            BigDecimal invested,
            BigDecimal nominalBalance,
            BigDecimal realBalance
    ) {}
}
