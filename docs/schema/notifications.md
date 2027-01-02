# Core — notifications

Proposed `users/{uid}/notifications/{notificationId}`: `type:string`, `entityId:string`, `eventId:string`, `createdAt:Timestamp`, `readAt:Timestamp|null`. Owner read; server create desired, client may update readAt after rule tests. Current broad user rules do not enforce this, so this contract remains partial. FCM is a hint; Firestore record is durable. Never include grades or private document contents in lock screen payloads.
