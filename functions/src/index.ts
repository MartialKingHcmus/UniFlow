import { HttpsError, onCall, onRequest } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { requireAuthUid } from "./shared/validation";
export { projectCommand, createInvite, respondInvite } from "./project/commands";
export { projectP1Command, analyzeAssignment, draftMeetingMinutes, publishMeetingMinutes } from "./project/p1";
export { projectFileCommand, projectFileDownload } from "./project/files";

// Contract-only exports. They fail closed until owners implement authorization and validation.
function requireUser(uid: string | undefined): void {
  try {
    requireAuthUid(uid);
  } catch {
    throw new HttpsError("unauthenticated", "Sign in required");
  }
}
function pending(name: string) {
  return onCall((request) => {
    requireUser(request.auth?.uid);
    throw new HttpsError("unimplemented", `${name} is not implemented`);
  });
}

export const extractInformation = pending("extractInformation");
export const documentAssistant = pending("documentAssistant");
export const generateLearningContent = pending("generateLearningContent");
export const cleanupDocuments = pending("cleanupDocuments");

export const syncOpportunities = onSchedule("every 24 hours", async () => {
  // Owner TV5: implement allowlisted sources, cursor and idempotent upsert before enabling.
});
export const dispatchNotifications = onSchedule("every 5 minutes", async () => {
  // Core owner: implement outbox and permission-aware audience lookup before enabling.
});
export const sepayWebhook = onRequest((_request, response) => {
  // P2: signature, transaction type and idempotency checks are required first.
  response.status(501).json({ error: "Not implemented" });
});

export { draftNewProject } from "./ai/draftNewProject";
