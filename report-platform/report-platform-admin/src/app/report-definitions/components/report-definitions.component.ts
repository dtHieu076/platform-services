import { TranslocoModule } from '@jsverse/transloco';
import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { NgIconComponent, provideIcons } from '@ng-icons/core';
import { heroQuestionMarkCircle } from '@ng-icons/heroicons/outline';
import { ReportDefinitionActions } from '../store/report-definitions.actions';
import { reportDefinitionsFeature } from '../store/report-definitions.reducer';
import { TenantActions } from '../../tenants/store/tenants.actions';
import { tenantsFeature } from '../../tenants/store/tenants.reducer';
import { TemplateActions } from '../../templates/store/templates.actions';
import { templatesFeature } from '../../templates/store/templates.reducer';
import { SchemaField } from '../../shared/types/report-definition.model';
import { TemplatesService } from '../../templates/services/templates.service';
import { ReportDefinitionsService } from '../services/report-definitions.service';

export interface UIFields {
  name: string;
  type: 'string' | 'number' | 'boolean' | 'date' | 'object' | 'array';
  required: boolean;
  description: string;
  pattern: string;
  source: 'USER_INPUT' | 'SYSTEM_INJECTED';
  injectedKey: string;
  fromTemplate: boolean;
}

export interface PipelineStep {
  processor: 'S3_UPLOAD' | 'EMAIL' | 'WEBHOOK';
  config: any;
}

@Component({
  selector: 'app-report-definitions',
  standalone: true,
  imports: [CommonModule, FormsModule, TranslocoModule, NgIconComponent],
  templateUrl: './report-definitions.component.html',
  providers: [
    provideIcons({ heroQuestionMarkCircle })
  ]
})
export class ReportDefinitionsComponent implements OnInit {
  private store = inject(Store);
  private templatesService = inject(TemplatesService);
  private defsService = inject(ReportDefinitionsService);

  definitions$ = this.store.select(reportDefinitionsFeature.selectDefinitions);
  status$ = this.store.select(reportDefinitionsFeature.selectStatus);
  error$ = this.store.select(reportDefinitionsFeature.selectError);

  tenants$ = this.store.select(tenantsFeature.selectTenants);
  templates$ = this.store.select(templatesFeature.selectTemplates);

  // Modal State Signals
  isCreateModalOpen = signal(false);
  isHelpDialogOpen = signal(false);

  // Collapsible Accordion Signals
  expandedRows = signal<Record<string, boolean>>({});
  versionsMap = signal<Record<string, any[]>>({});

  // NEW: Signals for dynamic Upgrade Version modal
  isCreateVersionModalOpen = signal(false);
  targetDefinitionForUpgrade = signal<any | null>(null);
  newVersionNumber = '';

  // Form Model
  tenantId = '';
  reportCode = '';
  templateId = '';
  complexity: 'LOW' | 'MEDIUM' | 'HIGH' = 'MEDIUM';
  subReportCount = 0;
  resultTtlSeconds = 86400;
  defaultFormat = 'PDF';

  defaultWebhookUrl = '';
  useKafkaTopic = false;
  defaultKafkaTopic = '';
  allowPolling = true;

  supportedInjectedKeys: string[] = [
    'JWT_CLAIM_TENANT_ID',
    'JWT_CLAIM_TENANT_CODE',
    'JWT_CLAIM_BRANCH_ID',
    'SYSTEM_DATE_NOW'
  ];

  pipelineSteps: PipelineStep[] = [];
  availableFormats: string[] = ['PDF', 'XLSX', 'HTML'];
  schemaFields: UIFields[] = [];

  ngOnInit(): void {
    this.store.dispatch(ReportDefinitionActions.loadDefinitions());
    this.store.dispatch(TenantActions.loadTenants());
    this.store.dispatch(TemplateActions.loadTemplates());
  }

  toggleRow(definitionId: string): void {
    const current = this.expandedRows();
    const isExpanded = !current[definitionId];

    this.expandedRows.set({
      ...current,
      [definitionId]: isExpanded
    });

    if (isExpanded && !this.versionsMap()[definitionId]) {
      this.loadVersions(definitionId);
    }
  }

