package com.financeflow.simulator.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record EmergencyReserveRequest(
        @NotNull @DecimalMin("0.01") BigDecimal monthlyEssentialExpenses,
        @Min(1) @Max(24) int targetMonths,
        @NotNull @DecimalMin("0.00") BigDecimal currentSavedAmount,
        @NotNull @DecimalMin("0.00") BigDecimal monthlyContribution
) {}
