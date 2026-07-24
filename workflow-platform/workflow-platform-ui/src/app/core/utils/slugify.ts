/**
 * Chuyển display name sang slug thân thiện URL/DNS.
 * - Bá» dáº¥u tiáº¿ng Viá»‡t
 * - Lowercase
 * - Thay ký tự không phải a-z0-9 bằng hyphen
 * - Trim hyphen 2 đầu
 */
export function slugify(input: string): string {
  if (!input) return "";
  return input
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/Ä‘/gi, "d")
    .toLowerCase()
    .trim()
    .replace(/[^a-z0-9]+/g, "-")
    .replace(/^-+|-+$/g, "");
}