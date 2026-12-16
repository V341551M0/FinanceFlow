import { http } from './http';

export interface CompoundInterestRequest {
  initialAmount: number;
  monthlyContribution: number;
  annualInterestRatePercent: number;
  annualInflationRatePercent: number;
  years: number;
  scenarioSpreadPercent: number;
}

export interface CompoundInterestResponse {
  totalInvested: number;
  finalNominalAmount: number;
  totalInterestEarned: number;
  finalRealAmount: number;
  monthlyEffectiveRatePercent: number;
  scenarios: {
    pessimisticFinalAmount: number;
    baselineFinalAmount: number;
    optimisticFinalAmount: number;
  };
  yearlyProjection: Array<{
    year: number;
    invested: number;
    nominalBalance: number;
    realBalance: number;
  }>;
}

export interface EmergencyReserveRequest {
  monthlyEssentialExpenses: number;
  targetMonths: number;
  currentSavedAmount: number;
  monthlyContribution: number;
}

export interface EmergencyReserveResponse {
  targetAmount: number;
  remainingAmount: number;
  completionPercent: number;
  estimatedMonthsToTarget: number | null;
}

export interface DebtComparisonRequest {
  principal: number;
  annualInterestRatePercent: number;
  termMonths: number;
}

export interface DebtComparisonResponse {
  price: {
    firstInstallment: number;
    lastInstallment: number;
    totalInterest: number;
    totalPaid: number;
  };
  sac: {
    firstInstallment: number;
    lastInstallment: number;
    totalInterest: number;
    totalPaid: number;
  };
  interestSavingsWithSac: number;
}

export const simulatorsApi = {
  compoundInterest: (payload: CompoundInterestRequest) =>
    http
      .post<CompoundInterestResponse>('/simulators/compound-interest', payload)
      .then((r) => r.data),
  emergencyReserve: (payload: EmergencyReserveRequest) =>
    http
      .post<EmergencyReserveResponse>('/simulators/emergency-reserve', payload)
      .then((r) => r.data),
  debtComparison: (payload: DebtComparisonRequest) =>
    http
      .post<DebtComparisonResponse>('/simulators/debt-comparison', payload)
      .then((r) => r.data),
};
