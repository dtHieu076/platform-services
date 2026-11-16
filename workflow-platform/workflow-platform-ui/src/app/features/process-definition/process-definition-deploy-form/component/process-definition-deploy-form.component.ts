import { CommonModule } from '@angular/common';
import {
  CUSTOM_ELEMENTS_SCHEMA,
  Component,
  ElementRef,
  Inject,
  OnInit,
  ViewChild,
  computed,
  effect,
  inject,
  signal,
} from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';
import { SharedCacheService } from '../../../../core/cache/shared-cache.service';
import { EnvContextService } from '../../../../core/context/env-context.service';
import {
  AssignableServiceOption,
  AssignableWebhookOption,
  BpmnFinding,
  BpmnServiceTaskResponse,
  DeployProcessDefinitionRequest,
  FullPatchAppliedFix,
  FullPatchPendingFix,
  FullPatchResponse,
  TopicServiceAssignmentRequest,
  WebhookAssignment,
} from '../../models';

import { ProcessDefinitionService } from '../../services/process-definition.service';
import { PdBpmnViewerPanelComponent } from '../../share/ui/pd-bpmn-viewer-panel/pd-bpmn-viewer-panel.component';
import { PdFormFieldComponent } from '../../share/ui/pd-form-field/pd-form-field.component';
import { PdPageHeaderComponent } from '../../share/ui/pd-page-header/pd-page-header.component';
import { PdStateCardComponent } from '../../share/ui/pd-state-card/pd-state-card.component';
import { PdTeamSelectComponent } from '../../share/ui/pd-team-select/pd-team-select.component';
import {
  ProcessDefinitionDeployFormActions,
  VersionMigrationPolicy,
} from '../store/process-definition-deploy-form.action';
import { selectProcessDefinitionDeployFormState } from '../store/process-definition-deploy-form.reducer';
import { DetectedMessageEvent, DetectedTopic } from '../types/process-definition-deploy-form.interface';
import { ToastService } from '../../../../share/ui/toast/toast.service';

@Component({
  selector: 'app-process-definition-deploy-form',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    TranslatePipe,
    PdPageHeaderComponent,
    PdStateCardComponent,
    PdFormFieldComponent,
    PdTeamSelectComponent,
    PdBpmnViewerPanelComponent,
    RouterLink,
  ],
  schemas: [CUSTOM_ELEMENTS_SCHEMA],
  templateUrl: './process-definition-deploy-form.component.html',
  styleUrl: './process-definition-deploy-form.component.scss',
})
export class ProcessDefinitionDeployFormComponent implements OnInit {
  private readonly store = inject(Store);
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  protected readonly cache = inject(SharedCacheService);
  private readonly toast = inject(ToastService);

  private readonly processDefinitionApi = inject(ProcessDefinitionService);
  private readonly env = inject(EnvContextService);

  private readonly state = this.store.selectSignal(selectProcessDefinitionDeployFormState);

  protected readonly deployForm: FormGroup;
  @ViewChild('codeEditor') codeEditor!: ElementRef<HTMLTextAreaElement>;

  protected selectedFile: File | null = null;

  protected readonly isDragOver = signal(false);
  protected readonly forProcessId = signal<string | null>(null);
  protected readonly fileContentXml = signal('');

  protected readonly deployStatus = computed(() => this.state()?.deployStatus ?? 'idle');
  protected readonly deployResult = computed(() => this.state()?.deployResult ?? null);
  protected readonly validateStatus = computed(() => this.state()?.validateStatus ?? 'idle');
  protected readonly validateResult = computed(() => this.state()?.validateResult ?? null);
  protected readonly parentProcess = computed(() => this.state()?.parentProcess ?? null);

  protected readonly migrationPolicy = computed(() => this.state()?.migrationPolicy ?? 'KEEP_OLD');

  protected readonly preflightResult = computed(() => this.state()?.preflightResult ?? null);
  protected readonly preflightStatus = computed(() => this.state()?.preflightStatus ?? 'idle');

  protected readonly assignableServicesStatus = computed(() => this.state()?.assignableServicesStatus ?? 'idle');
  protected readonly assignableServices = computed(() => this.state()?.assignableServices ?? []);
  protected readonly assignableServicesError = computed(() => this.state()?.assignableServicesError ?? null);

