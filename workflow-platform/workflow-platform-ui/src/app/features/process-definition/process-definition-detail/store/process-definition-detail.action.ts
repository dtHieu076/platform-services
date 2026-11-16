import { ApplicationError } from '../../../../core/http/http-error.util';
import { createActionGroup, emptyProps, props } from '@ngrx/store';
import {
  ProcessDefinitionDetailResponse,
  ProcessDefinitionResponse,
  VersionDiffResponse,
  SuspendProcessDefinitionRequest,
  ArchiveProcessDefinitionRequest,
  ChangeOwnerRequest,
  MigrateProcessDefinitionRequest,
  UpdateMetadataRequest,
  UnarchiveProcessDefinitionRequest,
  ReferencedTopicResponse,
  BpmnReview,
  BpmnFinding,
} from '../../models';
import { BackgroundJobResponse } from '../../../background-job/public-api';

export const ProcessDefinitionDetailActions = createActionGroup({
  source: 'ProcessDefinitionDetail',
  events: {
    // --- Load Chi tiết Quy trình (US-003) ----
    'Load Detail': props<{ id: string }>(),
    'Load Detail Success': props<{ response: ProcessDefinitionDetailResponse }>(),
    'Load Detail Failure': props<{ error: ApplicationError }>(),
    'Refresh Detail': emptyProps(),

    // --- Tải nội dung BPMN XML theo Version Number ---
    'Load Version Xml': props<{ id: string; versionNumber: number }>(),
    'Load Version Xml Success': props<{ versionNumber: number; bpmnXml: string }>(),
    'Load Version Xml Failure': props<{ error: ApplicationError }>(),
    'Clear Version Xml': emptyProps(),

    // --- Phân tích ảnh hưởng Topic (US-E1-013) ---
    'Load Referenced Topics': props<{ id: string }>(),
    'Load Referenced Topics Success': props<{ response: ReferencedTopicResponse[] }>(),
    'Load Referenced Topics Failure': props<{ error: ApplicationError }>(),

    // --- Tạm ngưng hoạt động (US-005) ---
    Suspend: props<{ id: string; request: SuspendProcessDefinitionRequest }>(),
    'Suspend Success': props<{ response: ProcessDefinitionResponse }>(),
    'Suspend Failure': props<{ error: ApplicationError }>(),

    // --- Tái kích hoạt hoạt động (US-E1-012) ---
    Activate: props<{ id: string }>(),
    'Activate Success': props<{ response: ProcessDefinitionResponse }>(),
    'Activate Failure': props<{ error: ApplicationError }>(),

    // --- Lưu trữ (US-007) ---
    Archive: props<{ id: string; request: ArchiveProcessDefinitionRequest }>(),
    'Archive Success': props<{ response: ProcessDefinitionResponse }>(),
    'Archive Failure': props<{ error: ApplicationError }>(),

    // --- Khôi phục giải cứu (US-E1-014) ---
    Unarchive: props<{ id: string; request: UnarchiveProcessDefinitionRequest }>(),
    'Unarchive Success': props<{ response: ProcessDefinitionResponse }>(),
    'Unarchive Failure': props<{ error: ApplicationError }>(),

    // --- Bàn giao Đội ngũ sở hữu (US-008) ---
    'Change Owner': props<{ id: string; request: ChangeOwnerRequest }>(),
    'Change Owner Success': props<{ response: ProcessDefinitionResponse }>(),
    'Change Owner Failure': props<{ error: ApplicationError }>(),

    // --- So sánh cấu trúc Diff (US-006) ---
    'Load Diff': props<{ id: string; fromVersion: number; toVersion: number }>(),
    'Load Diff Success': props<{ response: VersionDiffResponse }>(),
    'Load Diff Failure': props<{ error: ApplicationError }>(),
    'Reset Diff': emptyProps(),

    // --- Di trú thực thể instances (US-E1-011) ---
    'Migrate Instances': props<{ id: string; request: MigrateProcessDefinitionRequest }>(),
    'Migrate Instances Success': props<{ response: BackgroundJobResponse }>(),
    'Migrate Instances Failure': props<{ error: ApplicationError }>(),
    'Reset Migration': emptyProps(),

    // --- Sửa Metadata & Tags (US-010) ---
    'Update Metadata': props<{ id: string; request: UpdateMetadataRequest }>(),
    'Update Metadata Success': props<{ response: ProcessDefinitionResponse }>(),
    'Update Metadata Failure': props<{ error: ApplicationError }>(),

    // --- BPMN Design Review ---
    'Load Review': props<{ id: string; versionNumber: number }>(),
    'Load Review Success': props<{ versionNumber: number; review: BpmnReview | null }>(),
    'Load Review Failure': props<{ error: ApplicationError }>(),

    'Trigger Review': props<{ id: string; versionNumber: number }>(),
    'Trigger Review Success': props<{ versionNumber: number; review: BpmnReview }>(),
    'Trigger Review Failure': props<{ error: ApplicationError }>(),

    'Accept Finding': props<{ findingId: string; versionNumber: number; note?: string }>(),
    'Accept Finding Success': props<{ finding: BpmnFinding; versionNumber: number }>(),
    'Accept Finding Failure': props<{ error: ApplicationError }>(),

    'Dismiss Finding': props<{ findingId: string; versionNumber: number; note?: string }>(),
    'Dismiss Finding Success': props<{ finding: BpmnFinding; versionNumber: number }>(),
    'Dismiss Finding Failure': props<{ error: ApplicationError }>(),

    'Reset Review': emptyProps(),

    'Load Performance Insights': props<{ processKey: string }>(),
    'Load Performance Insights Success': props<{
      items: import('../../../selfhealing/models').PerformanceInsightListItem[];
    }>(),
    'Load Performance Insights Failure': props<{ error: ApplicationError }>(),

    // --- Dọn dẹp lỗi và reset state ---
    'Clear Action Error': emptyProps(),
    'Clear Load Error': emptyProps(),
    Reset: emptyProps(),
  },
});
