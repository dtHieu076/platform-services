import { ApplicationError } from '../../../../core/http/http-error.util';
﻿import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { ProcessInstanceHistoryResponse } from '../../models';
import {Pagination} from '../../../../share/contracts/http';

// ============================================================================
// PAYLOAD TYPES
// ============================================================================

// US-016/S2: filter chip trên timeline
export type ProcessInstanceHistoryFilter =
  | 'all'
  | 'elements'
  | 'variables'
  | 'incidents'
  | 'admin';

// Section identifier dùng chung cho pagination API (US-016/S3 MỚI)
export type ProcessInstanceHistorySection =
  | 'elements'
  | 'variables'
  | 'incidents'
  | 'admin';

// Kiểu item cho từng section (re-export từ HistoryResponse cho tiện dùng)
export type ElementHistoryItem = NonNullable<
  ProcessInstanceHistoryResponse['elementHistory']
>[number];
export type VariableHistoryItem = NonNullable<
  ProcessInstanceHistoryResponse['variableHistory']
>[number];
export type IncidentHistoryItem = NonNullable<
  ProcessInstanceHistoryResponse['incidentHistory']
>[number];
export type AdminActionItem = NonNullable<
  ProcessInstanceHistoryResponse['adminActions']
>[number];

// US-016/S4 MỚI: item token move được merge vào Admin Actions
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

// ============================================================================
// ACTIONS
// ============================================================================

export const ProcessInstanceHistoryActions = createActionGroup({
  source: 'ProcessInstanceHistory',
  events: {
    // ------------------------------------------------------------------------
    // US-016: Load metadata + counts tổng
    // ------------------------------------------------------------------------
    'Load History': props<{ id: string }>(),
    'Load History Success': props<{ response: ProcessInstanceHistoryResponse }>(),
    'Load History Failure': props<{ error: ApplicationError }>(),

    // ------------------------------------------------------------------------
    // US-016/S3 MỚI: Load từng section với pagination server-side
    // ------------------------------------------------------------------------
    'Load Element History': props<{
      id: string;
      page: number;
      pageSize: number;
      sortBy?: string;
      sortDir?: 'asc' | 'desc';
    }>(),
    'Load Element History Success': props<{
      items: ElementHistoryItem[];
      pagination: Pagination;
    }>(),
    'Load Element History Failure': props<{ error: ApplicationError }>(),

    'Load Variable History': props<{
      id: string;
      page: number;
      pageSize: number;
      sortBy?: string;
      sortDir?: 'asc' | 'desc';
    }>(),
    'Load Variable History Success': props<{
      items: VariableHistoryItem[];
      pagination: Pagination;
    }>(),
    'Load Variable History Failure': props<{ error: ApplicationError }>(),

    'Load Incident History': props<{
      id: string;
      page: number;
      pageSize: number;
      sortBy?: string;
      sortDir?: 'asc' | 'desc';
    }>(),
    'Load Incident History Success': props<{
      items: IncidentHistoryItem[];
      pagination: Pagination;
    }>(),
    'Load Incident History Failure': props<{ error: ApplicationError }>(),

    'Load Admin Actions': props<{
      id: string;
      page: number;
      pageSize: number;
      sortBy?: string;
      sortDir?: 'asc' | 'desc';
    }>(),
    'Load Admin Actions Success': props<{
      items: AdminActionItem[];
      pagination: Pagination;
    }>(),
    'Load Admin Actions Failure': props<{ error: ApplicationError }>(),

    // ------------------------------------------------------------------------
    // US-016/S4 MỚI: Load token moves (merge vào Admin Actions)
    // ------------------------------------------------------------------------
    'Load Token Moves': props<{ id: string }>(),
    'Load Token Moves Success': props<{ items: TokenMoveItem[] }>(),
    'Load Token Moves Failure': props<{ error: ApplicationError }>(),

    // ------------------------------------------------------------------------
    // UI navigation
    // ------------------------------------------------------------------------
    'Set Active Filter': props<{ filter: ProcessInstanceHistoryFilter }>(),

    // Nút "Tải thêm" hoặc infinite scroll cho từng section
    'Load More Section': props<{ section: ProcessInstanceHistorySection }>(),

    // Chuyển trang phân trang server-side cho từng section
    'Change Section Page': props<{
      section: ProcessInstanceHistorySection;
      page: number;
    }>(),

    // ------------------------------------------------------------------------
    // Reset state
    // ------------------------------------------------------------------------
    'Reset': emptyProps(),
  },
});
