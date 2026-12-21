import { initialSlots } from "./memberSlots";
import { list, object } from "./p1Validation";
import { check, date, text } from "./validation";
import { ProjectTemplateId, projectTemplate, templateLocale, templateStarters } from "./projectTemplates";

const weekMs = 7 * 86_400_000;
export const maxBlueprintWeeks = 52;
export const maxBlueprintTasksPerWeek = 6;
export const minimumBlueprintTasks = (weeks: number) => weeks <= 12 ? 3 : 1;
export const blueprintTaskLimit = (weeks: number) => weeks <= 12 ? maxBlueprintTasksPerWeek : 4;

export function blueprintDates(startAt: number, deadlineAt: number, template: ProjectTemplateId = "standard", locale: "en" | "vi" = "en") {
  const duration = deadlineAt - startAt, weeks = Math.ceil(duration / weekMs);
  check(weeks >= 1 && weeks <= maxBlueprintWeeks, "AI planning supports a future deadline up to 52 weeks away");
  const phases = template === "waterfall" ? templateStarters(template, locale) : [];
  const count = Math.max(weeks, phases.length);
  const boundary = (index: number) => startAt + (phases.length
    ? Math.floor(duration * index / count)
    : Math.min(duration, index * weekMs));
  return Array.from({ length: count }, (_, index) => {
    const from = boundary(index), dueAt = boundary(index + 1);
    const meetingStart = from + Math.floor((dueAt - from) / 2);
    const meetingEnd = Math.min(dueAt, meetingStart + 30 * 60_000);
    check(meetingStart > from && meetingEnd > meetingStart, "Choose a later project deadline");
    if (!phases.length) return { dueAt, meetingStart, meetingEnd };
    const phaseIndex = Math.floor(index * phases.length / count);
    const phaseEnd = Math.ceil((phaseIndex + 1) * count / phases.length);
    return { dueAt, meetingStart, meetingEnd, phaseIndex, phaseTitle: phases[phaseIndex].title, phaseDueAt: boundary(phaseEnd) };
  });
}

export function blueprintTeamSize(value: unknown): number {
  check(typeof value === "number" && Number.isInteger(value) && value >= 1 && value <= 30, "Choose a team of 1–30 people, including the owner");
  return value;
}

export function blueprintContent(value: unknown, teamSize: number, numberOfWeeks: number) {
  const plan = object(value);
  const slots = initialSlots(plan.slots);
  check(slots.length === teamSize - 1, "The draft must provide one placeholder per additional member");
  const weeks = list(plan.weeks, maxBlueprintWeeks);
  check(weeks.length === numberOfWeeks, "The draft must cover every week through the deadline");
  return {
    slots,
    weeks: weeks.map(value => {
      const week = object(value);
      const tasks = list(week.tasks, blueprintTaskLimit(numberOfWeeks));
      check(tasks.length > 0, "Add at least one task in each week");
      return {
        milestone: text(week.milestone, "Milestone"),
        meetingTitle: text(week.meetingTitle, "Meeting title"),
        purpose: text(week.purpose, "Meeting purpose", 600),
        tasks: tasks.map(value => {
          const task = object(value);
          check(typeof task.assignee === "number" && Number.isInteger(task.assignee) && task.assignee >= 0 && task.assignee < teamSize,
            "Assign the task to the owner or an available placeholder");
          check(typeof task.hours === "number" && Number.isFinite(task.hours) && task.hours >= 0 && task.hours <= 1000, "Invalid estimated hours");
          return { title: text(task.title, "Task title"), description: text(task.description ?? "", "Task description", 1200, true),
            assignee: task.assignee, estimatedHours: task.hours, checklist: list(task.checklist ?? [], 6).map(title =>
              ({ title: text(title, "Checklist step"), done: false })) };
        })
      };
    })
  };
}

export function blueprintCommit(raw: unknown, deadlineAt: number, now: number, template: ProjectTemplateId = "standard", locale: "en" | "vi" = "en") {
  const input = object(raw);
  check(input.confirmed === true, "Review and confirm the AI plan before creating the project");
  check(projectTemplate(input.templateId) === template && (template === "standard" || templateLocale(input.templateLocale) === locale),
    "Generate a fresh AI plan for the selected template");
  const startAt = date(input.startAt);
  check(startAt != null && startAt <= now && startAt >= now - 86_400_000 && deadlineAt > now, "This draft expired. Generate a fresh plan.");
  const dates = blueprintDates(startAt, deadlineAt, template, locale);
  check(dates.every(week => week.meetingStart > now), "A proposed meeting already started. Generate a fresh plan.");
  const plan = blueprintContent(input, blueprintTeamSize(input.teamSize), dates.length);
  const ownerRole = input.ownerRole == null ? null : text(input.ownerRole, "Owner's project role", 80);
  const slots = ownerRole == null ? plan.slots : [{ id: "slot-owner", name: ownerRole, role: "MEMBER" as const, memberUid: null }, ...plan.slots];
  const ownerSlotId = input.ownerSlotId ?? (ownerRole == null ? null : "slot-owner");
  check(ownerSlotId == null || slots.some(slot => slot.id === ownerSlotId), "Choose a valid owner placeholder");
  return {
    slots, ownerSlotId, ownerRole,
    weeks: plan.weeks.map((week, index) => ({ ...week, ...dates[index] }))
  };
}