  loadVersions(definitionId: string): void {
    this.defsService.getVersions(definitionId).subscribe({
      next: (versions: any[]) => {
        this.versionsMap.set({
          ...this.versionsMap(),
          [definitionId]: versions
        });
      },
      error: () => {
        this.versionsMap.set({
          ...this.versionsMap(),
          [definitionId]: []
        });
      }
    });
  }

  openCreateVersionModal(definition: any): void {
    this.targetDefinitionForUpgrade.set(definition);
    this.newVersionNumber = '';
    this.schemaFields = [];

    // TỰ ĐỘNG NẠP CẤU HÌNH CŨ: Kế thừa và khóa cứng mẫu thiết kế JRXML của phiên bản cha
    const activeVer = definition.currentActiveVersion || definition.firstVersion;
    this.templateId = activeVer?.templateId || '';

    // Kế thừa các cấu hình mặc định cũ để Admin tiện chỉnh sửa nâng cấp
    this.complexity = activeVer?.templateComplexity || 'MEDIUM';
    this.subReportCount = activeVer?.subReportCount || 0;
    this.resultTtlSeconds = activeVer?.resultTtlSeconds || 86400;
    this.defaultFormat = activeVer?.defaultOutputFormat || 'PDF';

    // Tự động kích hoạt nạp tham số Schema từ mẫu thiết kế gốc lên bảng dựng tương tác
    if (this.templateId) {
      this.onTemplateChange();
    }

    this.isCreateVersionModalOpen.set(true);
  }

  closeCreateVersionModal(): void {
    this.isCreateVersionModalOpen.set(false);
    this.targetDefinitionForUpgrade.set(null);
  }

  submitCreateVersion(): void {
    const definition = this.targetDefinitionForUpgrade();
    if (definition && this.newVersionNumber.trim() && this.templateId && this.schemaFields.length > 0) {
      const mappedSchema = this.schemaFields.map(f => ({
        name: f.name,
        type: f.type,
        required: f.source === 'SYSTEM_INJECTED' ? false : f.required,
        description: f.description,
        pattern: f.source === 'USER_INPUT' ? (f.pattern?.trim() || null) : null,
        source: f.source,
        injectedKey: f.source === 'SYSTEM_INJECTED' ? f.injectedKey : null
      }));

      const payload = {
        versionNumber: this.newVersionNumber.trim(),
        templateId: this.templateId,
        schema: mappedSchema,
        templateComplexity: this.complexity,
        subReportCount: this.subReportCount,
        resultTtlSeconds: this.resultTtlSeconds,
        defaultOutputFormat: this.defaultFormat
      };

      this.defsService.createDraftVersion(definition.id, payload).subscribe({
        next: () => {
          alert('Tạo bản nháp phiên bản mới thành công!');
          this.closeCreateVersionModal();
          if (this.expandedRows()[definition.id]) {
            this.loadVersions(definition.id);
          }
        },
        error: (err: any) => alert('Lỗi nâng cấp phiên bản: ' + (err.message || err))
      });
    }
  }

  openHelpDialog(): void {
    this.isHelpDialogOpen.set(true);
  }

  closeHelpDialog(): void {
    this.isHelpDialogOpen.set(false);
  }

  openCreateModal(): void {
    this.tenantId = '';
    this.reportCode = '';
    this.templateId = '';
    this.schemaFields = [];

    this.complexity = 'MEDIUM';
    this.subReportCount = 0;
    this.resultTtlSeconds = 86400;
    this.defaultWebhookUrl = '';
    this.useKafkaTopic = false;
    this.defaultKafkaTopic = '';
    this.allowPolling = true;
    this.availableFormats = ['PDF', 'XLSX', 'HTML'];
    this.pipelineSteps = [];

    this.isCreateModalOpen.set(true);
  }

  closeCreateModal(): void {
    this.isCreateModalOpen.set(false);
  }

