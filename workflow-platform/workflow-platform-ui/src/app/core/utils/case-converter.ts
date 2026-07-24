/**
 * Chuyển snake_case sang camelCase và ngược lại.
 * DÃ¹ng á»Ÿ Mapper layer để convert giữa API response (snake) vÃ  Domain model (camel).
 */
export function snakeToCamel(str: string): string {
  return str.replace(/_([a-z0-9])/g, (_m, c: string) => c.toUpperCase());
}

export function camelToSnake(str: string): string {
  return str.replace(/[A-Z]/g, (letter) => `_${letter.toLowerCase()}`);
}

export function keysToCamel<T = any>(obj: any): T {
  if (obj === null || obj === undefined) return obj;
  if (obj instanceof Date) return obj as any;
  if (Array.isArray(obj)) return obj.map(keysToCamel) as any;
  if (typeof obj !== "object") return obj;
  const result: any = {};
  for (const key of Object.keys(obj)) {
    result[snakeToCamel(key)] = keysToCamel(obj[key]);
  }
  return result as T;
}

export function keysToSnake<T = any>(obj: any): T {
  if (obj === null || obj === undefined) return obj;
  if (obj instanceof Date) return obj as any;
  if (Array.isArray(obj)) return obj.map(keysToSnake) as any;
  if (typeof obj !== "object") return obj;
  const result: any = {};
  for (const key of Object.keys(obj)) {
    result[camelToSnake(key)] = keysToSnake(obj[key]);
  }
  return result as T;
}