import { getFirestore, Timestamp } from "npm:firebase-admin@14.5.1/firestore";
import { HttpsError } from "npm:firebase-functions@7.4.0/v2/https";
import { AccessToken, TrackSource } from "npm:livekit-server-sdk@2.21.0";
import { createHash } from "node:crypto";

const earlyJoinMs = 10 * 60_000;

function documentId(value: unknown): string {
  if (typeof value !== "string" || !/^[a-zA-Z0-9_-]{1,128}$/.test(value)) {
    throw new HttpsError("invalid-argument", "Invalid project or meeting ID");
  }
  return value;
}

function opaqueId(...parts: string[]): string {
  return createHash("sha256").update(JSON.stringify(parts)).digest("hex");
}

export async function issueMeetingToken(uid: string, data: Record<string, unknown>) {
  const projectId = documentId(data.projectId);
  const meetingId = documentId(data.meetingId);
  const project = getFirestore().collection("projects").doc(projectId);
  const schedule = await getFirestore().runTransaction(async transaction => {
    const [root, member, meeting] = await transaction.getAll(
      project, project.collection("members").doc(uid), project.collection("meetings").doc(meetingId),
    );
    if (!root.exists || root.get("deleted") === true || !member.exists) {
      throw new HttpsError("permission-denied", "Active project membership required");
    }
    if (!meeting.exists) throw new HttpsError("not-found", "Meeting unavailable");
    const start = meeting.get("startAt");
    const end = meeting.get("endAt");
    if (!(start instanceof Timestamp) || !(end instanceof Timestamp) || end.toMillis() <= start.toMillis()) {
      throw new HttpsError("failed-precondition", "Meeting time unavailable");
    }
    return { start: start.toMillis(), end: end.toMillis() };
  });
  const now = Date.now();
  if (now < schedule.start - earlyJoinMs || schedule.end - now < 1000) {
    throw new HttpsError("failed-precondition", "The meeting is outside its join window");
  }

  const url = Deno.env.get("LIVEKIT_URL")?.trim();
  const key = Deno.env.get("LIVEKIT_API_KEY")?.trim();
  const secret = Deno.env.get("LIVEKIT_API_SECRET")?.trim();
  if (!url || !/^wss:\/\/[a-z0-9-]+\.livekit\.cloud\/?$/i.test(url) || !key || !secret) {
    throw new HttpsError("unavailable", "Live meetings are not configured");
  }
  const room = opaqueId("uniflow-meeting", projectId, meetingId);
  const identity = opaqueId("uniflow-member", room, uid);
  const access = new AccessToken(key, secret, {
    identity,
    ttl: Math.min(300, Math.floor((schedule.end - now) / 1000)),
  });
  access.addGrant({
    room, roomJoin: true, canSubscribe: true, canPublish: true,
    canPublishSources: [TrackSource.MICROPHONE, TrackSource.CAMERA], canPublishData: false,
  });
  return { url, token: await access.toJwt() };
}