  onTemplateChange(): void {
    if (!this.templateId) {
      this.schemaFields = [];
      this.availableFormats = ['PDF', 'XLSX', 'HTML'];
      return;
    }

    let selectedTemp: any = null;
    this.templates$.subscribe(list => {
      selectedTemp = list.find(t => t.id === this.templateId);
    }).unsubscribe();

    if (selectedTemp && selectedTemp.outputFormatsSupported) {
      this.availableFormats = selectedTemp.outputFormatsSupported;
      if (!this.availableFormats.includes(this.defaultFormat)) {
        this.defaultFormat = this.availableFormats[0] || 'PDF';
      }
    } else {
      this.availableFormats = ['PDF', 'XLSX', 'HTML'];
    }

    this.templatesService.getTemplateParameters(this.templateId).subscribe({
      next: (parameters) => {
        this.schemaFields = parameters.map((p: any) => ({
          name: p.name,
          type: p.jsonType as any,
          required: true,
          description: p.description || '',
          pattern: '',
          source: 'USER_INPUT',
          injectedKey: '',
          fromTemplate: true
        }));
      }
    });
  }

  addSchemaField(): void {
    this.schemaFields.push({
      name: '',
      type: 'string',
      required: true,
      description: '',
      pattern: '',
      source: 'USER_INPUT',
      injectedKey: '',
      fromTemplate: false
    });
  }

  removeSchemaField(index: number): void {
    this.schemaFields.splice(index, 1);
  }

  addPipelineStep(): void {
    this.pipelineSteps.push({
      processor: 'S3_UPLOAD',
      config: { bucket: 'report-platform-secure-bucket' }
    });
  }

  removePipelineStep(index: number): void {
    this.pipelineSteps.splice(index, 1);
  }

  onProcessorChange(step: any): void {
    if (step.processor === 'S3_UPLOAD') {
      step.config = { bucket: 'report-platform-secure' };
    } else if (step.processor === 'EMAIL') {
      step.config = { to_param: 'email_recipient', subject: 'Your requested report completed!' };
    } else if (step.processor === 'WEBHOOK') {
      step.config = { url: 'https://api.system.com/callback', signSecret: 'hmac_sha256_secret_key' };
    }
  }

  submitCreate(): void {
    if (this.tenantId && this.reportCode && this.templateId && this.schemaFields.length > 0) {
      const mappedSchema = this.schemaFields.map(f => ({
        name: f.name,
        type: f.type,
        required: f.source === 'SYSTEM_INJECTED' ? false : f.required,
        description: f.description,
        pattern: f.source === 'USER_INPUT' ? (f.pattern?.trim() || null) : null,
        source: f.source,
        injectedKey: f.source === 'SYSTEM_INJECTED' ? f.injectedKey : null
      }));

      const deliveryPreference = {
        webhookUrl: this.defaultWebhookUrl.trim() || null,
        useKafkaTopic: this.useKafkaTopic,
        defaultKafkaTopic: this.useKafkaTopic ? this.defaultKafkaTopic.trim() : null,
        allowPolling: this.allowPolling
      };

      this.store.dispatch(ReportDefinitionActions.createDefinition({
        tenantId: this.tenantId,
        reportCode: this.reportCode.toUpperCase().trim(),
        templateId: this.templateId,
        schema: mappedSchema as SchemaField[],
        complexity: this.complexity,
        subReportCount: this.subReportCount,
        resultTtlSeconds: this.resultTtlSeconds,
        defaultFormat: this.defaultFormat,
        deliveryPreference: deliveryPreference,
        ...({ deliveryPipeline: this.useKafkaTopic ? null : this.pipelineSteps }) as any
      }));
      this.closeCreateModal();
    }
  }

  onPublish(id: string, versionId: string): void {
    if (confirm('Are you sure you want to publish this version layout to ACTIVE?')) {
      this.store.dispatch(ReportDefinitionActions.publishVersion({ id, versionId }));
      setTimeout(() => {
        if (this.expandedRows()[id]) {
          this.loadVersions(id);
        }
      }, 1000);
    }
  }
}