# Academic Rules V2 alignment candidate

Base: develop 91e025c. This changes local Rules and CI only; Cloud remains deny-all until the final manifest is approved.

## Compatibility

Legacy Deadline payloads retain priority/completed/requestId/createdAt. V2 payloads use the exact SCHEMA_V2 fields including nullable dueAt/dueDate/courseId/sourceId. Exactly one due field is populated; minutes are finite and non-negative (estimated > 0); importance is an integer 1-5; status/source enums are restricted.

V2 create starts at version 1. Updates increment by one and cannot regress updatedAt. Legacy-to-V2 migration starts at 1; V2-to-legacy downgrade is denied. No automatic data migration is performed.

Versioned events require V2 metadata and version increments; legacy unversioned timetable payloads remain compatible. CLASS allows the version field. Versioned non-CLASS payloads have a field allow-list; MAKEUP is enabled only for versioned V2 records.

Exceptions use users/{uid}/events/{eventId}/exceptions/{YYYY-MM-DD}. The existing parent must be CLASS/TIMETABLE and the date must be a real calendar date inside the effective range. CANCELLED clears overrides; MODIFIED requires a valid interval and/or nonblank room. Exact fields, typed values, bounded note/room and monotonic updatedAt are checked. Cross-UID and anonymous access are denied.

## Limits and review

Rules do not prove IANA membership or implement the V2 overnight recurrence algorithm. Occurrence weekday matching is still an application/domain responsibility. No Deadline feature/UI, projection collection, producer mutation or unrelated member package is implemented. Do not claim full V2 business acceptance.

**FEATURE_PENDING — TV1, nghiệp vụ 01.** Schema V2 retains overnight and equal-minute semantics. This PR keeps the existing rejection for those writes. The CLASS timestamp interval is capped at 26 elapsed hours to reject multi-day input and allow for offset changes. The bound does not verify IANA timezone conversion, recurrence dates, or exact agreement between local minutes and timestamps. Those remain feature work with dedicated producer and consumer tests.

TV1's local branch `feature/tv1-overnight-wip` at `e5cc267` retains the Android edits and the regression that expects 23:00–01:00 to succeed but currently receives 403. TV1 owns that regression, DST, mapper and recurrence tests. Deadline, event versions and exception field validation do not depend on interpreting overnight recurrence. No overnight consumer was found in the TV2–TV5 Android packages at this baseline.

TV1 and affected producer/consumer owners must review the compatibility policy before deployment. Keep default deny on unrelated paths; do not deploy Functions/Storage.

## Local verification

Use JDK21+ and the existing CLI:

~~~powershell
firebase.cmd emulators:exec --config firebase/firebase.json --project demo-uniflow --only auth,firestore,storage "node firebase/tests/emulator-smoke.mjs && node firebase/tests/v2-academic-rules.mjs && node firebase/tests/storage-smoke.mjs"
~~~

The CI Rules job now includes the same V2 test script. A File API Auth/Firestore integration run with Deno 2.9.10 also passed against the candidate; Storage there is an HTTP fixture, not hosted Supabase.
