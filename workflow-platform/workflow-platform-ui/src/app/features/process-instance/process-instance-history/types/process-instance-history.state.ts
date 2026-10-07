// features/process-instance/process-instance-history/types/process-instance-history.state.ts

import { ApplicationError } from '../../../../core/http/http-error.util';
import { Pagination } from '../../../../share/contracts/http';
import { OperationStatus } from '../../../../share/state/operation-status';

import {
  AdminActionItem,
  ElementHistoryItem,
  IncidentHistoryItem,
  ProcessInstanceHistoryResponse,
  VariableHistoryItem,
} from '../../models';

import { ProcessInstanceHistoryFilter } from '../store/process-instance-history.action';

/**
 * US-016/S4: item token move được merge vào Admin Actions trên UI.
 * BE trả về từ endpoint /history/token-moves.
 */
export interface TokenMoveItem {
  id: string;
  fromElementId: string;
  fromElementName?: string;
  toElementId: string;
  toElementName?: string;
  moveReason: string;
  movedByName?: string;
  movedAt: string;
}

/** US-016: Metadata chung của instance (processKey, businessKey, status, ...). */
export interface HistoryMetaState {
  status: OperationStatus;
  data: ProcessInstanceHistoryResponse | null;
  error: ApplicationError | null;
}

/**
 * US-016/S3: State của một khu vực lịch sử có phân trang độc lập.
 * Dùng chung cho Element / Variable / Incident / Admin Actions.
 */
export interface HistorySectionState<T> {
  status: OperationStatus;
  items: T[];
  pagination: Pagination | null;
  error: ApplicationError | null;

  /**
   * Cờ nội bộ phân biệt "load more" (append) và "change page" (replace).
   * Chỉ được set true bởi action loadMoreSection.
   */
  loadingMore: boolean;
}

/** Token moves không phân trang (theo spec US-016/S4). */
export interface TokenMovesSectionState {
  status: OperationStatus;
  items: TokenMoveItem[];
  error: ApplicationError | null;
}

export interface ProcessInstanceHistoryState {
  /** Instance ID đang xem — dùng bởi effect khi paginate. */
  instanceId: string | null;

  /** Kích thước trang server-side (mặc định 20). */
  pageSize: number;

  /** US-016/S2: filter chip đang chọn trên timeline. */
  activeFilter: ProcessInstanceHistoryFilter;

  meta: HistoryMetaState;
  elements: HistorySectionState<ElementHistoryItem>;
  variables: HistorySectionState<VariableHistoryItem>;
  incidents: HistorySectionState<IncidentHistoryItem>;
  adminActions: HistorySectionState<AdminActionItem>;
  tokenMoves: TokenMovesSectionState;
}

const emptySection = <T>(): HistorySectionState<T> => ({
  status: 'idle',
  items: [],
  pagination: null,
  error: null,
  loadingMore: false,
});

export const initialProcessInstanceHistoryState: ProcessInstanceHistoryState = {
  instanceId: null,
  pageSize: 20,
  activeFilter: 'all',
  meta: {
    status: 'idle',
    data: null,
    error: null,
  },
  elements: emptySection<ElementHistoryItem>(),
  variables: emptySection<VariableHistoryItem>(),
  incidents: emptySection<IncidentHistoryItem>(),
  adminActions: emptySection<AdminActionItem>(),
  tokenMoves: {
    status: 'idle',
    items: [],
    error: null,
  },
};
