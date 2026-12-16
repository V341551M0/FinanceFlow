import { http } from './http';

export interface LedgerAccountSummary {
  id: number;
  code: string;
  name: string;
  accountClass: string;
  currency: string;
  balance: number;
}

export interface LedgerEntryLine {
  accountId: number;
  accountCode: string;
  accountName: string;
  side: 'DEBIT' | 'CREDIT';
  amount: number;
  memo: string | null;
}

export interface LedgerEntryResponse {
  id: number;
  entryDate: string;
  description: string;
  referenceType: string | null;
  status: string;
  lines: LedgerEntryLine[];
}

export const ledgerApi = {
  listAccounts: () =>
    http.get<LedgerAccountSummary[]>('/ledger/accounts').then((r) => r.data),
  listEntries: () =>
    http.get<LedgerEntryResponse[]>('/ledger/entries').then((r) => r.data),
  reverseEntry: (id: number, reason: string) =>
    http.post(`/ledger/entries/${id}/reverse`, { reason }).then((r) => r.data),
};
