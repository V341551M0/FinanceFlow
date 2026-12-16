import { useState } from 'react';
import { useMutation } from '@tanstack/react-query';
import ReactECharts from 'echarts-for-react';
import { Calculator } from 'lucide-react';
import { simulatorsApi } from '@/api/simulators';

const formatBRL = (v: number) =>
  new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(v || 0);

export default function SimulatorsPage() {
  const [initialAmount, setInitialAmount] = useState('10000');
  const [monthlyContribution, setMonthlyContribution] = useState('500');
  const [annualRate, setAnnualRate] = useState('12');
  const [annualInflation, setAnnualInflation] = useState('4.5');
  const [years, setYears] = useState('10');

  const [essentialExpenses, setEssentialExpenses] = useState('3000');
  const [targetMonths, setTargetMonths] = useState('6');
  const [currentSaved, setCurrentSaved] = useState('6000');
  const [reserveMonthly, setReserveMonthly] = useState('1000');

  const [debtPrincipal, setDebtPrincipal] = useState('200000');
  const [debtRate, setDebtRate] = useState('10');
  const [debtMonths, setDebtMonths] = useState('120');

  const compoundMut = useMutation({
    mutationFn: simulatorsApi.compoundInterest,
  });

  const reserveMut = useMutation({
    mutationFn: simulatorsApi.emergencyReserve,
  });

  const debtMut = useMutation({
    mutationFn: simulatorsApi.debtComparison,
  });

  const chartOption = compoundMut.data
    ? {
        backgroundColor: 'transparent',
        tooltip: { trigger: 'axis' },
        legend: { textStyle: { color: '#94a3b8' } },
        xAxis: {
          type: 'category',
          data: compoundMut.data.yearlyProjection.map((p) => `Ano ${p.year}`),
          axisLabel: { color: '#94a3b8' },
        },
        yAxis: {
          type: 'value',
          axisLabel: { color: '#94a3b8' },
          splitLine: { lineStyle: { color: '#1e293b' } },
        },
        series: [
          {
            name: 'Investido',
            type: 'line',
            data: compoundMut.data.yearlyProjection.map((p) => p.invested),
            smooth: true,
          },
          {
            name: 'Nominal',
            type: 'line',
            data: compoundMut.data.yearlyProjection.map((p) => p.nominalBalance),
            smooth: true,
          },
          {
            name: 'Real (descont. inflação)',
            type: 'line',
            data: compoundMut.data.yearlyProjection.map((p) => p.realBalance),
            smooth: true,
          },
        ],
      }
    : null;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="flex items-center gap-2 text-2xl font-semibold text-white">
          <Calculator className="text-brand-400" size={24} />
          Simuladores Financeiros
        </h1>
        <p className="text-sm text-slate-400">
          Projeções determinísticas de juros compostos, reserva de emergência e amortização SAC vs. PRICE.
        </p>
      </div>

      {/* Juros Compostos */}
      <div className="space-y-4 rounded-xl border border-surface-800 bg-surface-900 p-5">
        <h2 className="text-base font-medium text-white">Juros Compostos & Cenários</h2>
        <div className="grid gap-3 sm:grid-cols-5">
          <input value={initialAmount} onChange={(e) => setInitialAmount(e.target.value)} placeholder="Inicial (R$)" className="rounded-lg border border-surface-700 bg-surface-950 px-3 py-2 text-sm text-white" />
          <input value={monthlyContribution} onChange={(e) => setMonthlyContribution(e.target.value)} placeholder="Aporte mensal" className="rounded-lg border border-surface-700 bg-surface-950 px-3 py-2 text-sm text-white" />
          <input value={annualRate} onChange={(e) => setAnnualRate(e.target.value)} placeholder="Taxa anual (%)" className="rounded-lg border border-surface-700 bg-surface-950 px-3 py-2 text-sm text-white" />
          <input value={annualInflation} onChange={(e) => setAnnualInflation(e.target.value)} placeholder="Inflação (%)" className="rounded-lg border border-surface-700 bg-surface-950 px-3 py-2 text-sm text-white" />
          <input value={years} onChange={(e) => setYears(e.target.value)} placeholder="Anos" className="rounded-lg border border-surface-700 bg-surface-950 px-3 py-2 text-sm text-white" />
        </div>
        <button
          onClick={() =>
            compoundMut.mutate({
              initialAmount: Number(initialAmount),
              monthlyContribution: Number(monthlyContribution),
              annualInterestRatePercent: Number(annualRate),
              annualInflationRatePercent: Number(annualInflation),
              years: Number(years),
              scenarioSpreadPercent: 2,
            })
          }
          className="rounded-lg bg-brand-600 px-4 py-2 text-sm font-medium text-white hover:bg-brand-500"
        >
          Simular Projeção
        </button>

        {compoundMut.data && (
          <div className="space-y-4">
            <div className="grid gap-3 sm:grid-cols-4">
              <div className="rounded-lg bg-surface-950 p-3">
                <p className="text-xs text-slate-400">Total Investido</p>
                <p className="font-semibold text-white">{formatBRL(compoundMut.data.totalInvested)}</p>
              </div>
              <div className="rounded-lg bg-surface-950 p-3">
                <p className="text-xs text-slate-400">Montante Final (Base)</p>
                <p className="font-semibold text-emerald-400">{formatBRL(compoundMut.data.finalNominalAmount)}</p>
              </div>
              <div className="rounded-lg bg-surface-950 p-3">
                <p className="text-xs text-slate-400">Valor Real (Inflação)</p>
                <p className="font-semibold text-brand-400">{formatBRL(compoundMut.data.finalRealAmount)}</p>
              </div>
              <div className="rounded-lg bg-surface-950 p-3">
                <p className="text-xs text-slate-400">Cenário Otimista</p>
                <p className="font-semibold text-emerald-300">{formatBRL(compoundMut.data.scenarios.optimisticFinalAmount)}</p>
              </div>
            </div>
            {chartOption && <ReactECharts option={chartOption} style={{ height: 280 }} />}
          </div>
        )}
      </div>

      {/* Reserva de Emergência & Dívidas */}
      <div className="grid gap-6 lg:grid-cols-2">
        <div className="space-y-4 rounded-xl border border-surface-800 bg-surface-900 p-5">
          <h2 className="text-base font-medium text-white">Reserva de Emergência</h2>
          <div className="grid gap-3 sm:grid-cols-2">
            <input value={essentialExpenses} onChange={(e) => setEssentialExpenses(e.target.value)} placeholder="Custo mensal essencial" className="rounded-lg border border-surface-700 bg-surface-950 px-3 py-2 text-sm text-white" />
            <input value={targetMonths} onChange={(e) => setTargetMonths(e.target.value)} placeholder="Meses desejados" className="rounded-lg border border-surface-700 bg-surface-950 px-3 py-2 text-sm text-white" />
            <input value={currentSaved} onChange={(e) => setCurrentSaved(e.target.value)} placeholder="Já guardado (R$)" className="rounded-lg border border-surface-700 bg-surface-950 px-3 py-2 text-sm text-white" />
            <input value={reserveMonthly} onChange={(e) => setReserveMonthly(e.target.value)} placeholder="Aporte mensal (R$)" className="rounded-lg border border-surface-700 bg-surface-950 px-3 py-2 text-sm text-white" />
          </div>
          <button
            onClick={() =>
              reserveMut.mutate({
                monthlyEssentialExpenses: Number(essentialExpenses),
                targetMonths: Number(targetMonths),
                currentSavedAmount: Number(currentSaved),
                monthlyContribution: Number(reserveMonthly),
              })
            }
            className="rounded-lg bg-brand-600 px-4 py-2 text-sm font-medium text-white hover:bg-brand-500"
          >
            Calcular Reserva
          </button>
          {reserveMut.data && (
            <div className="space-y-1 rounded-lg bg-surface-950 p-3 text-sm text-slate-300">
              <p>Meta ideal: <strong className="text-white">{formatBRL(reserveMut.data.targetAmount)}</strong></p>
              <p>Falta acumular: <strong className="text-amber-400">{formatBRL(reserveMut.data.remainingAmount)}</strong></p>
              <p>Progresso atual: <strong className="text-brand-400">{reserveMut.data.completionPercent}%</strong></p>
              <p>Prazo estimado: <strong className="text-emerald-400">{reserveMut.data.estimatedMonthsToTarget ?? '—'} meses</strong></p>
            </div>
          )}
        </div>

        <div className="space-y-4 rounded-xl border border-surface-800 bg-surface-900 p-5">
          <h2 className="text-base font-medium text-white">Amortização: SAC vs. PRICE</h2>
          <div className="grid gap-3 sm:grid-cols-3">
            <input value={debtPrincipal} onChange={(e) => setDebtPrincipal(e.target.value)} placeholder="Principal (R$)" className="rounded-lg border border-surface-700 bg-surface-950 px-3 py-2 text-sm text-white" />
            <input value={debtRate} onChange={(e) => setDebtRate(e.target.value)} placeholder="Juros anual (%)" className="rounded-lg border border-surface-700 bg-surface-950 px-3 py-2 text-sm text-white" />
            <input value={debtMonths} onChange={(e) => setDebtMonths(e.target.value)} placeholder="Prazo (meses)" className="rounded-lg border border-surface-700 bg-surface-950 px-3 py-2 text-sm text-white" />
          </div>
          <button
            onClick={() =>
              debtMut.mutate({
                principal: Number(debtPrincipal),
                annualInterestRatePercent: Number(debtRate),
                termMonths: Number(debtMonths),
              })
            }
            className="rounded-lg bg-brand-600 px-4 py-2 text-sm font-medium text-white hover:bg-brand-500"
          >
            Comparar Sistemas
          </button>
          {debtMut.data && (
            <div className="space-y-1 rounded-lg bg-surface-950 p-3 text-sm text-slate-300">
              <p>PRICE (total de juros): <strong className="text-rose-400">{formatBRL(debtMut.data.price.totalInterest)}</strong></p>
              <p>SAC (total de juros): <strong className="text-amber-300">{formatBRL(debtMut.data.sac.totalInterest)}</strong></p>
              <p>Economia escolhendo SAC: <strong className="text-emerald-400">{formatBRL(debtMut.data.interestSavingsWithSac)}</strong></p>
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
