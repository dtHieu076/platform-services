import { ServiceMetricsResponse } from './serviceMetricsResponse';
import { ServiceMetricsSummary, EMPTY_SERVICE_METRICS_SUMMARY } from './serviceMetricsSummary';
import { ServiceMetricsComparison, EMPTY_SERVICE_METRICS_COMPARISON } from './serviceMetricsComparison';
import { MetricsGranularity } from './metricsGranularity';

/**
 * Response của GET /api/v1/services/{id}/metrics/range.
 *
 * - items        : dữ liệu theo granularity đã chọn
 * - previousItems: cùng range lùi về trước (rỗng nếu comparePrevious=false)
 * - summary      : tổng hợp items + sparkline arrays
 * - comparison   : delta % so với previousItems
 */
export interface ServiceMetricsRangeResponse {
  readonly from: string; // ISO instant
  readonly to: string; // ISO instant
  readonly granularity: MetricsGranularity;
  readonly items: readonly ServiceMetricsResponse[];
  readonly previousItems: readonly ServiceMetricsResponse[];
  readonly summary: ServiceMetricsSummary;
  readonly comparison: ServiceMetricsComparison;
}

export const EMPTY_SERVICE_METRICS_RANGE: ServiceMetricsRangeResponse = {
  from: '',
  to: '',
  granularity: 'day',
  items: [],
  previousItems: [],
  summary: EMPTY_SERVICE_METRICS_SUMMARY,
  comparison: EMPTY_SERVICE_METRICS_COMPARISON,
};
