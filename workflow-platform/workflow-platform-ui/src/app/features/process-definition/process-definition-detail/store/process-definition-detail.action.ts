import { createActionGroup, emptyProps, props } from '@ngrx/store';
import {
  ProcessDefinitionDetailResponse,
  ProcessDefinitionResponse,
  VersionDiffResponse,
  BackgroundJobResponse,
  SuspendProcessDefinitionRequest,
  ArchiveProcessDefinitionRequest,
  ChangeOwnerRequest,
  MigrateProcessDefinitionRequest,
  UpdateMetadataRequest,
  UnarchiveProcessDefinitionRequest,
  ReferencedTopicResponse,
} from '../../../../core/api';

export const ProcessDefinitionDetailActions = createActionGroup({
  source: 'ProcessDefinitionDetail',
  events: {
    // --- Load Chi tiết Quy trình (US-003) ---
    'Load Detail': props<{ id: string; includeBpmn?: boolean; includeVersions?: boolean }>(),
    'Load Detail Success': props<{ response: ProcessDefinitionDetailResponse }>(),
    'Load Detail Failure': props<{ error: any }>(),
    'Refresh Detail': emptyProps(),

    // --- Tải nội dung BPMN XML theo Version Number ---
    'Load Version Xml': props<{ id: string; versionNumber: number }>(),
    'Load Version Xml Success': props<{ versionNumber: number; bpmnXml: string }>(),
    'Load Version Xml Failure': props<{ error: any }>(),
    'Clear Version Xml': emptyProps(),

    // --- Phân tích ảnh hưởng Topic (US-E1-013) ---
    'Load Referenced Topics': props<{ id: string }>(),
    'Load Referenced Topics Success': props<{ response: ReferencedTopicResponse[] }>(),
    'Load Referenced Topics Failure': props<{ error: any }>(),

    // --- Tạm ngưng hoạt động (US-005) ---
    'Suspend': props<{ id: string; request: SuspendProcessDefinitionRequest }>(),
    'Suspend Success': props<{ response: ProcessDefinitionResponse }>(),
    'Suspend Failure': props<{ error: any }>(),

    // --- Tái kích hoạt hoạt động (US-E1-012) ---
    'Activate': props<{ id: string }>(),
    'Activate Success': props<{ response: ProcessDefinitionResponse }>(),
    'Activate Failure': props<{ error: any }>(),

    // --- Lưu trữ (US-007) ---
    'Archive': props<{ id: string; request: ArchiveProcessDefinitionRequest }>(),
    'Archive Success': props<{ response: ProcessDefinitionResponse }>(),
    'Archive Failure': props<{ error: any }>(),

    // --- Khôi phục giải cứu (US-E1-014) ---
    'Unarchive': props<{ id: string; request: UnarchiveProcessDefinitionRequest }>(),
    'Unarchive Success': props<{ response: ProcessDefinitionResponse }>(),
    'Unarchive Failure': props<{ error: any }>(),

    // --- Bàn giao Đội ngũ sở hữu (US-008) ---
    'Change Owner': props<{ id: string; request: ChangeOwnerRequest }>(),
    'Change Owner Success': props<{ response: ProcessDefinitionResponse }>(),
    'Change Owner Failure': props<{ error: any }>(),

    // --- So sánh cấu trúc Diff (US-006) ---
    'Load Diff': props<{ id: string; fromVersion: number; toVersion: number }>(),
    'Load Diff Success': props<{ response: VersionDiffResponse }>(),
    'Load Diff Failure': props<{ error: any }>(),
    'Reset Diff': emptyProps(),

    // --- Di trú thực thể instances (US-E1-011) ---
    'Migrate Instances': props<{ id: string; request: MigrateProcessDefinitionRequest }>(),
    'Migrate Instances Success': props<{ response: BackgroundJobResponse }>(),
    'Migrate Instances Failure': props<{ error: any }>(),
    'Reset Migration': emptyProps(),

    // --- Sửa Metadata & Tags (US-010) ---
    'Update Metadata': props<{ id: string; request: UpdateMetadataRequest }>(),
    'Update Metadata Success': props<{ response: ProcessDefinitionResponse }>(),
    'Update Metadata Failure': props<{ error: any }>(),

    // --- Dọn dẹp lỗi và reset state ---
    'Clear Action Error': emptyProps(),
    'Clear Load Error': emptyProps(),
    'Reset': emptyProps(),
  },
});