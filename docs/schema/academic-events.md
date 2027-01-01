# TV1 — events and free/busy

> **Schema nền v0 (lịch sử):** Chuẩn hiện hành xem **[SCHEMA_V2.md](SCHEMA_V2.md)** (TV1 `01–05`, bổ sung `exceptions`, `externalSources/externalEvents`, `studyBlocks` và `complete` flag). Xem thêm [TV1](../../members/tv1-academic.html#scope-update).

`users/{uid}/events/{eventId}`: required `type:CLASS|EXAM|DEADLINE|MEETING|OPPORTUNITY`, `title:string`, `startAt:Timestamp`, `endAt:Timestamp`, `timezone:string`; optional `courseId:string|null`, `sourceType:string|null`, `sourceId:string|null`. Owner read/write. Validate start < end. Source pair prevents duplicate imported events.

AvailabilityRepository returns `BusyInterval(startEpochMs,endEpochMs)`, `complete:boolean`, `consented:boolean`. TV3 may receive only intervals, never course titles or rooms. Missing consent/data = UNKNOWN, never free. Example: `{"intervals":[],"complete":false,"consented":false}`.
