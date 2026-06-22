import { TranslocoModule } from '@jsverse/transloco';
import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Store } from '@ngrx/store';
import { ReportDefinitionActions } from '../store/report-definitions.actions';
import { reportDefinitionsFeature } from '../store/report-definitions.reducer';
import { TenantActions } from '../../tenants/store/tenants.actions';
import { tenantsFeature } from '../../tenants/store/tenants.reducer';
import { TemplateActions } from '../../templates/store/templates.actions';
import { templatesFeature } from '../../templates/store/templates.reducer';
import { SchemaField } from '../../shared/types/report-definition.model';

@Component({
  selector: 'app-report-definitions',
  standalone: true,
  imports: [CommonModule, FormsModule, TranslocoModule],
  templateUrl: './report-definitions.component.html'
})
export class ReportDefinitionsComponent implements OnInit {
  private store = inject(Store);

  definitions$ = this.store.select(reportDefinitionsFeature.selectDefinitions);
  status$ = this.store.select(reportDefinitionsFeature.selectStatus);
  error$ = this.store.select(reportDefinitionsFeature.selectError);

  tenants$ = this.store.select(tenantsFeature.selectTenants);
  templates$ = this.store.select(templatesFeature.selectTemplates);

  // Modal State Signals
  isCreateModalOpen = signal(false);

  // Form Model
  tenantId = '';
  reportCode = '';
  templateId = '';
  complexity: 'LOW'|'MEDIUM'|'HIGH' = 'MEDIUM';
  defaultFormat = 'PDF';
  
  // Dynamic Schema Builder Fields
  schemaFields: SchemaField[] = [{ name: 'month', type: 'string', required: true, description: 'ISO format YYYY-MM' }];

  ngOnInit(): void {
    this.store.dispatch(ReportDefinitionActions.loadDefinitions());
    this.store.dispatch(TenantActions.loadTenants());
    this.store.dispatch(TemplateActions.loadTemplates());
  }

  openCreateModal(): void {
    this.tenantId = '';
    this.reportCode = '';
    this.templateId = '';
    this.schemaFields = [{ name: 'month', type: 'string', required: true, description: '' }];
    this.isCreateModalOpen.set(true);
  }

  closeCreateModal(): void {
    this.isCreateModalOpen.set(false);
  }

  addSchemaField(): void {
    this.schemaFields.push({ name: '', type: 'string', required: true, description: '' });
  }

  removeSchemaField(index: number): void {
    this.schemaFields.splice(index, 1);
  }

  submitCreate(): void {
    if (this.tenantId && this.reportCode && this.templateId && this.schemaFields.length > 0) {
      this.store.dispatch(ReportDefinitionActions.createDefinition({
        tenantId: this.tenantId,
        reportCode: this.reportCode.toUpperCase().trim(),
        templateId: this.templateId,
        schema: this.schemaFields,
        complexity: this.complexity,
        defaultFormat: this.defaultFormat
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

