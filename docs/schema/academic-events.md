# TV1 — events and free/busy

`users/{uid}/events/{eventId}`: required `type:CLASS|EXAM|DEADLINE|MEETING|OPPORTUNITY`, `title:string`, `startAt:Timestamp`, `endAt:Timestamp`, `timezone:string`; optional `courseId:string|null`, `sourceType:string|null`, `sourceId:string|null`. Owner read/write. Validate start < end. Source pair prevents duplicate imported events.

AvailabilityRepository returns `BusyInterval(startEpochMs,endEpochMs)`, `complete:boolean`, `consented:boolean`. TV3 may receive only intervals, never course titles or rooms. Missing consent/data = UNKNOWN, never free. Example: `{"intervals":[],"complete":false,"consented":false}`.