  protected readonly topicAssignments = computed(() => this.state()?.topicAssignments ?? {});

  protected readonly isNewVersionMode = computed(() => this.forProcessId() !== null);

  protected readonly agentFindings = computed(() => this.state()?.agentFindings ?? []);
  protected readonly agentFindingsSummary = computed(() => this.state()?.agentFindingsSummary ?? null);
  protected readonly agentFindingsStatus = computed(() => this.state()?.agentFindingsStatus ?? 'idle');

  protected readonly deployFailureReview = computed(() => this.state()?.deployFailureReview ?? null);
  protected readonly deployFailureReviewStatus = computed(() => this.state()?.deployFailureReviewStatus ?? 'idle');
  protected readonly deployFailureReviewError = computed(() => this.state()?.deployFailureReviewError ?? null);

  protected readonly pendingFindingIds = computed(() => new Set<string>());

  // Khai báo thêm ở đầu class cho Full Patch Modal
  protected readonly showFullPatchModal = signal(false);
  protected readonly fullPatchData = signal<FullPatchResponse | null>(null);
  protected readonly editableXml = signal<string>('');

  // 1. Kiểm tra xem còn chữ TODO nào trong file không (dùng biến fileContentXml để chắc chắn file đã apply)
  protected readonly hasUnresolvedTodos = computed(() => {
    const xml = this.fileContentXml();
    return xml.includes('TODO:') || xml.includes('TODO ');
  });

