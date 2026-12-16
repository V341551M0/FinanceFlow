package com.financeflow.simulator;

import com.financeflow.simulator.dto.*;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
public class FinancialSimulatorService {

    private static final MathContext MC = MathContext.DECIMAL64;

    public CompoundInterestResponse simulateCompoundInterest(CompoundInterestRequest req) {
        BigDecimal inflation = req.annualInflationRatePercent() != null
                ? req.annualInflationRatePercent()
                : BigDecimal.ZERO;
        BigDecimal spread = req.scenarioSpreadPercent() != null
                ? req.scenarioSpreadPercent()
                : new BigDecimal("2.0");

        double monthlyRate = toMonthlyRate(req.annualInterestRatePercent());
        double monthlyInflation = toMonthlyRate(inflation);

        BigDecimal balance = req.initialAmount();
        BigDecimal invested = req.initialAmount();
        int totalMonths = req.years() * 12;

        List<CompoundInterestResponse.YearlyProjectionPoint> yearly = new ArrayList<>();

        for (int month = 1; month <= totalMonths; month++) {
            balance = balance.multiply(BigDecimal.valueOf(1.0 + monthlyRate), MC)
                    .add(req.monthlyContribution(), MC);
            invested = invested.add(req.monthlyContribution(), MC);

            if (month % 12 == 0) {
                double discountFactor = Math.pow(1.0 + monthlyInflation, month);
                BigDecimal realBalance = balance.divide(BigDecimal.valueOf(discountFactor), MC);
                yearly.add(new CompoundInterestResponse.YearlyProjectionPoint(
                        month / 12,
                        money(invested),
                        money(balance),
                        money(realBalance)
                ));
            }
        }

        double discountFinal = Math.pow(1.0 + monthlyInflation, totalMonths);
        BigDecimal realFinal = balance.divide(BigDecimal.valueOf(discountFinal), MC);
        BigDecimal interestEarned = balance.subtract(invested);

        BigDecimal pessimisticRate = req.annualInterestRatePercent().subtract(spread).max(BigDecimal.ZERO);
        BigDecimal optimisticRate = req.annualInterestRatePercent().add(spread);

        BigDecimal pessimistic = computeFinalNominal(req.initialAmount(), req.monthlyContribution(), pessimisticRate, totalMonths);
        BigDecimal optimistic = computeFinalNominal(req.initialAmount(), req.monthlyContribution(), optimisticRate, totalMonths);

        return new CompoundInterestResponse(
                money(invested),
                money(balance),
                money(interestEarned),
                money(realFinal),
                BigDecimal.valueOf(monthlyRate * 100.0).setScale(4, RoundingMode.HALF_EVEN),
                new CompoundInterestResponse.ScenariosSummary(
                        money(pessimistic),
                        money(balance),
                        money(optimistic)
                ),
                yearly
        );
    }

    public EmergencyReserveResponse simulateEmergencyReserve(EmergencyReserveRequest req) {
        BigDecimal target = req.monthlyEssentialExpenses().multiply(BigDecimal.valueOf(req.targetMonths()));
        BigDecimal remaining = target.subtract(req.currentSavedAmount()).max(BigDecimal.ZERO);

        BigDecimal completion = req.currentSavedAmount()
                .multiply(new BigDecimal("100"))
                .divide(target, 2, RoundingMode.HALF_EVEN)
                .min(new BigDecimal("100.00"));

        Integer estimatedMonths = null;
        if (remaining.compareTo(BigDecimal.ZERO) == 0) {
            estimatedMonths = 0;
        } else if (req.monthlyContribution().compareTo(BigDecimal.ZERO) > 0) {
            estimatedMonths = remaining.divide(req.monthlyContribution(), 0, RoundingMode.CEILING).intValue();
        }

        return new EmergencyReserveResponse(
                money(target),
                money(remaining),
                completion,
                estimatedMonths
        );
    }

    public DebtComparisonResponse compareDebtSystems(DebtComparisonRequest req) {
        double i = toMonthlyRate(req.annualInterestRatePercent());
        int n = req.termMonths();
        BigDecimal p = req.principal();

        // Tabela PRICE (parcelas fixas)
        double factor = Math.pow(1.0 + i, n);
        BigDecimal priceInstallment = p.multiply(BigDecimal.valueOf(i * factor / (factor - 1.0)), MC);
        BigDecimal priceTotalPaid = priceInstallment.multiply(BigDecimal.valueOf(n), MC);
        BigDecimal priceTotalInterest = priceTotalPaid.subtract(p);

        // Tabela SAC (amortização constante)
        BigDecimal constantAmort = p.divide(BigDecimal.valueOf(n), MC);
        BigDecimal sacBalance = p;
        BigDecimal sacTotalInterest = BigDecimal.ZERO;
        BigDecimal sacFirst = BigDecimal.ZERO;
        BigDecimal sacLast = BigDecimal.ZERO;

        for (int m = 1; m <= n; m++) {
            BigDecimal interest = sacBalance.multiply(BigDecimal.valueOf(i), MC);
            BigDecimal installment = constantAmort.add(interest, MC);
            if (m == 1) sacFirst = installment;
            if (m == n) sacLast = installment;
            sacTotalInterest = sacTotalInterest.add(interest, MC);
            sacBalance = sacBalance.subtract(constantAmort, MC).max(BigDecimal.ZERO);
        }

        BigDecimal sacTotalPaid = p.add(sacTotalInterest, MC);
        BigDecimal savings = priceTotalInterest.subtract(sacTotalInterest).max(BigDecimal.ZERO);

        return new DebtComparisonResponse(
                new DebtComparisonResponse.SystemSummary(
                        money(priceInstallment),
                        money(priceInstallment),
                        money(priceTotalInterest),
                        money(priceTotalPaid)
                ),
                new DebtComparisonResponse.SystemSummary(
                        money(sacFirst),
                        money(sacLast),
                        money(sacTotalInterest),
                        money(sacTotalPaid)
                ),
                money(savings)
        );
    }

    private BigDecimal computeFinalNominal(BigDecimal initial, BigDecimal monthly,
                                           BigDecimal annualRatePercent, int totalMonths) {
        double r = toMonthlyRate(annualRatePercent);
        BigDecimal bal = initial;
        for (int m = 1; m <= totalMonths; m++) {
            bal = bal.multiply(BigDecimal.valueOf(1.0 + r), MC).add(monthly, MC);
        }
        return bal;
    }

    private double toMonthlyRate(BigDecimal annualPercent) {
        double annual = annualPercent.doubleValue() / 100.0;
        return Math.pow(1.0 + annual, 1.0 / 12.0) - 1.0;
    }

    private BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_EVEN);
    }
}
