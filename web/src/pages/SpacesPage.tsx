import { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowRightLeft, Layers, Plus, Trash2 } from 'lucide-react';
import { spacesApi, SpaceType } from '@/api/spaces';

const formatBRL = (v: number) =>
  new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(v || 0);

const TYPE_LABELS: Record<SpaceType, string> = {
  PERSONAL: 'Pessoal',
  SOFTWARE_PROJECT: 'Projeto de Software',
  FREELANCE: 'Freelance',
  ONLINE_STORE: 'Loja Online',
  BUSINESS: 'Negócio',
};

export default function SpacesPage() {
  const qc = useQueryClient();
  const [name, setName] = useState('');
  const [type, setType] = useState<SpaceType>('SOFTWARE_PROJECT');
  const [description, setDescription] = useState('');

  const [srcId, setSrcId] = useState<string>('');
  const [dstId, setDstId] = useState<string>('');
  const [amount, setAmount] = useState<string>('');
  const [txDesc, setTxDesc] = useState('Aporte entre espaços');

  const { data: spaces = [] } = useQuery({
    queryKey: ['spaces'],
    queryFn: spacesApi.list,
  });

  const { data: consolidated } = useQuery({
    queryKey: ['spaces-consolidated'],
    queryFn: () => spacesApi.consolidatedReport(),
  });

  const { data: transfers = [] } = useQuery({
    queryKey: ['spaces-transfers'],
    queryFn: spacesApi.listTransfers,
  });

  const createMutation = useMutation({
    mutationFn: spacesApi.create,
    onSuccess: () => {
      setName('');
      setDescription('');
      qc.invalidateQueries({ queryKey: ['spaces'] });
      qc.invalidateQueries({ queryKey: ['spaces-consolidated'] });
    },
  });

  const archiveMutation = useMutation({
    mutationFn: spacesApi.archive,
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['spaces'] });
      qc.invalidateQueries({ queryKey: ['spaces-consolidated'] });
    },
  });

  const transferMutation = useMutation({
    mutationFn: spacesApi.transfer,
    onSuccess: () => {
      setAmount('');
      qc.invalidateQueries({ queryKey: ['spaces-transfers'] });
      qc.invalidateQueries({ queryKey: ['spaces-consolidated'] });
    },
  });

  return (
    <div className="space-y-6">
      <div className="flex items-center justify-between">
        <div>
          <h1 className="flex items-center gap-2 text-2xl font-semibold text-white">
            <Layers className="text-brand-400" size={24} />
            Espaços Financeiros
          </h1>
          <p className="text-sm text-slate-400">
            Separe finanças pessoais, projetos de software, freelance e negócios sem duplicar lançamentos.
          </p>
        </div>
      </div>

      {consolidated && (
        <div className="grid gap-4 md:grid-cols-4">
          <div className="rounded-xl border border-surface-800 bg-surface-900 p-4">
            <p className="text-xs text-slate-400">Receita Operacional Total</p>
            <p className="mt-1 text-xl font-semibold text-emerald-400">
              {formatBRL(consolidated.totalOperationalIncome)}
            </p>
          </div>
          <div className="rounded-xl border border-surface-800 bg-surface-900 p-4">
            <p className="text-xs text-slate-400">Despesa Operacional Total</p>
            <p className="mt-1 text-xl font-semibold text-rose-400">
              {formatBRL(consolidated.totalOperationalExpense)}
            </p>
          </div>
          <div className="rounded-xl border border-surface-800 bg-surface-900 p-4">
            <p className="text-xs text-slate-400">Resultado Operacional</p>
            <p className="mt-1 text-xl font-semibold text-white">
              {formatBRL(consolidated.totalOperatingResult)}
            </p>
          </div>
          <div className="rounded-xl border border-surface-800 bg-surface-900 p-4">
            <p className="text-xs text-slate-400">Margem Consolidada</p>
            <p className="mt-1 text-xl font-semibold text-brand-400">
              {consolidated.consolidatedProfitMarginPercent.toFixed(2)}%
            </p>
          </div>
        </div>
      )}

      <div className="grid gap-6 lg:grid-cols-2">
        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (!name.trim()) return;
            createMutation.mutate({ name, type, description, currency: 'BRL' });
          }}
          className="space-y-4 rounded-xl border border-surface-800 bg-surface-900 p-5"
        >
          <h2 className="flex items-center gap-2 text-base font-medium text-white">
            <Plus size={18} className="text-brand-400" /> Novo Espaço
          </h2>
          <div className="grid gap-3 sm:grid-cols-2">
            <input
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="Ex.: Projeto SaaS"
              className="rounded-lg border border-surface-700 bg-surface-950 px-3 py-2 text-sm text-white outline-none focus:border-brand-500"
            />
            <select
              value={type}
              onChange={(e) => setType(e.target.value as SpaceType)}
              className="rounded-lg border border-surface-700 bg-surface-950 px-3 py-2 text-sm text-white outline-none focus:border-brand-500"
            >
              {Object.entries(TYPE_LABELS).map(([k, label]) => (
                <option key={k} value={k}>
                  {label}
                </option>
              ))}
            </select>
          </div>
          <input
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            placeholder="Descrição opcional"
            className="w-full rounded-lg border border-surface-700 bg-surface-950 px-3 py-2 text-sm text-white outline-none focus:border-brand-500"
          />
          <button
            type="submit"
            disabled={createMutation.isPending}
            className="rounded-lg bg-brand-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-brand-500 disabled:opacity-60"
          >
            {createMutation.isPending ? 'Criando...' : 'Criar Espaço'}
          </button>
        </form>

        <form
          onSubmit={(e) => {
            e.preventDefault();
            if (!srcId || !dstId || !amount) return;
            transferMutation.mutate({
              sourceSpaceId: Number(srcId),
              destinationSpaceId: Number(dstId),
              amount: Number(amount),
              transferDate: new Date().toISOString().slice(0, 10),
              description: txDesc || 'Aporte entre espaços',
            });
          }}
          className="space-y-4 rounded-xl border border-surface-800 bg-surface-900 p-5"
        >
          <h2 className="flex items-center gap-2 text-base font-medium text-white">
            <ArrowRightLeft size={18} className="text-brand-400" /> Transferir entre Espaços
          </h2>
          <div className="grid gap-3 sm:grid-cols-2">
            <select
              value={srcId}
              onChange={(e) => setSrcId(e.target.value)}
              className="rounded-lg border border-surface-700 bg-surface-950 px-3 py-2 text-sm text-white outline-none focus:border-brand-500"
            >
              <option value="">Origem...</option>
              {spaces.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.name}
                </option>
              ))}
            </select>
            <select
              value={dstId}
              onChange={(e) => setDstId(e.target.value)}
              className="rounded-lg border border-surface-700 bg-surface-950 px-3 py-2 text-sm text-white outline-none focus:border-brand-500"
            >
              <option value="">Destino...</option>
              {spaces.map((s) => (
                <option key={s.id} value={s.id}>
                  {s.name}
                </option>
              ))}
            </select>
          </div>
          <div className="grid gap-3 sm:grid-cols-2">
            <input
              type="number"
              step="0.01"
              value={amount}
              onChange={(e) => setAmount(e.target.value)}
              placeholder="Valor (R$)"
              className="rounded-lg border border-surface-700 bg-surface-950 px-3 py-2 text-sm text-white outline-none focus:border-brand-500"
            />
            <input
              value={txDesc}
              onChange={(e) => setTxDesc(e.target.value)}
              placeholder="Descrição"
              className="rounded-lg border border-surface-700 bg-surface-950 px-3 py-2 text-sm text-white outline-none focus:border-brand-500"
            />
          </div>
          <button
            type="submit"
            disabled={transferMutation.isPending}
            className="rounded-lg bg-emerald-600 px-4 py-2 text-sm font-medium text-white transition hover:bg-emerald-500 disabled:opacity-60"
          >
            {transferMutation.isPending ? 'Registrando...' : 'Registrar Aporte'}
          </button>
        </form>
      </div>

      <div className="rounded-xl border border-surface-800 bg-surface-900 p-5">
        <h2 className="mb-4 text-base font-medium text-white">Rentabilidade por Espaço</h2>
        <div className="overflow-x-auto">
          <table className="w-full text-left text-sm">
            <thead>
              <tr className="border-b border-surface-800 text-slate-400">
                <th className="py-2">Espaço</th>
                <th className="py-2">Tipo</th>
                <th className="py-2 text-right">Receitas</th>
                <th className="py-2 text-right">Despesas</th>
                <th className="py-2 text-right">Resultado</th>
                <th className="py-2 text-right">Margem</th>
                <th className="py-2 text-right">Ações</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-surface-800">
              {(consolidated?.spaces ?? []).map((sp) => {
                const entity = spaces.find((x) => x.id === sp.spaceId);
                return (
                  <tr key={sp.spaceId} className="text-slate-200">
                    <td className="py-3 font-medium text-white">{sp.spaceName}</td>
                    <td className="py-3 text-slate-400">{TYPE_LABELS[sp.spaceType]}</td>
                    <td className="py-3 text-right text-emerald-400">{formatBRL(sp.operationalIncome)}</td>
                    <td className="py-3 text-right text-rose-400">{formatBRL(sp.operationalExpense)}</td>
                    <td className="py-3 text-right font-medium">{formatBRL(sp.operatingResult)}</td>
                    <td className="py-3 text-right text-brand-400">{sp.profitMarginPercent.toFixed(2)}%</td>
                    <td className="py-3 text-right">
                      {!entity?.defaultSpace && (
                        <button
                          onClick={() => archiveMutation.mutate(sp.spaceId)}
                          className="rounded p-1.5 text-slate-400 hover:bg-surface-800 hover:text-rose-400"
                          title="Arquivar espaço"
                        >
                          <Trash2 size={15} />
                        </button>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      </div>

      {transfers.length > 0 && (
        <div className="rounded-xl border border-surface-800 bg-surface-900 p-5">
          <h2 className="mb-3 text-base font-medium text-white">Últimas Transferências entre Espaços</h2>
          <div className="space-y-2 text-sm">
            {transfers.map((t) => (
              <div
                key={t.id}
                className="flex items-center justify-between rounded-lg border border-surface-800 bg-surface-950/60 px-3 py-2"
              >
                <div>
                  <span className="text-white">{t.sourceSpaceName}</span>
                  <span className="mx-2 text-slate-500">→</span>
                  <span className="text-white">{t.destinationSpaceName}</span>
                  <p className="text-xs text-slate-400">{t.description}</p>
                </div>
                <div className="text-right">
                  <p className="font-medium text-emerald-400">{formatBRL(t.amount)}</p>
                  <p className="text-xs text-slate-500">{t.transferDate}</p>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
}
