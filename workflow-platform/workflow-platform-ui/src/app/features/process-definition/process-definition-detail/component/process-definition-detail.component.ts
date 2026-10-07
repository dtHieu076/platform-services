import { selectProcessDefinitionDetailState } from '../store/process-definition-detail.reducer';

import { Component, OnInit, OnDestroy, signal, computed, inject, effect } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { Store } from '@ngrx/store';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { firstValueFrom } from 'rxjs';
import { ProcessDefinitionDetailActions } from '../store/process-definition-detail.action';
import { SharedCacheService } from '../../../../core/cache/shared-cache.service';
import { ConfirmDialogService } from '../../../../share/ui/confirm-dialog/confirm-dialog.service';
import { BpmnViewerComponent } from '../../../../share/ui/bpmn-viewer/bpmn-viewer.component';
import { ProcessDefinitionVersionResponse, ProcessDefinitionVersionSummaryResponse } from '../../models';
import { ToastService } from '../../../../share/ui/toast/toast.service';
import { BackgroundJobProgressModalComponent } from '../../../background-job/public-api';
import { ClickOutsideDirective } from '../../../../share/directives/click-outside.directive';
import { PdPageHeaderComponent } from '../../share/ui/pd-page-header/pd-page-header.component';
import { PdBackLinkComponent } from '../../share/ui/pd-back-link/pd-back-link.component';
import { PdLoadingStateComponent } from '../../share/ui/pd-loading-state/pd-loading-state.component';
import { PdErrorBannerComponent } from '../../share/ui/pd-error-banner/pd-error-banner.component';
import { PdEmptyStateComponent } from '../../share/ui/pd-empty-banner/pd-empty-state.component';
import { PdStatusBadgeComponent } from '../../share/ui/pd-status-badge/pd-status-badge.component';
import { PdVersionBadgeComponent } from '../../share/ui/pd-version-badge/pd-version-badge.component';
import { PdTagBadgeComponent } from '../../share/ui/pd-tag-badge/pd-tag-badge.component';
import { PdFormFieldComponent } from '../../share/ui/pd-form-field/pd-form-field.component';
import { PdTeamSelectComponent } from '../../share/ui/pd-team-select/pd-team-select.component';
import { PdBpmnViewerPanelComponent } from '../../share/ui/pd-bpmn-viewer-panel/pd-bpmn-viewer-panel.component';
import { PdMetadataModalComponent, PdMetadataSubmit } from '../modals/pd-metadata-modal/pd-metadata-modal.component';
import { PdOwnerModalComponent, PdOwnerSubmit } from '../modals/pd-owner-modal/pd-owner-modal.component';
import { PdSuspendModalComponent, PdSuspendSubmit } from '../modals/pd-suspend-modal/pd-suspend-modal.component';
import { PdArchiveModalComponent, PdArchiveSubmit } from '../modals/pd-archive-modal/pd-archive-modal.component';
import {
  PdForceArchiveModalComponent,
  PdForceArchiveSubmit,
} from '../modals/pd-force-archive-modal/pd-force-archive-modal.component';
import {
  PdUnarchiveModalComponent,
  PdUnarchiveSubmit,
} from '../modals/pd-unarchive-modal/pd-unarchive-modal.component';
import { PdDiffModalComponent, PdDiffSubmit } from '../modals/pd-diff-modal/pd-diff-modal.component';
import { PdVersionViewerModalComponent } from '../modals/pd-version-viewer-modal/pd-version-viewer-modal.component';
import { PdMigrateModalComponent, PdMigrateSubmit } from '../modals/pd-migrate-modal/pd-migrate-modal.component';
type TabKey = 'versions' | 'topics';

