import { check, text, id, date, checklist, priorities } from "./validation";

export function object(value: any): Record<string, any> {
  check(value && typeof value === "object" && !Array.isArray(value), "Expected an object");
  return value;
}
export function list(value: any, max = 30): any[] {
  check(Array.isArray(value) && value.length <= max, `At most ${max} items`);
  return value;
}
export function lines(value: any, max = 30): string[] {
  return list(value, max).map(v => text(v, "Item", 1000));
}
export function url(value: any, meet = false): string {
  const raw = text(value, "URL", 2048, true);
  if (!raw && meet) return "";
  let parsed: URL;
  try { parsed = new URL(raw); } catch { check(false, "Invalid HTTPS URL"); }
  check(parsed!.protocol === "https:" && !parsed!.username && !parsed!.password && !parsed!.port, "Use an HTTPS URL without credentials");
  check(!["localhost", "127.0.0.1", "[::1]"].includes(parsed!.hostname), "Public links only");
  if (meet) check(parsed!.hostname === "meet.google.com" && /^\/[a-z]{3}-[a-z]{4}-[a-z]{3}\/?$/.test(parsed!.pathname) && !parsed!.search && !parsed!.hash, "Use a Google Meet meeting link");
  return parsed!.href;
}
export function interval(value: any) {
  const v = object(value), startAt = date(v.startAt), endAt = date(v.endAt);
  check(startAt != null && endAt != null && startAt < endAt && endAt - startAt <= 12 * 3600000, "Choose a valid interval up to 12 hours");
  return { startAt, endAt };
}
export function minutes(value: any, memberIds: string[]) {
  const v = object(value);
  return { topics: lines(v.topics), openIssues: lines(v.openIssues), decisions: lines(v.decisions),
    actionItems: list(v.actionItems).map(raw => {
      const item = object(raw), assigneeUid = item.assigneeUid == null ? null : id(item.assigneeUid);
      check(assigneeUid == null || memberIds.includes(assigneeUid), "Action owner is no longer a member");
      return { title: text(item.title, "Action", 500), assigneeUid, dueAt: date(item.dueAt) };
    }) };
}
export function batch(value: any, memberIds: string[]) {
  const v = object(value);
  const milestones = list(v.milestones, 10).map(raw => {
    const m = object(raw); return { title: text(m.title, "Milestone"), dueAt: date(m.dueAt) };
  });
  const tasks = list(v.tasks, 20).map(raw => {
    const t = object(raw), assigneeUid = t.assigneeUid == null ? null : id(t.assigneeUid);
    check(assigneeUid == null || memberIds.includes(assigneeUid), "Assignee is no longer a member");
    check(typeof t.estimatedHours === "number" && Number.isFinite(t.estimatedHours) && t.estimatedHours >= 0 && t.estimatedHours <= 1000, "Invalid hours");
    const milestoneIndex = t.milestoneIndex ?? null;
    check(milestoneIndex == null || (Number.isInteger(milestoneIndex) && milestoneIndex >= 0 && milestoneIndex < milestones.length), "Invalid milestone index");
    check(priorities.includes(t.priority), "Invalid priority");
    return { title: text(t.title, "Task"), description: text(t.description ?? "", "Description", 4000, true),
      estimatedHours: t.estimatedHours, assigneeUid, dueAt: date(t.dueAt), priority: t.priority,
      checklist: checklist(t.checklist ?? []), milestoneIndex };
  });
  check(tasks.length > 0, "Add at least one task");
  check(new Set(tasks.map(t => t.title.toLocaleLowerCase())).size === tasks.length, "Duplicate task titles");
  return { tasks, milestones, requirements: lines(v.requirements ?? []), deliverables: lines(v.deliverables ?? []) };
}

const evidence = { type: "object", properties: { title: { type: "string" }, evidence: { type: "string" } }, required: ["title", "evidence"], additionalProperties: false };
const evidenceArray = { type: "array", maxItems: 20, items: evidence };
export function aiSchema(kind: "assignment" | "minutes") {
  const keys = kind === "assignment" ? ["requirements", "deliverables", "suggestedTasks", "milestones"] : ["topics", "openIssues", "decisions", "actionItems"];
  return { type: "object", properties: Object.fromEntries(keys.map(k => [k, evidenceArray])), required: keys, additionalProperties: false };
}
export function validateAiDraft(kind: "assignment" | "minutes", raw: unknown, source: string) {
  const v = object(raw), result: Record<string, {title: string; evidence: string}[]> = {};
  const keys = Object.keys(aiSchema(kind).properties);
  check(Object.keys(v).every(k => keys.includes(k)), "Unexpected AI fields");
  for (const key of keys) result[key] = list(v[key], 20).map(rawItem => {
    const item = object(rawItem), title = text(item.title, "AI title"), evidence = text(item.evidence, "Source excerpt", 1000);
    check(source.includes(evidence), "AI source excerpt does not match input");
    return { title, evidence };
  });
  return result;
}
