package com.financeflow.simulator.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record CompoundInterestRequest(
        @NotNull @DecimalMin("0.00") BigDecimal initialAmount,
        @NotNull @DecimalMin("0.00") BigDecimal monthlyContribution,
        @NotNull @DecimalMin("0.00") BigDecimal annualInterestRatePercent,
        @DecimalMin("0.00") BigDecimal annualInflationRatePercent,
        @Min(1) @Max(60) int years,
        @DecimalMin("0.00") BigDecimal scenarioSpreadPercent
) {}
