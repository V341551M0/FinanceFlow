import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { BookOpen, RotateCcw } from 'lucide-react';
import { ledgerApi } from '@/api/ledger';

const formatBRL = (v: number) =>
  new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(v || 0);

export default function LedgerPage() {
  const qc = useQueryClient();

  const { data: accounts = [] } = useQuery({
    queryKey: ['ledger-accounts'],
    queryFn: ledgerApi.listAccounts,
  });

  const { data: entries = [] } = useQuery({
    queryKey: ['ledger-entries'],
    queryFn: ledgerApi.listEntries,
  });

  const reverseMutation = useMutation({
    mutationFn: (id: number) => ledgerApi.reverseEntry(id, 'Estorno manual via interface'),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ['ledger-accounts'] });
      qc.invalidateQueries({ queryKey: ['ledger-entries'] });
    },
  });

  return (
    <div className="space-y-6">
      <div>
        <h1 className="flex items-center gap-2 text-2xl font-semibold text-white">
          <BookOpen className="text-brand-400" size={24} />
          Livro-Razão (Double-Entry)
        </h1>
        <p className="text-sm text-slate-400">
          Plano de contas contábil e lançamentos em partidas dobradas com suporte a estorno auditável.
        </p>
      </div>

      <div className="grid gap-4 md:grid-cols-2 lg:grid-cols-3">
        {accounts.map((acc) => (
          <div key={acc.id} className="rounded-xl border border-surface-800 bg-surface-900 p-4">
            <div className="flex items-center justify-between">
              <span className="text-xs font-mono text-slate-400">{acc.code}</span>
              <span className="rounded bg-surface-800 px-2 py-0.5 text-[11px] text-slate-300">
                {acc.accountClass}
              </span>
            </div>
            <p className="mt-2 font-medium text-white">{acc.name}</p>
            <p className="mt-1 text-lg font-semibold text-brand-400">{formatBRL(acc.balance)}</p>
          </div>
        ))}
      </div>

      <div className="rounded-xl border border-surface-800 bg-surface-900 p-5">
        <h2 className="mb-4 text-base font-medium text-white">Lançamentos Recentes</h2>
        <div className="space-y-3">
          {entries.length === 0 ? (
            <p className="text-sm text-slate-400">Nenhum lançamento contábil encontrado.</p>
          ) : (
            entries.map((entry) => (
              <div
                key={entry.id}
                className="rounded-lg border border-surface-800 bg-surface-950/50 p-4"
              >
                <div className="flex items-center justify-between gap-2">
                  <div>
                    <p className="font-medium text-white">{entry.description}</p>
                    <p className="text-xs text-slate-400">
                      {entry.entryDate} • {entry.referenceType ?? 'MANUAL'} • {entry.status}
                    </p>
                  </div>
                  {entry.status === 'POSTED' && (
                    <button
                      onClick={() => reverseMutation.mutate(entry.id)}
                      disabled={reverseMutation.isPending}
                      className="flex items-center gap-1 rounded-lg border border-surface-700 px-2.5 py-1 text-xs text-slate-300 hover:bg-surface-800"
                    >
                      <RotateCcw size={13} /> Estornar
                    </button>
                  )}
                </div>
                <div className="mt-3 space-y-1 text-xs">
                  {(entry.lines ?? []).map((line, i) => (
                    <div key={i} className="flex items-center justify-between text-slate-300">
                      <span>
                        <span
                          className={`mr-2 inline-block w-14 font-mono ${
                            line.side === 'DEBIT' ? 'text-rose-400' : 'text-emerald-400'
                          }`}
                        >
                          {line.side}
                        </span>
                        {line.accountName} ({line.accountCode})
                      </span>
                      <span className="font-mono">{formatBRL(line.amount)}</span>
                    </div>
                  ))}
                </div>
              </div>
            ))
          )}
        </div>
      </div>
    </div>
  );
}
