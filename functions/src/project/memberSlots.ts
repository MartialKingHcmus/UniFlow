import { check, id, text } from "./validation";

export interface MemberSlot {
  id: string;
  name: string;
  role: "MEMBER" | "LEADER";
  memberUid: string | null;
}

export function readSlots(value: unknown): MemberSlot[] {
  return Array.isArray(value) ? value as MemberSlot[] : [];
}

export function slotDetails(value: { name?: unknown; role?: unknown }): Pick<MemberSlot, "name" | "role"> {
  const name = text(value.name ?? "", "Placeholder name", 80, true);
  const role = value.role ?? "MEMBER";
  check(role === "MEMBER" || role === "LEADER", "Invalid placeholder role");
  return { name, role };
}

export function initialSlots(value: unknown, limit = 29): MemberSlot[] {
  if (value == null) return [];
  check(Array.isArray(value) && value.length <= limit, `Use up to ${limit} member placeholders`);
  return value.map((entry, index) => {
    check(entry && typeof entry === "object" && !Array.isArray(entry), "Invalid member placeholder");
    return { id: `slot-${index + 1}`, ...slotDetails(entry), memberUid: null };
  });
}

export function taskAssignee(task: { assigneeSlotId?: unknown; assigneeUid?: unknown }, slots: MemberSlot[]) {
  return task.assigneeSlotId
    ? slots.find(slot => slot.id === task.assigneeSlotId)?.memberUid ?? null
    : task.assigneeUid ?? null;
}

export function taskAssignment(input: { assigneeUid?: unknown; assigneeSlotId?: unknown }, slots: MemberSlot[], memberIds: string[]) {
  const assigneeUid = input.assigneeUid == null ? null : id(input.assigneeUid, "assigneeUid");
  const assigneeSlotId = input.assigneeSlotId == null ? null : id(input.assigneeSlotId, "assigneeSlotId");
  check(!assigneeSlotId || !assigneeUid, "Choose a member or a placeholder");
  check(!assigneeSlotId || slots.some(slot => slot.id === assigneeSlotId), "Placeholder is unavailable");
  check(!assigneeUid || memberIds.includes(assigneeUid), "Assignee must be a project member");
  return { assigneeUid, ...(assigneeSlotId ? { assigneeSlotId } : {}) };
}
