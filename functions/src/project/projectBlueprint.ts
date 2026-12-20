import { initialSlots } from "./memberSlots";
import { list, object } from "./p1Validation";
import { check, date, text } from "./validation";

const weekMs = 7 * 86_400_000;
export const maxBlueprintWeeks = 52;

export function blueprintDates(startAt: number, deadlineAt: number) {
  const count = Math.ceil((deadlineAt - startAt) / weekMs);
  check(count >= 1 && count <= maxBlueprintWeeks, "AI planning supports a future deadline up to 52 weeks away");
  return Array.from({ length: count }, (_, index) => {
    const from = startAt + index * weekMs;
    const dueAt = Math.min(deadlineAt, from + weekMs);
    const meetingStart = from + Math.floor((dueAt - from) / 2);
    const meetingEnd = Math.min(dueAt, meetingStart + 30 * 60_000);
    check(meetingStart > from && meetingEnd > meetingStart, "Choose a later project deadline");
    return { dueAt, meetingStart, meetingEnd };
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
      const tasks = list(week.tasks, 3);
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
          return { title: text(task.title, "Task title"), description: text(task.description ?? "", "Task description", 500, true),
            assignee: task.assignee, estimatedHours: task.hours };
        })
      };
    })
  };
}

export function blueprintCommit(raw: unknown, deadlineAt: number, now: number) {
  const input = object(raw);
  check(input.confirmed === true, "Review and confirm the AI plan before creating the project");
  const startAt = date(input.startAt);
  check(startAt != null && startAt <= now && startAt >= now - 86_400_000 && deadlineAt > now, "This draft expired. Generate a fresh plan.");
  const dates = blueprintDates(startAt, deadlineAt);
  check(dates.every(week => week.meetingStart > now), "A proposed meeting already started. Generate a fresh plan.");
  const plan = blueprintContent(input, blueprintTeamSize(input.teamSize), dates.length);
  return { slots: plan.slots, weeks: plan.weeks.map((week, index) => ({ ...week, ...dates[index] })) };
}
