import { ReportTemplate, OutputFormat } from './template.model';
import { ProviderRegistration } from './provider.model';

export type ChannelDefault = 'SYNC' | 'ASYNC';
export type TemplateComplexity = 'LOW' | 'MEDIUM' | 'HIGH';
export type VersionStatus = 'DRAFT' | 'ACTIVE' | 'DEPRECATED';
export type ReportDefinitionStatus = 'ACTIVE' | 'INACTIVE';

export interface SchemaField {
  name: string;
  type: 'string' | 'number' | 'boolean' | 'date' | 'object' | 'array';
  required: boolean;
  deprecatedSinceVersion?: string;
  description?: string;
}

export interface ReportDefinitionVersion {
  id: string;
  reportDefinitionId: string;
  versionNumber: string;
  schemaJson: SchemaField[];
  templateId: string;
  template?: ReportTemplate;
  channelDefault?: ChannelDefault;
  templateComplexity: TemplateComplexity;
  subReportCount: number;
  providerRegistrationId?: string;
  providerRegistration?: ProviderRegistration;
  defaultOutputFormat: OutputFormat;
  resultTtlSeconds?: number;
  status: VersionStatus;
  createdAt: string;
  publishedAt?: string;
}

export interface ReportDefinition {
  id: string;
  tenantId: string;
  tenantCode?: string;
  reportCode: string;
  status: ReportDefinitionStatus;
  currentActiveVersionId?: string;
  currentActiveVersion?: ReportDefinitionVersion;
  firstVersion?: ReportDefinitionVersion;
  createdAt: string;
  updatedAt: string;
}