import { ApplicationError } from '../../../../core/http/http-error.util';
import { OperationStatus } from '../../../../share/state/operation-status';
import { MetricsGranularityInput, MetricsPreset } from '../../models/metricsGranularity';
import { ServiceMetricsRangeResponse } from '../../models/serviceMetricsRangeResponse';

/**
 * Filter cho range query metrics.
 *
 * - `from` / `to` là ISO instant. Khi user chọn preset (7d, 30d...), FE tự tính
 *   from/to và cập nhật lại vào filter để có single source of truth.
 * - `granularity = 'auto'` → BE tự chọn theo độ dài range.
 * - `comparePrevious = true` → BE trả thêm previousItems + delta.
 */
export interface MetricsRangeFilter {
  readonly preset: MetricsPreset;
  readonly from: string;
  readonly to: string;
  readonly granularity: MetricsGranularityInput;
  readonly comparePrevious: boolean;
}

export interface MetricsRangeState {
  readonly filter: MetricsRangeFilter;
  readonly status: OperationStatus;
  readonly data: ServiceMetricsRangeResponse | null;
  readonly error: ApplicationError | null;
}

/**
 * Range mặc định: 7 ngày gần nhất, granularity auto, không so sánh.
 * `from`/`to` để rỗng — sẽ được `resolveRange` fill khi component khởi tạo.
 */
export const initialMetricsRangeFilter: MetricsRangeFilter = {
  preset: '7d',
  from: '',
  to: '',
  granularity: 'auto',
  comparePrevious: false,
};

export const initialMetricsRangeState: MetricsRangeState = {
  filter: initialMetricsRangeFilter,
  status: 'idle',
  data: null,
  error: null,
};