@Component({
  selector: 'app-process-definition-detail',
  standalone: true,
  imports: [
    CommonModule,
    ReactiveFormsModule,
    RouterLink,
    TranslatePipe,
    BackgroundJobProgressModalComponent,
    ClickOutsideDirective,
    PdPageHeaderComponent,
    PdBackLinkComponent,
    PdLoadingStateComponent,
    PdErrorBannerComponent,
    PdEmptyStateComponent,
    PdStatusBadgeComponent,
    PdVersionBadgeComponent,
    PdTagBadgeComponent,
    PdBpmnViewerPanelComponent,
    PdMetadataModalComponent,
    PdOwnerModalComponent,
    PdSuspendModalComponent,
    PdArchiveModalComponent,
    PdForceArchiveModalComponent,
    PdUnarchiveModalComponent,
    PdDiffModalComponent,
    PdMigrateModalComponent,
    PdVersionViewerModalComponent,
  ],
  templateUrl: './process-definition-detail.component.html',
  styleUrl: './process-definition-detail.component.scss',
})
export class ProcessDefinitionDetailComponent implements OnInit, OnDestroy {
  private readonly store = inject(Store);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  private readonly confirm = inject(ConfirmDialogService);
  private readonly translate = inject(TranslateService);
  protected readonly cache = inject(SharedCacheService);
  private readonly toast = inject(ToastService);

  private processId!: string;

  private readonly state = this.store.selectSignal(selectProcessDefinitionDetailState);
  protected readonly detail = computed(() => this.state()?.detail || null);
  protected readonly status = computed(() => this.state()?.status || 'idle');
  protected readonly actionStatus = computed(() => this.state()?.actionStatus || 'idle');
  protected readonly actionError = computed(() => this.state()?.actionError || null);
  protected readonly referencedTopics = computed(() => this.state()?.referencedTopics || []);
  protected readonly referencedTopicsStatus = computed(() => this.state()?.referencedTopicsStatus || 'idle');
  protected readonly diffResult = computed(() => this.state()?.diffResult || null);
  protected readonly diffStatus = computed(() => this.state()?.diffStatus || 'idle');
  protected readonly versionXmlMap = computed(() => this.state()?.versionXmlMap || {});
  protected readonly versionXmlStatus = computed(() => this.state()?.versionXmlStatus || 'idle');
  protected readonly migrationResult = computed(() => this.state()?.migrationResult || null);
  protected readonly migrationStatus = computed(() => this.state()?.migrationStatus || 'idle');

  // State Modals & View Toggles
  protected readonly activeTab = signal<TabKey>('versions');
  protected readonly showMetadataModal = signal(false);
  protected readonly showOwnerModal = signal(false);
  protected readonly showDiffModal = signal(false);
  protected readonly showMigrateModal = signal(false);
  protected readonly showUnarchiveModal = signal(false);
  protected readonly showSuspendModal = signal(false);
  protected readonly showForceArchiveModal = signal(false);
  protected readonly showArchiveModal = signal(false);
  protected readonly viewingVersion = signal<number | null>(null);
  protected readonly dropdownOpen = signal(false);

  // Background job tracking state for migration
  protected readonly showJobProgressModal = signal(false);
  protected readonly activeJobId = signal<string | null>(null);

  // Signal controlling which version is currently rendered on the main canvas
  protected readonly canvasVersionNumber = signal<number | null>(null);

  constructor() {
    // Auto sync forms on state updates
    effect(
      () => {
        const d = this.detail();
        if (d) {
          if (this.canvasVersionNumber() === null && d.latestVersion) {
            this.canvasVersionNumber.set(d.latestVersion);
          }
        }
      },
      { allowSignalWrites: true },
    );

    // Close modals on write success
    effect(
      () => {
        if (this.actionStatus() === 'succeeded') {
          this.showMetadataModal.set(false);
          this.showOwnerModal.set(false);
          this.showDiffModal.set(false);
          this.showUnarchiveModal.set(false);
          this.showSuspendModal.set(false);
          this.showForceArchiveModal.set(false);
          this.showArchiveModal.set(false);
        }
      },
      { allowSignalWrites: true },
    );

    // Auto-open BackgroundJobProgress modal upon successful migration result triggers
    effect(
      () => {
        const result = this.migrationResult();
        if (this.migrationStatus() === 'succeeded' && result?.id) {
          this.activeJobId.set(result.id);
          this.showJobProgressModal.set(true);
          this.showMigrateModal.set(false);
        }
      },
      { allowSignalWrites: true },
    );
  }

  ngOnInit(): void {
    this.processId = this.route.snapshot.paramMap.get('id') || '';
    if (this.processId) {
      this.store.dispatch(ProcessDefinitionDetailActions.loadDetail({ id: this.processId }));
      this.store.dispatch(ProcessDefinitionDetailActions.loadReferencedTopics({ id: this.processId }));
      this.cache.ensureTeams().subscribe();
    }
  }

