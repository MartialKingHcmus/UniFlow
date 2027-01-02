import { HttpsError } from "firebase-functions/v2/https";

export function check(value: unknown, message: string): asserts value {
  if (!value) throw new HttpsError("invalid-argument", message);
}
export function text(value: unknown, name: string, max = 200, optional = false): string {
  check(typeof value === "string", `${name} must be text`);
  const result = value.trim();
  check((optional || result.length > 0) && result.length <= max, `${name} has invalid length`);
  check(!/[\u0000-\u0008\u000b\u000c\u000e-\u001f\u007f]/.test(result), `${name} contains control characters`);
  check([...result].every(c => { const point = c.codePointAt(0)!; return point < 0xd800 || point > 0xdfff; }), `${name} contains invalid Unicode`);
  check(optional || result.replace(/[\s\p{Cf}]/gu, "").length > 0, `${name} must contain visible text`);
  return result;
}
export function id(value: unknown, name = "id"): string {
  check(typeof value === "string" && /^[A-Za-z0-9_-]{1,128}$/.test(value), `Invalid ${name}`);
  return value;
}
export function date(value: unknown): number | null {
  if (value == null) return null;
  check(typeof value === "number" && Number.isSafeInteger(value) && value >= 0 && value <= 253402300799999, "Invalid date");
  return value;
}
export function checklist(value: unknown): { title: string; done: boolean }[] {
  check(Array.isArray(value) && value.length <= 30, "Checklist supports up to 30 items");
  return value.map((item: any) => {
    check(item != null && typeof item === "object" && typeof item.done === "boolean", "Invalid checklist item");
    return { title: text(item.title, "Checklist item"), done: item.done };
  });
}
export const statuses = ["TODO", "IN_PROGRESS", "REVIEW", "DONE", "BLOCKED"];
export const priorities = ["LOW", "MEDIUM", "HIGH"];
