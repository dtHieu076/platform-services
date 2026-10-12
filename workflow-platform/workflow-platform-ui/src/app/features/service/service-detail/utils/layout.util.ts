export const POD_WIDTH = 180;
export const POD_GAP = 24;
export const POD_HEIGHT = 120;

export type LiveLayoutMode = 'hierarchical' | 'grid';

const HIERARCHICAL_THRESHOLD = 6;

export function resolveLayoutMode(podCount: number, override: LiveLayoutMode | null): LiveLayoutMode {
  if (override) return override;
  return podCount <= HIERARCHICAL_THRESHOLD ? 'hierarchical' : 'grid';
}

export function computeBusWidth(podCount: number): number {
  if (podCount <= 1) return 0;
  return (podCount - 1) * (POD_WIDTH + POD_GAP);
}
