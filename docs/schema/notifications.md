# Core — notifications

> **Schema nền v0 (lịch sử):** Xem chuẩn hiện hành tại **[SCHEMA_V2.md](SCHEMA_V2.md)** và [UNIFLOW_ENGINEERING_V2.html#callable-migration](../UNIFLOW_ENGINEERING_V2.html#callable-migration) (trên Spark ưu tiên nhắc việc cục bộ Android `WorkManager`/`NotificationCompat`).

> **Đối chiếu 14/12/2026.** Câu mô tả broad user Rules bên dưới là ghi chú lịch sử. Rules tại snapshot TV1 và develop cho owner đọc notification và từ chối toàn bộ ghi từ client. Xem [schema đích](availability-linked-events-notifications.md#3-notifications--tv1core-coordinator), [Rules của nhánh hiện tại](../../firebase/firestore.rules) và [kiểm toán quyền](../reports/REPOSITORY_CONSISTENCY_AUDIT.md#e-security-và-firebase).

Proposed `users/{uid}/notifications/{notificationId}`: `type:string`, `entityId:string`, `eventId:string`, `createdAt:Timestamp`, `readAt:Timestamp|null`. Owner read; server create desired, client may update readAt after rule tests. Current broad user rules do not enforce this, so this contract remains partial. FCM is a hint; Firestore record is durable. Never include grades or private document contents in lock screen payloads.
