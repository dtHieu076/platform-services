import { selectProcessDefinitionDeployFormState } from '../store/process-definition-deploy-form.reducer';

import { Component, OnInit, signal, computed, inject, effect } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, Validators, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { Store } from '@ngrx/store';
import { TranslatePipe } from '@ngx-translate/core';
import { ProcessDefinitionDeployFormActions, VersionMigrationPolicy } from '../store/process-definition-deploy-form.action';
import { SharedCacheService } from '../../../../core/cache/shared-cache.service';
import { ToastService } from '../../../../share/ui/toast/toast.service';
import { PdPageHeaderComponent } from '../../share/ui/pd-page-header/pd-page-header.component';
import { PdBackLinkComponent } from '../../share/ui/pd-back-link/pd-back-link.component';
import { PdStateCardComponent } from '../../share/ui/pd-state-card/pd-state-card.component';
import { PdTeamSelectComponent } from '../../share/ui/pd-team-select/pd-team-select.component';
import { PdFormFieldComponent } from '../../share/ui/pd-form-field/pd-form-field.component';
import { PdBpmnViewerPanelComponent } from '../../share/ui/pd-bpmn-viewer-panel/pd-bpmn-viewer-panel.component';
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
  styleUrl: './process-definition-deploy-form.component.scss'
})
export class ProcessDefinitionDeployFormComponent implements OnInit {
  private readonly store = inject(Store);
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  protected readonly cache = inject(SharedCacheService);
  private readonly toast = inject(ToastService);

  protected readonly deployForm: FormGroup;
  protected selectedFile: File | null = null;
  protected readonly isDragOver = signal(false);
  protected readonly forProcessId = signal<string | null>(null);

  private readonly state = this.store.selectSignal(selectProcessDefinitionDeployFormState);

  protected readonly deployStatus = computed(() => this.state()?.deployStatus || 'idle');
  protected readonly deployResult = computed(() => this.state()?.deployResult || null);
  protected readonly validateStatus = computed(() => this.state()?.validateStatus || 'idle');
  protected readonly validateResult = computed(() => this.state()?.validateResult || null);
  protected readonly parentProcess = computed(() => this.state()?.parentProcess || null);
  protected readonly migrationPolicy = computed(() => this.state()?.migrationPolicy || 'keep_old');
  protected readonly preflightResult = computed(() => this.state()?.preflightResult || null);
  protected readonly preflightStatus = computed(() => this.state()?.preflightStatus || 'idle');

  protected readonly isNewVersionMode = computed(() => !!this.forProcessId());
  protected fileContentXml = signal<string>('');

  constructor() {
    this.deployForm = this.fb.group({
      name: ['', [Validators.required, Validators.maxLength(120)]],
      ownerTeamId: ['', Validators.required],
      changeSummary: ['', Validators.maxLength(255)]
    });

    // Auto-fill + disable field khi new version mode
    effect(() => {
      const p = this.parentProcess();
      if (p && this.isNewVersionMode()) {
        this.deployForm.patchValue({
          name: p.name,
          ownerTeamId: p.ownerTeamId
        }, { emitEvent: false });

        // ✅ Disable UI nhưng vẫn giữ value trong form
        this.deployForm.get('name')?.disable({ emitEvent: false });
        this.deployForm.get('ownerTeamId')?.disable({ emitEvent: false });

        // Change summary trở thành bắt buộc khi new version
        this.deployForm.get('changeSummary')?.setValidators([
          Validators.required,
          Validators.maxLength(255)
        ]);
        this.deployForm.get('changeSummary')?.updateValueAndValidity({ emitEvent: false });
      }
    }, { allowSignalWrites: true });

    // Intuitively redirect upon successful deployment completion
    effect(() => {
      const res = this.deployResult();
      if (this.deployStatus() === 'succeeded' && res?.processDefinitionId) {
        setTimeout(() => {
          this.router.navigate(['/process-definitions', res.processDefinitionId]);
        }, 1500);
      }
    }, { allowSignalWrites: true });
  }

