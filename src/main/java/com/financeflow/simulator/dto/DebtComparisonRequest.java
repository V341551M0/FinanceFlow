package com.financeflow.simulator.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record DebtComparisonRequest(
        @NotNull @DecimalMin("0.01") BigDecimal principal,
        @NotNull @DecimalMin("0.01") BigDecimal annualInterestRatePercent,
        @Min(1) @Max(480) int termMonths
) {}
