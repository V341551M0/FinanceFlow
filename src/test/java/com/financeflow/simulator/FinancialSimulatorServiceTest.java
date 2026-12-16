package com.financeflow.simulator;

import com.financeflow.simulator.dto.CompoundInterestRequest;
import com.financeflow.simulator.dto.DebtComparisonRequest;
import com.financeflow.simulator.dto.EmergencyReserveRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.*;

class FinancialSimulatorServiceTest {

    private final FinancialSimulatorService service = new FinancialSimulatorService();

    @Test
    void compoundInterest_computesRealAmountAndOrderedScenarios() {
        var req = new CompoundInterestRequest(
                new BigDecimal("10000.00"),
                new BigDecimal("500.00"),
                new BigDecimal("12.00"),
                new BigDecimal("4.50"),
                10,
                new BigDecimal("2.00")
        );

        var res = service.simulateCompoundInterest(req);

        assertThat(res.yearlyProjection()).hasSize(10);
        assertThat(res.totalInvested()).isEqualByComparingTo("70000.00");
        assertThat(res.finalNominalAmount()).isGreaterThan(res.totalInvested());
        assertThat(res.finalRealAmount()).isLessThan(res.finalNominalAmount());
        assertThat(res.scenarios().pessimisticFinalAmount())
                .isLessThan(res.scenarios().baselineFinalAmount())
                .isLessThan(res.scenarios().optimisticFinalAmount());
    }

    @Test
    void emergencyReserve_computesTargetRemainingAndEstimatedMonths() {
        var req = new EmergencyReserveRequest(
                new BigDecimal("3000.00"),
                6,
                new BigDecimal("6000.00"),
                new BigDecimal("1000.00")
        );

        var res = service.simulateEmergencyReserve(req);

        assertThat(res.targetAmount()).isEqualByComparingTo("18000.00");
        assertThat(res.remainingAmount()).isEqualByComparingTo("12000.00");
        assertThat(res.completionPercent()).isEqualByComparingTo("33.33");
        assertThat(res.estimatedMonthsToTarget()).isEqualTo(12);
    }

    @Test
    void debtComparison_sacSavesInterestComparedToPrice() {
        var req = new DebtComparisonRequest(
                new BigDecimal("200000.00"),
                new BigDecimal("10.00"),
                120
        );

        var res = service.compareDebtSystems(req);

        assertThat(res.sac().firstInstallment()).isGreaterThan(res.sac().lastInstallment());
        assertThat(res.price().firstInstallment()).isEqualByComparingTo(res.price().lastInstallment());
        assertThat(res.sac().totalInterest()).isLessThan(res.price().totalInterest());
        assertThat(res.interestSavingsWithSac()).isPositive();
    }
}
