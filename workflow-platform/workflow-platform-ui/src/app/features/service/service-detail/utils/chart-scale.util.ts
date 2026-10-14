/**
 * Kết quả scale cho trục Y của chart.
 * - min/max đã được "nice" (làm tròn lên mốc chia đẹp).
 * - ticks là các mốc chia đều từ min đến max.
 */
export interface NiceScale {
  readonly min: number;
  readonly max: number;
  readonly ticks: readonly number[];
}

/**
 * Sinh scale "nice" cho trục Y.
 *
 * Ví dụ:
 *   niceScale(0, 12847, 4) → { min: 0, max: 15000, ticks: [0, 5000, 10000, 15000] }
 *   niceScale(0, 0.992, 4) → { min: 0, max: 1, ticks: [0, 0.25, 0.5, 0.75, 1] }
 *
 * - Nếu min === max → mở rộng quanh giá trị đó để tránh chia cho 0.
 * - Nếu min < 0 → giữ nguyên dấu (dùng cho chart có baseline 0).
 */
export function niceScale(minValue: number, maxValue: number, tickCount = 4): NiceScale {
  let min = Number.isFinite(minValue) ? minValue : 0;
  let max = Number.isFinite(maxValue) ? maxValue : 0;

  if (min === max) {
    if (max === 0) {
      return { min: 0, max: 1, ticks: buildTicks(0, 1, tickCount) };
    }
    const padding = Math.abs(max) * 0.1;
    min = max - padding;
    max = max + padding;
  }

  if (min > max) {
    [min, max] = [max, min];
  }

  const range = niceNum(max - min, false);
  const step = niceNum(range / Math.max(1, tickCount - 1), true);
  const niceMin = Math.floor(min / step) * step;
  const niceMax = Math.ceil(max / step) * step;

  return {
    min: niceMin,
    max: niceMax,
    ticks: buildTicks(niceMin, niceMax, tickCount),
  };
}

/**
 * Map giá trị thô sang tọa độ Y trong viewport.
 * Viewport dùng hệ tọa độ SVG (y tăng xuống dưới), nên giá trị max → y = topPad,
 * giá trị min → y = height - bottomPad.
 */
export function projectY(value: number, scale: NiceScale, height: number, topPad = 0, bottomPad = 0): number {
  const usable = height - topPad - bottomPad;
  if (usable <= 0) return topPad;

  const span = scale.max - scale.min;
  if (span <= 0) return topPad + usable;

  const ratio = (value - scale.min) / span;
  const clamped = Math.max(0, Math.min(1, ratio));
  return topPad + (1 - clamped) * usable;
}

/**
 * Map index của điểm dữ liệu sang tọa độ X trong viewport.
 * Nếu chỉ có 1 điểm → đặt ở giữa.
 */
export function projectX(index: number, total: number, width: number, leftPad = 0, rightPad = 0): number {
  const usable = width - leftPad - rightPad;
  if (usable <= 0) return leftPad;
  if (total <= 1) return leftPad + usable / 2;

  const step = usable / (total - 1);
  return leftPad + index * step;
}

// ============================================================
// PRIVATE
// ============================================================

function niceNum(value: number, round: boolean): number {
  if (value <= 0) return 1;
  const exponent = Math.floor(Math.log10(value));
  const fraction = value / Math.pow(10, exponent);
  let niceFraction: number;

  if (round) {
    if (fraction < 1.5) niceFraction = 1;
    else if (fraction < 3) niceFraction = 2;
    else if (fraction < 7) niceFraction = 5;
    else niceFraction = 10;
  } else {
    if (fraction <= 1) niceFraction = 1;
    else if (fraction <= 2) niceFraction = 2;
    else if (fraction <= 5) niceFraction = 5;
    else niceFraction = 10;
  }

  return niceFraction * Math.pow(10, exponent);
}

function buildTicks(min: number, max: number, tickCount: number): number[] {
  const span = max - min;
  if (span <= 0 || tickCount < 2) return [min, max];

  const step = span / (tickCount - 1);
  const ticks: number[] = [];
  for (let i = 0; i < tickCount; i++) {
    ticks.push(min + i * step);
  }
  return ticks;
}
