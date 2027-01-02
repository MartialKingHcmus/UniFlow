import { interval, list, object } from "./p1Validation";
import { check, text } from "./validation";

type Span = { startAt: number; endAt: number };
type Window = Span & { free: boolean };
type Availability = Partial<Span> & { consented?: boolean; timeZone?: string; windows?: Window[]; intervals?: Span[] };

const hour = 3_600_000;
const quarterHour = 900_000;

export function meetingTimeZone(value: unknown): string {
  const zone = text(value ?? "Asia/Ho_Chi_Minh", "Time zone", 80);
  try { return new Intl.DateTimeFormat("en", { timeZone: zone }).resolvedOptions().timeZone; }
  catch { check(false, "Invalid meeting time zone"); }
}

function localClock(zone: string) {
  const format = new Intl.DateTimeFormat("en-GB", { timeZone: zone, hourCycle: "h23",
    year: "numeric", month: "2-digit", day: "2-digit", hour: "2-digit" });
  return (at: number) => {
    const parts = Object.fromEntries(format.formatToParts(at).map(part => [part.type, part.value]));
    return { day: parts.year + parts.month + parts.day, hour: Number(parts.hour) };
  };
}

export function availabilityWindows(value: unknown, zone: string): Window[] {
  const clock = localClock(zone);
  return list(value, 30).map(raw => {
    const row = object(raw);
    const span = interval(row);
    check(typeof row.free === "boolean", "Choose free or busy");
    if (row.free) check(clock(span.startAt).day === clock(span.endAt - 1).day, "Free hours must be within one local day");
    return { ...span, free: row.free };
  });
}

export const overlaps = (a: Span, b: Span) => a.startAt < b.endAt && a.endAt > b.startAt;

function covers(intervals: Span[], span: Span) {
  let cursor = span.startAt;
  for (const item of intervals) {
    if (item.startAt > cursor) break;
    cursor = Math.max(cursor, item.endAt);
    if (cursor >= span.endAt) return true;
  }
  return false;
}

function isFreeForDay(span: Span, windows: Window[], clock: ReturnType<typeof localClock>): boolean {
  const day = clock(span.startAt).day;
  const lastDay = clock(span.endAt - 1).day;
  if (lastDay !== day) {
    let low = span.startAt + 1, high = span.endAt - 1;
    while (low < high) {
      const middle = low + Math.floor((high - low) / 2);
      if (clock(middle).day === day) low = middle + 1;
      else high = middle;
    }
    return isFreeForDay({ ...span, endAt: low }, windows, clock) && isFreeForDay({ ...span, startAt: low }, windows, clock);
  }
  const free = windows.filter(item => item.free && clock(item.startAt).day === day);
  return !free.length || covers(free, span);
}

export function meetingCalendar(availability: Availability[], zone: string, booked: Span[]) {
  const profiles = availability.map(record => {
    const clock = localClock(meetingTimeZone(record.timeZone ?? zone));
    const windowData = record.consented && Array.isArray(record.windows) ? record.windows : null;
    const windows = (windowData ?? []).slice().sort((a, b) => a.startAt - b.startAt);
    const legacy = record.consented && windowData == null
        && typeof record.startAt === "number" && typeof record.endAt === "number"
      ? { startAt: record.startAt, endAt: record.endAt } : null;
    const intervals = (record.intervals ?? []).slice().sort((a, b) => a.startAt - b.startAt);
    return {
      clock, windows, legacy, intervals,
      canAttend(span: Span) {
        if (windows.some(item => !item.free && overlaps(item, span))) return false;
        if (!isFreeForDay(span, windows, clock)) return false;
        return !legacy || !overlaps(legacy, span) || covers(intervals, {
          startAt: Math.max(span.startAt, legacy.startAt), endAt: Math.min(span.endAt, legacy.endAt)
        });
      }
    };
  });
  const meetingClock = localClock(zone);
  const awake = (span: Span, clock: ReturnType<typeof localClock>) => {
    const start = clock(span.startAt), end = clock(span.endAt - 1);
    return start.day === end.day && start.hour >= 7;
  };
  const hasConflict = (span: Span) => booked.some(item => overlaps(item, span)) || profiles.some(member => !member.canAttend(span));
  return {
    hasConflict,
    next(from: number, to: number, duration: number): Span | null {
      if (duration <= 0 || duration > 12 * hour || from + duration > to) return null;
      const candidates = new Set<number>([from]);
      for (let at = Math.ceil(from / quarterHour) * quarterHour; at + duration <= to; at += quarterHour) candidates.add(at);
      for (const item of booked) candidates.add(item.endAt);
      for (const member of profiles) {
        for (const span of [...member.windows, ...member.intervals, ...(member.legacy == null ? [] : [member.legacy])]) {
          candidates.add(span.startAt);
          candidates.add(span.endAt);
        }
      }
      for (const startAt of [...candidates].sort((a, b) => a - b)) {
        if (startAt < from || startAt + duration > to) continue;
        const span = { startAt, endAt: startAt + duration };
        if (awake(span, meetingClock) && profiles.every(member => awake(span, member.clock)) && !hasConflict(span)) return span;
      }
      return null;
    }
  };
}
