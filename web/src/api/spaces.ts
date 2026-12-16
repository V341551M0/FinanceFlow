import { http } from './http';

export type SpaceType =
  | 'PERSONAL'
  | 'SOFTWARE_PROJECT'
  | 'FREELANCE'
  | 'ONLINE_STORE'
  | 'BUSINESS';

export interface SpaceResponse {
  id: number;
  name: string;
  slug: string;
  type: SpaceType;
  description: string | null;
  currency: string;
  color: string | null;
  icon: string | null;
  defaultSpace: boolean;
  active: boolean;
  defaultAccountId: number | null;
}

export interface CreateSpaceRequest {
  name: string;
  type: SpaceType;
  description?: string;
  currency?: string;
  color?: string;
  icon?: string;
  defaultAccountId?: number | null;
}

export interface SpaceReportResponse {
  spaceId: number;
  spaceName: string;
  spaceType: SpaceType;
  currency: string;
  from: string;
  to: string;
  operationalIncome: number;
  operationalExpense: number;
  operatingResult: number;
  profitMarginPercent: number;
  transfersIn: number;
  transfersOut: number;
  netSpaceCashFlow: number;
  transactionCount: number;
  linkedAccountsCount: number;
  activeGoalsCount: number;
}

export interface ConsolidatedSpacesReportResponse {
  from: string;
  to: string;
  totalOperationalIncome: number;
  totalOperationalExpense: number;
  totalOperatingResult: number;
  consolidatedProfitMarginPercent: number;
  netInterSpaceTransfers: number;
  spaces: SpaceReportResponse[];
}

export interface CreateSpaceTransferRequest {
  sourceSpaceId: number;
  destinationSpaceId: number;
  amount: number;
  transferDate: string;
  description: string;
}

export interface SpaceTransferResponse {
  id: number;
  sourceSpaceId: number;
  sourceSpaceName: string;
  destinationSpaceId: number;
  destinationSpaceName: string;
  amount: number;
  currency: string;
  transferDate: string;
  description: string;
  journalEntryId: number | null;
}

export const spacesApi = {
  list: () => http.get<SpaceResponse[]>('/spaces').then((r) => r.data),
  create: (payload: CreateSpaceRequest) =>
    http.post<SpaceResponse>('/spaces', payload).then((r) => r.data),
  archive: (id: number) => http.delete(`/spaces/${id}`),
  consolidatedReport: (from?: string, to?: string) =>
    http
      .get<ConsolidatedSpacesReportResponse>('/spaces/report/consolidated', {
        params: { from, to },
      })
      .then((r) => r.data),
  listTransfers: () =>
    http.get<SpaceTransferResponse[]>('/spaces/transfers').then((r) => r.data),
  transfer: (payload: CreateSpaceTransferRequest) =>
    http.post<SpaceTransferResponse>('/spaces/transfers', payload).then((r) => r.data),
};
