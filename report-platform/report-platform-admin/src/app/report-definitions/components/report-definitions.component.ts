import { TranslocoModule } from '@jsverse/transloco';
import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
// Nhập đầy đủ các thành phần hiển thị biểu tượng ng-icons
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

// Giao diện mô hình trường dữ liệu UI mở rộng
export interface UIFields {
  name: string;
  type: 'string' | 'number' | 'boolean' | 'date' | 'object' | 'array';
  required: boolean;
  description: string;
  pattern: string;
  source: 'USER_INPUT' | 'SYSTEM_INJECTED'; // Phân loại nguồn cấp [1]
  injectedKey: string;                      // Khóa hệ thống tự điền [1]
  fromTemplate: boolean;
}

// Cấu trúc mô hình một bước xử lý hậu kỳ (Pipeline Step)
export interface PipelineStep {
  processor: 'S3_UPLOAD' | 'EMAIL' | 'WEBHOOK';
  config: any;
}

@Component({
  selector: 'app-report-definitions',
  standalone: true,
  // SỬA LỖI: Đưa NgIconComponent vào mảng imports để Angular nhận dạng thẻ <ng-icon> [1]
  imports: [CommonModule, FormsModule, TranslocoModule, NgIconComponent],
  templateUrl: './report-definitions.component.html',
  providers: [
    provideIcons({ heroQuestionMarkCircle }) // Đăng ký icon dấu chấm hỏi trợ giúp [1]
  ]
})
export class ReportDefinitionsComponent implements OnInit {
  private store = inject(Store);
  private templatesService = inject(TemplatesService); // Inject dịch vụ Templates

  definitions$ = this.store.select(reportDefinitionsFeature.selectDefinitions);
  status$ = this.store.select(reportDefinitionsFeature.selectStatus);
  error$ = this.store.select(reportDefinitionsFeature.selectError);

  tenants$ = this.store.select(tenantsFeature.selectTenants);
  templates$ = this.store.select(templatesFeature.selectTemplates);

  // Modal & Help Dialog State Signals [1]
  isCreateModalOpen = signal(false);
  isHelpDialogOpen = signal(false);

  // Form Model
  tenantId = '';
  reportCode = '';
  templateId = '';
  complexity: 'LOW' | 'MEDIUM' | 'HIGH' = 'MEDIUM';
  subReportCount = 0;
  resultTtlSeconds = 86400;
  defaultFormat = 'PDF';

  // Khai báo các kênh phân phối mặc định
  defaultWebhookUrl = '';
  useKafkaTopic = false;
  defaultKafkaTopic = '';
  allowPolling = true;

  // ĐỘC LẬP CẤU HÌNH: Khai báo danh sách các khóa tiêm hệ thống được hỗ trợ [1]
  supportedInjectedKeys: string[] = [
    'JWT_CLAIM_TENANT_ID',
    'JWT_CLAIM_TENANT_CODE',
    'JWT_CLAIM_BRANCH_ID',
    'SYSTEM_DATE_NOW'
  ];

  // Danh sách các bước xử lý hậu kỳ (Pipeline Builder)
  pipelineSteps: PipelineStep[] = [];

  // Lọc động định dạng mặc định (Dynamic Formats list) [1]
  availableFormats: string[] = ['PDF', 'XLSX', 'HTML'];

  schemaFields: UIFields[] = [];

  ngOnInit(): void {
    this.store.dispatch(ReportDefinitionActions.loadDefinitions());
    this.store.dispatch(TenantActions.loadTenants());
    this.store.dispatch(TemplateActions.loadTemplates());
  }

  openHelpDialog(): void {
    this.isHelpDialogOpen.set(true); // Mở hộp thoại hướng dẫn [1]
  }

  closeHelpDialog(): void {
    this.isHelpDialogOpen.set(false); // Đóng hộp thoại hướng dẫn [1]
  }

  openCreateModal(): void {
    this.tenantId = '';
    this.reportCode = '';
    this.templateId = '';
    this.schemaFields = []; // Làm trống danh sách chờ nạp tự động từ JRXML khi chọn mẫu

    this.complexity = 'MEDIUM';
    this.subReportCount = 0;
    this.resultTtlSeconds = 86400;
    this.defaultWebhookUrl = '';
    this.useKafkaTopic = false;
    this.defaultKafkaTopic = '';
    this.allowPolling = true;
    this.availableFormats = ['PDF', 'XLSX', 'HTML'];
    this.pipelineSteps = []; // Reset chuỗi xử lý hậu kỳ

    this.isCreateModalOpen.set(true);
  }

  closeCreateModal(): void {
    this.isCreateModalOpen.set(false);
  }

  // Tự động quét và lọc động định dạng hỗ trợ khi chọn Template
  onTemplateChange(): void {
    if (!this.templateId) {
      this.schemaFields = [];
      this.availableFormats = ['PDF', 'XLSX', 'HTML'];
      return;
    }

    // 1. Thực hiện truy vấn danh sách template đang có trong Store để lấy thuộc tính formats hỗ trợ
    let selectedTemp: any = null;
    this.templates$.subscribe(list => {
      selectedTemp = list.find(t => t.id === this.templateId);
    }).unsubscribe();

    if (selectedTemp && selectedTemp.outputFormatsSupported) {
      this.availableFormats = selectedTemp.outputFormatsSupported;
      // Khóa an toàn: Nếu định dạng cũ không nằm trong danh sách hỗ trợ, tự động chuyển về định dạng đầu tiên hỗ trợ
      if (!this.availableFormats.includes(this.defaultFormat)) {
        this.defaultFormat = this.availableFormats[0] || 'PDF';
      }
    } else {
      this.availableFormats = ['PDF', 'XLSX', 'HTML'];
    }

    // 2. Gọi API lấy danh sách tham số động từ JRXML
    this.templatesService.getTemplateParameters(this.templateId).subscribe({
      next: (parameters) => {
        this.schemaFields = parameters.map(p => ({
          name: p.name,
          type: p.jsonType as any, // string, number, boolean, date...
          required: true,          // Mặc định cài đặt bắt buộc nhập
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

  // Quản lý các bước xử lý hậu kỳ (Pipeline Steps Builder)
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
    // Tự động gán cấu hình mặc định tương ứng với loại Processor được chọn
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

      // Ánh xạ ngược Schema kèm theo Source, InjectedKey và Pattern
      const mappedSchema: any[] = this.schemaFields.map(f => ({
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

      // Dispatch action tạo mới định nghĩa kèm cấu hình phân phối mặc định và chuỗi Pipeline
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
        // Ép kiểu chuyển đổi cấu hình pipeline động lưu trữ dạng JSONB
        ...({ deliveryPipeline: this.useKafkaTopic ? null : this.pipelineSteps }) as any
      }));
      this.closeCreateModal();
    }
  }

  onPublish(id: string, versionId: string): void {
    if (confirm('Are you sure you want to publish this version layout to ACTIVE?')) {
      this.store.dispatch(ReportDefinitionActions.publishVersion({ id, versionId }));
    }
  }
}