  protected readonly highlightedXml = computed(() => {
    let xml = this.editableXml();
    if (!xml) return '';

    let escaped = xml.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');

    // Match cả TODO[FINDING:...] (format mới) và HƯỚNG DẪN SỬA (legacy)
    escaped = escaped.replace(
      /(&lt;!--\s*(TODO\[FINDING:[^\]]+\]|💡 HƯỚNG DẪN SỬA):.*?--&gt;)/g,
      '<span class="todo-highlight">$1</span>',
    );

    return escaped;
  });

  protected findFindingByTitle(title: string): BpmnFinding | undefined {
    return this.agentFindings().find((f) => f.title === title);
  }

  protected readonly appliedFindingIds = signal<Set<string>>(new Set());

  protected readonly pendingFixes = computed<FullPatchPendingFix[]>(() => this.fullPatchData()?.pendingFixes ?? []);
  protected readonly appliedFixesList = computed<FullPatchAppliedFix[]>(() => this.fullPatchData()?.appliedFixes ?? []);

  protected readonly unresolvedPendingFixes = computed(() =>
    this.pendingFixes().filter((f) => !this.appliedFindingIds().has(f.findingId)),
  );

  protected readonly totalAppliedCount = computed(() => this.appliedFixesList().length + this.appliedFindingIds().size);
  protected applyQuickFix(fix: FullPatchPendingFix): void {
    if (this.appliedFindingIds().has(fix.findingId)) {
      return;
    }

    this.processDefinitionApi
      .processDefinitionPreviewPatch(this.env.current(), fix.findingId, this.editableXml())
      .subscribe({
        next: (res: any) => {
          const patch = res.data;
          if (!patch?.success || !patch.newBpmnXml) {
            this.toast.error(patch?.error || 'Không thể tạo bản vá');
            return;
          }

          this.editableXml.set(patch.newBpmnXml);
          this.appliedFindingIds.update((s) => new Set([...s, fix.findingId]));
          this.toast.success('Đã áp dụng: ' + fix.title);

          // Scroll đến element vừa được sửa (không phải finding tiếp theo)
          const finding = this.agentFindings().find((f) => f.id === fix.findingId);
          if (finding?.elementId) {
            setTimeout(() => this.scrollToElement(finding.elementId!), 120);
          }
        },
        error: () => this.toast.error('Không gọi được API patch'),
      });
  }
  /**
   * Scroll tới element vừa được patch trong editor.
   * Tìm `id="<elementId>"` trong XML hiện tại, select cả thẻ mở rộng tới hết id.
   */
  protected scrollToElement(elementId: string): void {
    const textarea = this.codeEditor?.nativeElement;
    if (!textarea) return;

    const xml = this.editableXml();
    const idAttr = `id="${elementId}"`;
    const idIdx = xml.indexOf(idAttr);
    if (idIdx === -1) return;

    // Lùi về đầu thẻ <
    const tagStart = xml.lastIndexOf('<', idIdx);
    const from = tagStart === -1 ? idIdx : tagStart;
    const to = idIdx + idAttr.length;

    textarea.focus();
    textarea.setSelectionRange(from, to);

    // Scroll: line-height 22px, giữ element ở 1/4 trên màn hình
    const linesBefore = xml.substring(0, from).split('\n').length;
    const lineHeight = 22;
    textarea.scrollTop = Math.max(0, (linesBefore - 5) * lineHeight);

    this.syncScroll();
  }
  protected isPatchApplied(fix: FullPatchPendingFix): boolean {
    return this.appliedFindingIds().has(fix.findingId);
  }

  // Hàm phụ trợ: Cuộn đến một đoạn text bất kỳ trong editor
  private scrollToText(text: string): void {
    const textarea = this.codeEditor?.nativeElement;
    if (!textarea) return;

    const index = this.editableXml().indexOf(text);
    if (index !== -1) {
      textarea.focus();
      textarea.setSelectionRange(index, index + text.length);

      const linesBefore = this.editableXml().substring(0, index).split('\n').length;
      const lineHeight = 22;
      textarea.scrollTop = (linesBefore - 3) * lineHeight;

      // Đồng bộ lớp nền cuộn theo textarea
      this.syncScroll();
    }
  }

  // 3. Hàm đồng bộ thanh cuộn giữa textarea và lớp nền
  protected syncScroll(): void {
    if (!this.codeEditor) return;
    const textarea = this.codeEditor.nativeElement;
    const backdrop = textarea.previousElementSibling as HTMLElement;
    if (backdrop) {
      backdrop.scrollTop = textarea.scrollTop;
      backdrop.scrollLeft = textarea.scrollLeft;
    }
  }
  protected scrollToTodo(fix: FullPatchPendingFix): void {
    const textarea = this.codeEditor?.nativeElement;
    if (!textarea) return;

    const marker = `TODO[FINDING:${fix.findingId}]`;
    const index = this.editableXml().indexOf(marker);
    if (index === -1) {
      this.toast.info('Đoạn gợi ý cho lỗi này đã được áp dụng');
      return;
    }

    textarea.focus();
    textarea.setSelectionRange(index, index + marker.length);

    const linesBefore = this.editableXml().substring(0, index).split('\n').length;
    const lineHeight = 22;
    textarea.scrollTop = Math.max(0, (linesBefore - 3) * lineHeight);

    this.syncScroll();
  }

  // 1. Gọi API lấy bản vá
  protected onGenerateFullPatch(): void {
    const reviewId = this.validateResult()?.agentReviewId;
    if (!reviewId) return;

    this.processDefinitionApi.processDefinitionPreviewFullPatch(this.env.current(), reviewId).subscribe({
      next: (res: any) => {
        const data = res.data as FullPatchResponse | undefined;
        if (!data || !data.success) {
          this.toast.error(data?.error || 'Không thể tạo bản vá');
          return;
        }
        this.fullPatchData.set(data);
        this.editableXml.set(data.newBpmnXml ?? '');
        this.appliedFindingIds.set(new Set((data.appliedFixes ?? []).map((f) => f.findingId)));
        this.showFullPatchModal.set(true);
      },
      error: () => this.toast.error('Không thể tạo bản vá'),
    });
  }
  // 2. Cho phép edit
  protected onXmlEdit(event: Event): void {
    const val = (event.target as HTMLTextAreaElement).value;
    this.editableXml.set(val);
  }

  // 3. Tải xuống
  protected onDownloadPatch(): void {
    const blob = new Blob([this.editableXml()], { type: 'application/xml' });
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = 'process-patched.bpmn';
    a.click();
    window.URL.revokeObjectURL(url);
  }

  // 4. Apply (Thay thế file)
  protected onApplyFullPatch(): void {
    const xml = this.editableXml();
    const newFile = new File([xml], 'process-patched.bpmn', { type: 'application/xml' });

    this.applySelectedFile(newFile);
    this.showFullPatchModal.set(false);
  }

  protected onApplyPatch(finding: BpmnFinding): void {
    this.store.dispatch(ProcessDefinitionDeployFormActions.applyAgentPatch({ findingId: finding.id }));
  }

  protected onDismissFinding(finding: BpmnFinding): void {
    this.store.dispatch(ProcessDefinitionDeployFormActions.dismissAgentFinding({ findingId: finding.id }));
  }

  /** True nếu form đầy đủ assignments (service tasks + webhooks) → có thể full check */
  protected readonly hasCompleteRequest = computed(() => {
    if (!this.validateResult()?.valid) return false;
    if (this.hasUnassignedTopic()) return false;
    if (this.hasUnassignedMessageEvent()) return false;
    if (this.deployForm.invalid) return false;
    return true;
  });

  /** True nếu user đã chạy full check VÀ kết quả cho phép deploy */
  protected readonly canDeploy = computed(() => {
    const result = this.validateResult();
    return (
      !!result &&
      result.canDeploy &&
      (this.agentFindings().length === 0 || this.agentFindings().every((f) => f.reviewStatus !== 'OPEN'))
    );
  });

  protected readonly detectedTopics = computed<DetectedTopic[]>(() => {
    const serviceTasks = this.validateResult()?.serviceTasks ?? [];
    const topics = new Map<string, BpmnServiceTaskResponse[]>();

    for (const serviceTask of serviceTasks) {
      const topicName = serviceTask.topicName.trim();
      if (!topicName) {
        continue;
      }

      const current = topics.get(topicName) ?? [];
      topics.set(topicName, [...current, serviceTask]);
    }

    return Array.from(topics.entries()).map(([topicName, serviceTasksForTopic]) => ({
      topicName,
      serviceTasks: serviceTasksForTopic,
    }));
  });

  protected readonly hasUnassignedTopic = computed(() =>
    this.detectedTopics().some((topic) => !this.topicAssignments()[topic.topicName]),
  );

  protected readonly deployWarnings = computed(() => {
    return this.deployResult()?.designWarnings ?? [];
  });

  protected readonly webhookList = computed(() => this.state()?.webhookList ?? []);
  protected readonly webhookListStatus = computed(() => this.state()?.webhookListStatus ?? 'idle');
  protected readonly webhookListError = computed(() => this.state()?.webhookListError ?? null);
  protected readonly webhookAssignments = computed(() => this.state()?.webhookAssignments ?? {});

  protected readonly detectedMessageEvents = computed<DetectedMessageEvent[]>(() => {
    const raw = this.validateResult()?.messageEvents ?? [];
    return raw
      .filter((ev) => ev.messageName && ev.messageName.trim().length > 0)
      .map<DetectedMessageEvent>((ev) => ({
        elementId: ev.elementId,
        elementName: ev.elementName,
        messageName: ev.messageName.trim(),
        correlationKeyExpr: ev.correlationKeyExpr,
        elementType: ev.elementType,
      }));
  });

  protected readonly hasUnassignedMessageEvent = computed(() =>
    this.detectedMessageEvents().some((ev) => !this.webhookAssignments()[ev.elementId]),
  );

  constructor() {
    this.deployForm = this.fb.group({
      name: ['', [Validators.required, Validators.maxLength(120)]],
      ownerTeamId: ['', Validators.required],
      changeSummary: ['', Validators.maxLength(255)],
    });

    effect(() => {
      const process = this.parentProcess();

      if (!process || !this.isNewVersionMode()) {
        return;
      }

      this.deployForm.patchValue(
        {
          name: process.name ?? '',
          ownerTeamId: process.ownerTeamId ?? '',
        },
        { emitEvent: false },
      );

      this.deployForm.get('name')?.disable({ emitEvent: false });
      this.deployForm.get('ownerTeamId')?.disable({ emitEvent: false });

      this.deployForm.get('changeSummary')?.setValidators([Validators.required, Validators.maxLength(255)]);

      this.deployForm.get('changeSummary')?.updateValueAndValidity({ emitEvent: false });
    });
  }

  ngOnInit(): void {
    this.store.dispatch(ProcessDefinitionDeployFormActions.reset());

    this.cache.ensureTeams().subscribe();

    const processDefinitionId = this.route.snapshot.queryParamMap.get('forProcessId');

    if (processDefinitionId) {
      this.forProcessId.set(processDefinitionId);

      this.store.dispatch(ProcessDefinitionDeployFormActions.loadParentProcess({ id: processDefinitionId }));
    }
  }

  protected onDragOver(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();

    this.isDragOver.set(true);
  }

  protected onDragLeave(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();

    this.isDragOver.set(false);
  }

  protected onDrop(event: DragEvent): void {
    event.preventDefault();
    event.stopPropagation();

    this.isDragOver.set(false);

    const file = event.dataTransfer?.files?.[0];
    if (file) {
      this.applySelectedFile(file);
    }
  }

  protected onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];

    if (file) {
      this.applySelectedFile(file);
    }

    input.value = '';
  }

  private applySelectedFile(file: File): void {
    this.selectedFile = file;

    this.store.dispatch(ProcessDefinitionDeployFormActions.setFile({ file }));

    const reader = new FileReader();

    reader.onload = () => {
      const content = typeof reader.result === 'string' ? reader.result : '';
      this.fileContentXml.set(content);
    };

    reader.readAsText(file);

    // Validate tự động sau khi chọn file.
    this.store.dispatch(ProcessDefinitionDeployFormActions.validate({ file }));

    if (this.migrationPolicy() === 'MIGRATE' && this.forProcessId()) {
      this.store.dispatch(
        ProcessDefinitionDeployFormActions.loadPreflightCheck({
          id: this.forProcessId()!,
          file,
        }),
      );
    }
  }

  protected onRemoveFile(): void {
    this.selectedFile = null;
    this.fileContentXml.set('');

    this.store.dispatch(ProcessDefinitionDeployFormActions.clearFile());
  }

  protected onValidate(): void {
    if (!this.selectedFile) return;

    // Nếu form đã đủ assignments → full check (includes assignments + anti-pattern + agent findings)
    if (this.hasCompleteRequest()) {
      this.store.dispatch(
        ProcessDefinitionDeployFormActions.fullCheck({
          file: this.selectedFile,
          request: this.buildDeployRequest(),
        }),
      );
      return;
    }

    // Nếu chưa đủ assignments → chỉ check cú pháp (giữ flow hiện tại)
    this.store.dispatch(ProcessDefinitionDeployFormActions.validate({ file: this.selectedFile }));
  }

  private buildDeployRequest(): DeployProcessDefinitionRequest {
    const formValue = this.deployForm.getRawValue();

    const topicAssignments: TopicServiceAssignmentRequest[] = this.detectedTopics().map((topic) => ({
      topicName: topic.topicName,
      primaryServiceId: this.topicAssignments()[topic.topicName]!,
    }));

    const webhookAssignments: WebhookAssignment[] = this.detectedMessageEvents().map((ev) => ({
      elementId: ev.elementId,
      messageName: ev.messageName,
      webhookEndpointId: this.webhookAssignments()[ev.elementId]!,
    }));

    return {
      name: formValue.name.trim(),
      ownerTeamId: formValue.ownerTeamId,
      changeSummary: formValue.changeSummary?.trim() || undefined,
      migrationPolicy: this.migrationPolicy(),
      deploySource: 'MANUAL',
      topicAssignments,
      webhookAssignments,
    };
  }

  protected onSetMigrationPolicy(policy: VersionMigrationPolicy): void {
    this.store.dispatch(ProcessDefinitionDeployFormActions.setMigrationPolicy({ policy }));

    if (policy === 'MIGRATE' && this.selectedFile && this.forProcessId()) {
      this.store.dispatch(
        ProcessDefinitionDeployFormActions.loadPreflightCheck({
          id: this.forProcessId()!,
          file: this.selectedFile,
        }),
      );

      return;
    }

    this.store.dispatch(ProcessDefinitionDeployFormActions.resetPreflightCheck());
  }

  protected onTopicServiceSelected(topicName: string, event: Event): void {
    const target = event.target as HTMLSelectElement;
    const serviceId = target.value.trim();

    if (!serviceId) {
      this.store.dispatch(
        ProcessDefinitionDeployFormActions.clearTopicServiceAssignment({
          topicName,
        }),
      );

      return;
    }

    this.store.dispatch(
      ProcessDefinitionDeployFormActions.setTopicServiceAssignment({
        topicName,
        serviceId,
      }),
    );
  }

  protected onWebhookSelected(elementId: string, event: Event): void {
    const target = event.target as HTMLSelectElement;
    const webhookId = target.value.trim();

    if (!webhookId) {
      this.store.dispatch(ProcessDefinitionDeployFormActions.clearWebhookAssignment({ elementId }));
      return;
    }

    this.store.dispatch(ProcessDefinitionDeployFormActions.setWebhookAssignment({ elementId, webhookId }));
  }

  protected webhookAssignmentValue(elementId: string): string {
    return this.webhookAssignments()[elementId] ?? '';
  }

  /** Danh sách webhook phù hợp với element type của event. */
  protected webhooksForEvent(ev: DetectedMessageEvent): readonly AssignableWebhookOption[] {
    const expectedAction = ev.elementType === 'startEvent' ? 'start_process' : 'correlate_message';
    return this.webhookList().filter((w) => w.actionType === expectedAction);
  }

  /** True nếu webhook có targetMessageName trùng với message name (để mark ✅). */
  protected webhookMatchesMessage(webhook: AssignableWebhookOption, ev: DetectedMessageEvent): boolean {
    return webhook.targetMessageName === ev.messageName;
  }

  protected serviceAssignmentValue(topicName: string): string {
    return this.topicAssignments()[topicName] ?? '';
  }

  protected assignableServiceLabel(service: AssignableServiceOption): string {
    return service.displayName || service.name;
  }

  protected onSubmit(): void {
    if (this.isDeployDisabled() || !this.selectedFile) return;

    const request = this.buildDeployRequest();

    if (this.isNewVersionMode() && this.forProcessId()) {
      this.store.dispatch(
        ProcessDefinitionDeployFormActions.deployNewVersion({
          processDefinitionId: this.forProcessId()!,
          file: this.selectedFile,
          request,
          migrationPolicy: this.migrationPolicy(),
        }),
      );
      return;
    }

    this.store.dispatch(
      ProcessDefinitionDeployFormActions.deploy({
        file: this.selectedFile,
        request,
      }),
    );
  }
  protected onCopyFailureSuggestion(text: string): void {
    if (!text) return;
    try {
      navigator.clipboard.writeText(text);
      this.toast.success('Đã copy gợi ý sửa');
    } catch {
      this.toast.error('Không copy được');
    }
  }

  protected isDeployDisabled(): boolean {
    const validateResult = this.validateResult();

    const invalidForm = this.deployForm.invalid;
    const missingFile = !this.selectedFile;
    const invalidValidation = this.validateStatus() !== 'succeeded' || !validateResult?.valid;

    const servicesLoading = this.assignableServicesStatus() === 'loading';
    const servicesFailed = this.assignableServicesStatus() === 'failed';
    const hasUnassignedTopic = this.hasUnassignedTopic();

    const hasMessageEvents = this.detectedMessageEvents().length > 0;
    const webhooksLoading = hasMessageEvents && this.webhookListStatus() === 'loading';
    const webhooksFailed = hasMessageEvents && this.webhookListStatus() === 'failed';
    const hasUnassignedMessageEvent = this.hasUnassignedMessageEvent();

    const preflightFailed = this.migrationPolicy() === 'MIGRATE' && this.preflightResult()?.compatible === false;

    const deployLoading = this.deployStatus() === 'loading';

    const cannotDeploy = !this.canDeploy();

    // Chặn deploy nếu còn TODO
    const hasTodos = this.hasUnresolvedTodos();

    return (
      invalidForm ||
      missingFile ||
      invalidValidation ||
      servicesLoading ||
      servicesFailed ||
      hasUnassignedTopic ||
      webhooksLoading ||
      webhooksFailed ||
      hasUnassignedMessageEvent ||
      preflightFailed ||
      deployLoading ||
      cannotDeploy ||
      hasTodos
    );
  }
}
