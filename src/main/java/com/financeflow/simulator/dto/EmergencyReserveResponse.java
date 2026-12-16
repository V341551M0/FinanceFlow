package com.financeflow.simulator.dto;

import java.math.BigDecimal;

public record EmergencyReserveResponse(
        BigDecimal targetAmount,
        BigDecimal remainingAmount,
        BigDecimal completionPercent,
        Integer estimatedMonthsToTarget
) {}
