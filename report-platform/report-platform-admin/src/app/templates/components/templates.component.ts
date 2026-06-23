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
import { OutputFormat } from '../../shared/types/template.model';

@Component({
  selector: 'app-templates',
  standalone: true,
  imports: [CommonModule, FormsModule, TranslocoModule],
  templateUrl: './templates.component.html'
})
export class TemplatesComponent implements OnInit {
  private store = inject(Store);
  private sanitizer = inject(DomSanitizer);

  templates$ = this.store.select(templatesFeature.selectTemplates);
  status$ = this.store.select(templatesFeature.selectStatus);
  error$ = this.store.select(templatesFeature.selectError);
  tenants$ = this.store.select(tenantsFeature.selectTenants);

  isUploadModalOpen = signal(false);
  isTestRenderModalOpen = signal(false);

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

  openTestRender(templateId: string): void {
    this.testTemplateId = templateId;
    this.previewUrl.set(null);
    this.isTestRenderModalOpen.set(true);
  }

  closeTestRender(): void { this.isTestRenderModalOpen.set(false); }

  submitTestRender(): void {
    try {
      const parsedData = JSON.parse(this.sampleDataJson);
      this.store.dispatch(TemplateActions.testRender({
        id: this.testTemplateId,
        sampleData: parsedData,
        outputFormat: this.testFormat
      }));
      setTimeout(() => {
        const safeUrl = this.sanitizer.bypassSecurityTrustResourceUrl('https://www.w3.org/WAI/ER/tests/xhtml/testfiles/resources/pdf/dummy.pdf');
        this.previewUrl.set(safeUrl);
      }, 500);
    } catch (e) {
      alert('Dá»¯ liá»‡u máº«u JSON khÃ´ng Ä‘Ãºng Ä‘á»‹nh dáº¡ng!');
    }
  }
}
