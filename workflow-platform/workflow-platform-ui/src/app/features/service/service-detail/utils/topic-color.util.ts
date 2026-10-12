const TOPIC_PALETTE = [
  '#2563eb', // blue
  '#7c3aed', // purple
  '#059669', // green
  '#dc2626', // red
  '#d97706', // amber
  '#0891b2', // cyan
];

export function topicColor(topicName: string | null | undefined): string {
  if (!topicName) return '#94a3b8';
  let hash = 0;
  for (let i = 0; i < topicName.length; i++) {
    hash = ((hash << 5) - hash + topicName.charCodeAt(i)) | 0;
  }
  return TOPIC_PALETTE[Math.abs(hash) % TOPIC_PALETTE.length];
}
