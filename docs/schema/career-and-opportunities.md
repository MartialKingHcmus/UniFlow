# TV5 — opportunities and applications

`opportunities/{opportunityId}`: required `title:string`, `sourceUrl:string`, `status:PENDING_REVIEW|APPROVED|REJECTED`, `createdAt:Timestamp`; optional `deadlineDate:YYYY-MM-DD|null`, `sourceId:string|null`, `externalId:string|null`. Public read only APPROVED; server writes. Deduplicate by source/external ID or canonical URL; advance cursor after persist.

`users/{uid}/applications/{applicationId}`: required `opportunityId:string`, `status:SAVED|PREPARING|SUBMITTED|CLOSED`, `createdAt:Timestamp`; optional `checklist:array`, `submittedAt:Timestamp|null`. Owner only. Eligibility enum: ELIGIBLE|INELIGIBLE|UNKNOWN; missing data = UNKNOWN. Career goals and portfolio remain owner-private. TV1 gets only user-selected linked events.
