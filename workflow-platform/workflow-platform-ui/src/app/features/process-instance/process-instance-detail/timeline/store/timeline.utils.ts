export function formatDuration(ms: number | null | undefined): string {
  if (ms == null) return '—';
  if (ms < 1000) return `${ms} ms`;
  if (ms < 60_000) return `${(ms / 1000).toFixed(2)} s`;
  return `${(ms / 60_000).toFixed(2)} min`;
}

export function variableCount(vars: Record<string, unknown> | null | undefined): number {
  if (!vars) return 0;
  return Object.keys(vars).length;
}
