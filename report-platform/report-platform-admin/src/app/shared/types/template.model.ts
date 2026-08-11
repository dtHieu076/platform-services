export type OutputFormat = 'PDF' | 'XLSX' | 'HTML';

export interface ReportTemplate {
  id: string;
  tenantId: string;
  tenantCode?: string;
  fileStorageKey: string;
  jrxmlChecksum: string;
  compiledCacheKey?: string;
  outputFormatsSupported: OutputFormat[];
  createdAt: string;
  versions?: any[];
}