package com.financeflow.simulator;

import com.financeflow.simulator.dto.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/simulators")
public class FinancialSimulatorController {

    private final FinancialSimulatorService service;

    public FinancialSimulatorController(FinancialSimulatorService service) {
        this.service = service;
    }

    @PostMapping("/compound-interest")
    public CompoundInterestResponse compoundInterest(@Valid @RequestBody CompoundInterestRequest req) {
        return service.simulateCompoundInterest(req);
    }

    @PostMapping("/emergency-reserve")
    public EmergencyReserveResponse emergencyReserve(@Valid @RequestBody EmergencyReserveRequest req) {
        return service.simulateEmergencyReserve(req);
    }

    @PostMapping("/debt-comparison")
    public DebtComparisonResponse debtComparison(@Valid @RequestBody DebtComparisonRequest req) {
        return service.compareDebtSystems(req);
    }
}