  ngOnInit(): void {
    this.store.dispatch(ProcessDefinitionDeployFormActions.reset());
    this.cache.ensureTeams().subscribe();

    const forId = this.route.snapshot.queryParamMap.get('forProcessId');
    if (forId) {
      this.forProcessId.set(forId);
      this.store.dispatch(ProcessDefinitionDeployFormActions.loadParentProcess({ id: forId }));
    }
  }

  protected onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (input.files && input.files.length > 0) {
      this.handleFile(input.files[0]);
    }
  }

  protected onDragOver(event: DragEvent): void {
    event.preventDefault();
    this.isDragOver.set(true);
  }

  protected onDragLeave(event: DragEvent): void {
    event.preventDefault();
    this.isDragOver.set(false);
  }

  protected onDrop(event: DragEvent): void {
    event.preventDefault();
    this.isDragOver.set(false);
    if (event.dataTransfer?.files && event.dataTransfer.files.length > 0) {
      this.handleFile(event.dataTransfer.files[0]);
    }
  }

  private handleFile(file: File): void {
    if (!file.name.endsWith('.bpmn') && !file.name.endsWith('.xml')) {
      this.toast.error('Tệp bắt buộc phải có định dạng .bpmn hoặc .xml');
      return;
    }
    if (file.size > 10 * 1024 * 1024) {
      this.toast.error('Dung lượng tệp vượt quá giới hạn 10MB');
      return;
    }
    this.selectedFile = file;
    this.store.dispatch(ProcessDefinitionDeployFormActions.setFile({ file }));

    // Read content XML for thumbnail preview
    const reader = new FileReader();
    reader.onload = (e) => {
      this.fileContentXml.set(e.target?.result as string || '');
    };
    reader.readAsText(file);
  }

  protected onRemoveFile(): void {
    this.selectedFile = null;
    this.fileContentXml.set('');
    this.store.dispatch(ProcessDefinitionDeployFormActions.clearFile());
  }

  protected onValidate(): void {
    if (this.selectedFile) {
      this.store.dispatch(ProcessDefinitionDeployFormActions.validate({ file: this.selectedFile }));

      // Perform preflight migration link checks if in new version mode and policy is set to migrate
      if (this.isNewVersionMode() && this.forProcessId() && this.migrationPolicy() === 'migrate') {
        this.store.dispatch(ProcessDefinitionDeployFormActions.loadPreflightCheck({
          id: this.forProcessId()!,
          file: this.selectedFile
        }));
      }
    }
  }

  protected onSetMigrationPolicy(policy: VersionMigrationPolicy): void {
    this.store.dispatch(ProcessDefinitionDeployFormActions.setMigrationPolicy({ policy }));
    if (policy === 'migrate' && this.selectedFile && this.forProcessId()) {
      this.store.dispatch(ProcessDefinitionDeployFormActions.loadPreflightCheck({
        id: this.forProcessId()!,
        file: this.selectedFile
      }));
    } else {
      this.store.dispatch(ProcessDefinitionDeployFormActions.resetPreflightCheck());
    }
  }

  protected onSubmit(): void {
    // ✅ getRawValue() để LẤY CẢ field đã disable (name, ownerTeamId)
    if (this.deployForm.invalid || !this.selectedFile) return;

    const rawValue = this.deployForm.getRawValue();
    const requestData = {
      ...rawValue,
      deploySource: 'manual'
    };

    if (this.isNewVersionMode() && this.forProcessId()) {
      this.store.dispatch(ProcessDefinitionDeployFormActions.deployNewVersion({
        processDefinitionId: this.forProcessId()!,
        file: this.selectedFile,
        request: requestData,
        migrationPolicy: this.migrationPolicy()
      }));
    } else {
      this.store.dispatch(ProcessDefinitionDeployFormActions.deploy({
        file: this.selectedFile,
        request: requestData
      }));
    }
  }

  // Cập nhật isDeployDisabled: form.invalid không tính field bị disabled
  protected isDeployDisabled(): boolean {
    const isFormInvalid = this.deployForm.invalid;
    const isNoFile = !this.selectedFile;
    const isPreflightFailed = this.migrationPolicy() === 'migrate'
      && this.preflightResult()?.compatible === false;
    const isDeploying = this.deployStatus() === 'loading';
    return isFormInvalid || isNoFile || isPreflightFailed || isDeploying;
  }
}
