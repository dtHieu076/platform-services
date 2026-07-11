/**
 * Chuyá»ƒn display name sang slug thÃ¢n thiá»‡n URL/DNS.
 * - Bá» dáº¥u tiáº¿ng Viá»‡t
 * - Lowercase
 * - Thay kÃ½ tá»± khÃ´ng pháº£i a-z0-9 báº±ng hyphen
 * - Trim hyphen 2 Ä‘áº§u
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