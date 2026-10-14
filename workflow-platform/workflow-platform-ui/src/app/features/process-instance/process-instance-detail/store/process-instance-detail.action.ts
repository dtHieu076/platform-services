import { ApplicationError } from '../../../../core/http/http-error.util';
import { createActionGroup, emptyProps, props } from '@ngrx/store';
import { ProcessInstanceDetailResponse, ProcessInstanceResponse, ElementHistoryItem } from '../../models';
import { RealtimeIncidentEvent, RealtimeJobEvent, RealtimeVariableEvent } from '../types/process-instance-detail.state';

// ============================================================================
// PAYLOAD TYPES
// ============================================================================

// Tab trên màn hình chi tiết
export type ProcessInstanceDetailTab = 'story' | 'data' | 'problems';

// US-020 MR: payload của Summary API cho polling auto-refresh
export interface ProcessInstanceSummary {
  id: string;
  status: string;
  activeElementsCount: number;
  openIncidentsCount: number;
  endTime?: string;
}

export interface BpmnElementOption {
  elementId: string;
  elementName?: string | null;
  elementType: string;
}

// ============================================================================
// ACTIONS
// ============================================================================

export const ProcessInstanceDetailActions = createActionGroup({
  source: 'ProcessInstanceDetail',
  events: {
    // ------------------------------------------------------------------------
    // US-013: Load Detail
    // ------------------------------------------------------------------------
    'Load Detail': props<{
      id: string;
      includeVariables?: boolean;
      includeActiveElements?: boolean;
    }>(),
    'Load Detail Success': props<{ response: ProcessInstanceDetailResponse }>(),
    'Load Detail Failure': props<{ error: ApplicationError }>(),

    // US-013: Reload full detail sau khi action ghi thành công hoặc summary detect change
    'Refresh Detail': emptyProps(),

    // Retry sau khi load thất bại (nút "Thử lại" ở error banner)
    'Retry Load Detail': emptyProps(),

    // ------------------------------------------------------------------------
    // Tab navigation (US-013 MỚI: thêm tab Diagram BPMN)
    // ------------------------------------------------------------------------
    'Set Active Tab': props<{ tab: ProcessInstanceDetailTab }>(),

    // ------------------------------------------------------------------------
    // US-020 Mở rộng: Auto-refresh Summary Polling
    // ------------------------------------------------------------------------
    'Start Summary Polling': props<{ id: string; intervalMs: number }>(),
    'Stop Summary Polling': emptyProps(),

    'Poll Summary': props<{ id: string }>(),
    'Poll Summary Success': props<{ summary: ProcessInstanceSummary }>(),
    'Poll Summary Failure': props<{ error: ApplicationError }>(),

    // US-020/S1: chỉ trigger Refresh Detail khi status/counts thay đổi
    'Summary Detected Change': props<{ summary: ProcessInstanceSummary }>(),

    // US-020/S2: Page Visibility API — dừng poll khi tab ẩn
    'Tab Visibility Changed': props<{ hidden: boolean }>(),

    // ------------------------------------------------------------------------
    // US-019 Mở rộng: BPMN Diagram
    // ------------------------------------------------------------------------
    'Load BPMN': props<{ id: string }>(),
    'Load BPMN Success': props<{ xml: string }>(),
    'Load BPMN Failure': props<{ error: ApplicationError }>(),

    // US-019/S4: click element trên diagram → mở Move Token Modal
    'Select BPMN Element': props<{ elementId: string; elementName?: string }>(),

    // ------------------------------------------------------------------------
    // US-014: Suspend / Resume (KHÔNG cần confirm 2 bước theo BR-013)
    // ------------------------------------------------------------------------
    Suspend: props<{ id: string }>(),
    'Suspend Success': props<{ response: ProcessInstanceResponse }>(),
    'Suspend Failure': props<{ error: ApplicationError }>(),

    Resume: props<{ id: string }>(),
    'Resume Success': props<{ response: ProcessInstanceResponse }>(),
    'Resume Failure': props<{ error: ApplicationError }>(),

    'Reset Suspend Resume Action': emptyProps(),

    // ------------------------------------------------------------------------
    // US-015: Terminate (Modal riêng, confirm 2 bước + gõ lại instanceId)
    // ------------------------------------------------------------------------
    'Open Terminate Modal': emptyProps(),
    'Close Terminate Modal': emptyProps(),

    // US-015/S5 MỚI: bắt buộc confirmedInstanceId khớp instance.id
    Terminate: props<{
      id: string;
      reason: string;
      notifyActiveWorkers?: boolean;
      confirmedInstanceId: string;
    }>(),
    'Terminate Success': props<{ response: ProcessInstanceResponse }>(),
    'Terminate Failure': props<{ error: ApplicationError }>(),

    'Reset Terminate Action': emptyProps(),

    // ------------------------------------------------------------------------
    // US-017: Update Variable (RỦI RO CAO — confirm + reason + gõ lại instanceId)
    // ------------------------------------------------------------------------
    'Open Update Variable Modal': props<{
      variableName?: string;
      scopeElementInstanceKey?: number;
      variableType?: string; // US-017/S6 MỚI: kèm để BE validate kiểu
    }>(),
    'Close Update Variable Modal': emptyProps(),

    'Update Variable': props<{
      id: string;
      variableName: string;
      newValue: any;
      scopeElementInstanceKey?: number;
      reason: string;
      confirm: boolean;
      confirmedInstanceId: string;
      variableType?: string;
    }>(),
    'Update Variable Success': props<{ response: { [key: string]: any } }>(),
    'Update Variable Failure': props<{ error: ApplicationError }>(),

    'Reset Update Variable Action': emptyProps(),

    // ------------------------------------------------------------------------
    // US-018: Move Token (RỦI RO CAO NHẤT — confirm + reason + gõ lại instanceId)
    // ------------------------------------------------------------------------
    'Open Move Token Modal': props<{
      fromElementInstanceKey: number;
      fromElementId: string;
      toElementId?: string; // prefill khi click từ tab Diagram BPMN
    }>(),
    'Close Move Token Modal': emptyProps(),

    // US-018/S2 MỚI: load danh sách element hợp lệ từ BPMN để render dropdown
    'Load Movable Target Elements': props<{ id: string }>(),
    'Load Movable Target Elements Success': props<{ elements: BpmnElementOption[] }>(),
    'Load Movable Target Elements Failure': props<{ error: ApplicationError }>(),

    'Move Token': props<{
      id: string;
      fromElementInstanceKey: number;
      fromElementId: string;
      toElementId: string;
      cancelCurrentToken?: boolean;
      reason: string;
      confirm: boolean;
      confirmedInstanceId: string;
    }>(),
    'Move Token Success': props<{ response: { [key: string]: any } }>(),
    'Move Token Failure': props<{ error: ApplicationError }>(),

    'Reset Move Token Action': emptyProps(),

    // ------------------------------------------------------------------------
    // Element history cho Inspector
    // ------------------------------------------------------------------------
    'Load Element History': props<{ instanceId: string }>(),
    'Load Element History Success': props<{ elements: ElementHistoryItem[] }>(),
    'Load Element History Failure': props<{ error: ApplicationError }>(),

    // ------------------------------------------------------------------------
    // Chọn/bỏ chọn node trên sơ đồ
    // ------------------------------------------------------------------------
    'Select Diagram Element': props<{ elementId: string | null }>(),

    //  Realtime WS events
    'Realtime Connection Changed': props<{ connected: boolean }>(),

    'Realtime Element Activated': props<{
      instanceId: string;
      elementId: string;
      elementName: string | null;
      elementType: string | null;
      elementInstanceKey: number | null;
    }>(),

    'Realtime Element Completed': props<{
      instanceId: string;
      elementId: string;
      elementName: string | null;
      elementType: string | null;
      elementInstanceKey: number | null;
      state: 'completed' | 'terminated';
    }>(),

    'Realtime Job Completed': props<{
      instanceId: string;
      event: RealtimeJobEvent;
    }>(),

    'Realtime Variable Updated': props<{
      instanceId: string;
      event: RealtimeVariableEvent;
    }>(),

    'Realtime Incident Opened': props<{
      instanceId: string;
      event: RealtimeIncidentEvent;
    }>(),

    'Realtime Reset': emptyProps(),
    'Realtime Clear Flash': props<{ elementId: string }>(),

    // ------------------------------------------------------------------------
    // Reset state
    // ------------------------------------------------------------------------
    Reset: emptyProps(),
  },
});
