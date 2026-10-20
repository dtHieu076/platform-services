import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { FormBuilder, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';
import { SharedCacheService } from '../../../../core/cache/shared-cache.service';
import {
  AssignableServiceOption,
  AssignableWebhookOption,
  BpmnServiceTaskResponse,
  DeployProcessDefinitionRequest,
  TopicServiceAssignmentRequest,
  WebhookAssignment,
} from '../../models';
import { PdBackLinkComponent } from '../../share/ui/pd-back-link/pd-back-link.component';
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

@Component({
  selector: 'app-process-definition-deploy-form',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    TranslatePipe,
    PdPageHeaderComponent,
    PdBackLinkComponent,
    PdStateCardComponent,
    PdFormFieldComponent,
    PdTeamSelectComponent,
    PdBpmnViewerPanelComponent,
  ],
  templateUrl: './process-definition-deploy-form.component.html',
  styleUrl: './process-definition-deploy-form.component.scss',
})
export class ProcessDefinitionDeployFormComponent implements OnInit {
  private readonly store = inject(Store);
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  protected readonly cache = inject(SharedCacheService);

  private readonly state = this.store.selectSignal(selectProcessDefinitionDeployFormState);

  protected readonly deployForm: FormGroup;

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
    if (!this.selectedFile) {
      return;
    }

    this.store.dispatch(ProcessDefinitionDeployFormActions.validate({ file: this.selectedFile }));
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
    if (this.isDeployDisabled() || !this.selectedFile) {
      return;
    }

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

    const request: DeployProcessDefinitionRequest = {
      name: formValue.name.trim(),
      ownerTeamId: formValue.ownerTeamId,
      changeSummary: formValue.changeSummary?.trim() || undefined,
      migrationPolicy: this.migrationPolicy(),
      deploySource: 'MANUAL',
      topicAssignments: topicAssignments,
      webhookAssignments: webhookAssignments,
    };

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
      deployLoading
    );
  }
}