  ngOnDestroy(): void {
    this.store.dispatch(ProcessDefinitionDetailActions.reset());
  }

  // Update canvasVersionNumber to swap directly on the main UI instead of opening a modal
  protected viewVersionXml(v: { versionNumber: number | undefined }): void {
    if (v.versionNumber == null) return;
    this.canvasVersionNumber.set(v.versionNumber);
    if (!this.versionXmlMap()[v.versionNumber]) {
      this.store.dispatch(
        ProcessDefinitionDetailActions.loadVersionXml({
          id: this.processId,
          versionNumber: v.versionNumber,
        }),
      );
    }
  }

  protected async onActivate(): Promise<void> {
    const ok = await firstValueFrom(
      this.confirm.confirm({
        title: this.translate.instant('processDefinition.confirm.activate.title'),
        message: this.translate.instant('processDefinition.confirm.activate.message'),
      }),
    );
    if (!ok) return;
    this.store.dispatch(ProcessDefinitionDetailActions.activate({ id: this.processId }));
  }

  protected onArchiveClick(): void {
    const running = this.detail()?.instanceStats?.['running'] || 0;
    if (running > 0) {
      this.showForceArchiveModal.set(true);
    } else {
      this.showArchiveModal.set(true);
    }
  }

  protected onSaveMetadata(payload: PdMetadataSubmit): void {
    this.store.dispatch(
      ProcessDefinitionDetailActions.updateMetadata({
        id: this.processId,
        request: { description: payload.description, tags: [...payload.tags] },
      }),
    );
  }

  protected onSaveOwner(payload: PdOwnerSubmit): void {
    this.store.dispatch(
      ProcessDefinitionDetailActions.changeOwner({
        id: this.processId,
        request: { ownerTeamId: payload.ownerTeamId },
      }),
    );
  }

  protected onSuspendSubmit(payload: PdSuspendSubmit): void {
    this.store.dispatch(
      ProcessDefinitionDetailActions.suspend({
        id: this.processId,
        request: {
          suspendRunningInstances: payload.suspendRunningInstances,
          reason: payload.reason,
        },
      }),
    );
  }

  protected onArchiveSubmit(payload: PdArchiveSubmit): void {
    this.store.dispatch(
      ProcessDefinitionDetailActions.archive({
        id: this.processId,
        request: { reason: payload.reason, force: false },
      }),
    );
  }

  protected onForceArchiveSubmit(payload: PdForceArchiveSubmit): void {
    this.store.dispatch(
      ProcessDefinitionDetailActions.archive({
        id: this.processId,
        request: { reason: payload.reason, force: true },
      }),
    );
  }

  protected onUnarchiveSubmit(payload: PdUnarchiveSubmit): void {
    this.store.dispatch(
      ProcessDefinitionDetailActions.unarchive({
        id: this.processId,
        request: payload,
      }),
    );
  }

  protected onDiffSubmit(payload: PdDiffSubmit): void {
    this.store.dispatch(
      ProcessDefinitionDetailActions.loadDiff({
        id: this.processId,
        fromVersion: payload.fromVersion,
        toVersion: payload.toVersion,
      }),
    );
  }

  protected onMigrateSubmit(payload: PdMigrateSubmit): void {
    this.store.dispatch(
      ProcessDefinitionDetailActions.migrateInstances({
        id: this.processId,
        request: {
          targetVersion: payload.targetVersion,
          elementMapping: [],
        },
      }),
    );
  }

  protected onCloseJobProgress(): void {
    this.showJobProgressModal.set(false);
    this.activeJobId.set(null);
    this.store.dispatch(ProcessDefinitionDetailActions.resetMigration());
  }

  protected getViewingXml(): string {
    const v = this.canvasVersionNumber();
    return v != null ? this.versionXmlMap()[v] || '' : '';
  }

  protected statusLabel(status: string): string {
    return this.translate.instant(`processDefinition.status.${status}`) || status;
  }

  protected isGracePeriodAvailable(): boolean {
    const d = this.detail();
    if (!d || !d.archivedAt) return false;
    const diff = Date.now() - new Date(d.archivedAt).getTime();
    return diff < 30 * 24 * 60 * 60 * 1000;
  }
}
