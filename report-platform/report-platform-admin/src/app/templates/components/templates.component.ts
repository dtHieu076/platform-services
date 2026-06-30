import { TranslocoModule } from '@jsverse/transloco';
import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { DomSanitizer, SafeResourceUrl } from '@angular/platform-browser';
import { TemplateActions } from '../store/templates.actions';
import { templatesFeature } from '../store/templates.reducer';
import { TenantActions } from '../../tenants/store/tenants.actions';
import { tenantsFeature } from '../../tenants/store/tenants.reducer';
import { OutputFormat, ReportTemplate } from '../../shared/types/template.model';
import { TemplatesService } from '../services/templates.service';

@Component({
  selector: 'app-templates',
  standalone: true,
  imports: [CommonModule, FormsModule, TranslocoModule],
  templateUrl: './templates.component.html'
})
export class TemplatesComponent implements OnInit {
  private store = inject(Store);
  private sanitizer = inject(DomSanitizer);
  private templatesService = inject(TemplatesService);

  templates$ = this.store.select(templatesFeature.selectTemplates);
  status$ = this.store.select(templatesFeature.selectStatus);
  error$ = this.store.select(templatesFeature.selectError);
  tenants$ = this.store.select(tenantsFeature.selectTenants);

  isUploadModalOpen = signal(false);
  isTestRenderModalOpen = signal(false);

  currentTemplate = signal<ReportTemplate | null>(null);

  tenantId = '';
  selectedFile: File | null = null;
  supportedFormats: OutputFormat[] = ['PDF'];
  allFormats: OutputFormat[] = ['PDF', 'XLSX', 'HTML'];

  testTemplateId = '';
  sampleDataJson = '{\n  "month": "2026-06",\n  "region": "VN-HCM"\n}';
  testFormat = 'PDF';
  previewUrl = signal<SafeResourceUrl | null>(null);

  ngOnInit(): void {
    this.store.dispatch(TemplateActions.loadTemplates());
    this.store.dispatch(TenantActions.loadTenants());
  }

  openUploadModal(): void {
    this.tenantId = '';
    this.selectedFile = null;
    this.supportedFormats = ['PDF'];
    this.isUploadModalOpen.set(true);
  }

  closeUploadModal(): void { this.isUploadModalOpen.set(false); }

  openTestRender(template: ReportTemplate): void {
    this.currentTemplate.set(template);
    this.testTemplateId = template.id;
    this.previewUrl.set(null);
    this.isTestRenderModalOpen.set(true);

    if (template.outputFormatsSupported && template.outputFormatsSupported.length > 0) {
      this.testFormat = template.outputFormatsSupported[0];
    } else {
      this.testFormat = 'PDF';
    }
  }

  closeTestRender(): void { this.isTestRenderModalOpen.set(false); }
  onFileSelected(event: any): void {
    const file = event.target.files[0];
    if (file) this.selectedFile = file;
  }

  toggleFormat(format: OutputFormat): void {
    if (this.supportedFormats.includes(format)) {
      this.supportedFormats = this.supportedFormats.filter(f => f !== format);
    } else {
      this.supportedFormats = [...this.supportedFormats, format];
    }
  }

  submitUpload(): void {
    if (this.tenantId && this.selectedFile && this.supportedFormats.length > 0) {
      this.store.dispatch(TemplateActions.uploadTemplate({
        tenantId: this.tenantId,
        file: this.selectedFile,
        formats: this.supportedFormats
      }));
      this.closeUploadModal();
    }
  }

  // BỔ SUNG: Hàm xử lý kích hoạt xóa mẫu JRXML trực tiếp từ bảng giao diện
  onDeleteTemplate(id: string): void {
    if (confirm('Bạn chắc chắn muốn xóa vĩnh viễn mẫu thiết kế báo cáo (JRXML) này chứ? Mọi định nghĩa báo cáo tham chiếu tới mẫu này có thể gặp lỗi.')) {
      this.store.dispatch(TemplateActions.deleteTemplate({ id }));
    }
  }

  submitTestRender(triggerDownload: boolean = false): void {
    try {
      const parsedData = JSON.parse(this.sampleDataJson);

      console.log(`[DIAGNOSTIC] submitTestRender gọi với triggerDownload = ${triggerDownload}`);

      this.templatesService.testRender(this.testTemplateId, parsedData, this.testFormat).subscribe({
        next: (res) => {
          const safeUrl = this.sanitizer.bypassSecurityTrustResourceUrl(res.previewUrl);
          this.previewUrl.set(safeUrl);

          console.log(`[DIAGNOSTIC] Đã nhận phản hồi API. Trạng thái triggerDownload hiện tại = ${triggerDownload}`);

          if (triggerDownload) {
            console.log(`[DIAGNOSTIC] Kích hoạt tải tệp tin xuống máy qua giả lập thẻ <a>`);

            const link = document.createElement('a');
            link.href = res.previewUrl;
            link.target = '_blank';
            link.setAttribute('download', `preview-${this.testTemplateId}.${this.testFormat.toLowerCase()}`);
            document.body.appendChild(link);
            link.click();
            document.body.removeChild(link);
          }
        },
        error: (err) => {
          alert('Lỗi biên dịch hoặc kết xuất từ Backend: ' + (err.message || 'Engine Error'));
        }
      });
    } catch (e) {
      alert('Dữ liệu mẫu JSON không đúng định dạng!');
    }
  }
}