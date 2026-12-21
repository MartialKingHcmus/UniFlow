import { webhookAvatar } from "./_shared/webhookAvatar.ts";
import { getFirestore, Timestamp, FieldValue } from "npm:firebase-admin@14.5.1/firestore";
import { HttpsError } from "npm:firebase-functions@7.4.0/v2/https";

export const discordEventNames = [
  "meetingConfirmed",
  "meetingRescheduled",
  "submissionPendingReview",
  "submissionApproved",
  "submissionChangesRequested",
] as const;

export type DiscordEventName = typeof discordEventNames[number];
type DiscordEvents = Record<DiscordEventName, boolean>;
type DiscordRequest = { auth: { uid: string }; data: { action?: unknown; projectId?: unknown; payload?: unknown } };

const maxAttempts = 5;
const messages: Record<string, string> = {
  meetingConfirmed: "A project meeting was confirmed.",
  meetingRescheduled: "A project meeting was rescheduled.",
  submissionPendingReview: "A project submission is awaiting review.",
  submissionApproved: "A project submission was approved.",
  submissionChangesRequested: "Changes were requested on a project submission.",
};

function invalid(message: string): never { throw new HttpsError("invalid-argument", message); }
function projectId(value: unknown): string {
  if (typeof value !== "string" || !/^[A-Za-z0-9_-]{1,128}$/.test(value)) invalid("Invalid project ID");
  return value;
}

export function parseDiscordWebhook(value: unknown): { id: string; token: string } {
  if (typeof value !== "string" || value.length > 500) invalid("Enter a Discord incoming webhook URL");
  let url: URL;
  try { url = new URL(value); } catch { return invalid("Enter a Discord incoming webhook URL"); }
  if (url.protocol !== "https:" || url.hostname !== "discord.com" || url.port || url.username || url.password || url.search || url.hash) {
    invalid("Only Discord incoming webhook URLs are supported");
  }
  const match = /^\/api\/webhooks\/(\d{17,21})\/([A-Za-z0-9._-]{16,200})$/.exec(url.pathname);
  if (!match) invalid("The Discord webhook URL is invalid");
  return { id: match[1], token: match[2] };
}

function maskedWebhook(id: string, token: string) {
  return `https://discord.com/api/webhooks/${id}/••••${token.slice(-4)}`;
}

function defaultEvents(): DiscordEvents {
  return { meetingConfirmed: false, meetingRescheduled: false, submissionPendingReview: false,
    submissionApproved: false, submissionChangesRequested: false };
}

function readEvents(raw: unknown): DiscordEvents {
  const value = raw && typeof raw === "object" && !Array.isArray(raw) ? raw as Record<string, unknown> : {};
  return Object.fromEntries(discordEventNames.map(name => [name, value[name] === true])) as DiscordEvents;
}

function base64(bytes: Uint8Array): string {
  let binary = "";
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return btoa(binary);
}

function bytesFromBase64(value: string): Uint8Array {
  try { return Uint8Array.from(atob(value), character => character.charCodeAt(0)); }
  catch { throw new HttpsError("failed-precondition", "Discord secret storage is not configured"); }
}

function arrayBuffer(bytes: Uint8Array): ArrayBuffer {
  const copy = new ArrayBuffer(bytes.length);
  new Uint8Array(copy).set(bytes);
  return copy;
}

async function encryptionKey(): Promise<CryptoKey> {
  const encoded = Deno.env.get("DISCORD_WEBHOOK_ENCRYPTION_KEY");
  if (!encoded) throw new HttpsError("failed-precondition", "Discord secret storage is not configured");
  const bytes = bytesFromBase64(encoded);
  if (bytes.length !== 32) throw new HttpsError("failed-precondition", "Discord secret storage is not configured");
  try { return await crypto.subtle.importKey("raw", arrayBuffer(bytes), "AES-GCM", false, ["encrypt", "decrypt"]); }
  catch { throw new HttpsError("failed-precondition", "Discord secret storage is not configured"); }
}

async function encryptWebhook(value: string) {
  const iv = crypto.getRandomValues(new Uint8Array(12));
  const key = await encryptionKey();
  const encrypted = await crypto.subtle.encrypt({ name: "AES-GCM", iv }, key, new TextEncoder().encode(value));
  return { iv: base64(iv), ciphertext: base64(new Uint8Array(encrypted)) };
}

async function decryptWebhook(data: Record<string, unknown>): Promise<string> {
  const key = await encryptionKey();
  try {
    const clear = await crypto.subtle.decrypt({ name: "AES-GCM", iv: arrayBuffer(bytesFromBase64(String(data.iv))) }, key,
      arrayBuffer(bytesFromBase64(String(data.ciphertext))));
    const url = new TextDecoder("utf-8", { fatal: true }).decode(clear);
    parseDiscordWebhook(url);
    return url;
  } catch (error) {
    if (error instanceof HttpsError) throw error;
    throw new HttpsError("failed-precondition", "Discord webhook needs to be replaced");
  }
}

function constantTimeEqual(first: string, second: string): boolean {
  const encoder = new TextEncoder(), a = encoder.encode(first), b = encoder.encode(second);
  let mismatch = a.length ^ b.length;
  for (let index = 0; index < Math.max(a.length, b.length); index++) mismatch |= (a[index] ?? 0) ^ (b[index] ?? 0);
  return mismatch === 0;
}

async function projectContext(uid: string, pid: string, managerOnly: boolean) {
  const db = getFirestore(), project = db.doc(`projects/${pid}`), member = project.collection("members").doc(uid);
  const integration = db.doc(`projectDiscordIntegrations/${pid}`);
  return await db.runTransaction(async tx => {
    const [root, membership, saved] = await Promise.all([tx.get(project), tx.get(member), tx.get(integration)]);
    if (!root.exists || root.get("deleted") === true) throw new HttpsError("not-found", "Project is unavailable");
    if (!membership.exists) throw new HttpsError("permission-denied", "Project membership required");
    const role = membership.get("role") as string;
    if (managerOnly && role !== "OWNER" && role !== "LEADER") {
      throw new HttpsError("permission-denied", "Project manager permission required");
    }
    return { db, integration, saved: saved.data() ?? null, role, title: String(root.get("title") ?? "") };
  });
}

function settingsView(saved: Record<string, unknown> | null) {
  const connected = saved?.status === "ACTIVE";
  return { connected, maskedWebhook: typeof saved?.maskedWebhook === "string" ? saved.maskedWebhook : null,
    invalid: saved?.status === "INVALID", events: readEvents(saved?.events) };
}

async function sendWebhook(value: string, content: string, fetcher: typeof fetch): Promise<Response> {
  const webhook = parseDiscordWebhook(value);
  try {
    return await fetcher(`https://discord.com/api/webhooks/${webhook.id}/${webhook.token}?wait=true`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ content, allowed_mentions: { parse: [] } }),
      redirect: "error",
      signal: AbortSignal.timeout(8_000),
    });
  } catch {
    throw new HttpsError("unavailable", "Discord is temporarily unavailable");
  }
}

function retryDelay(response: Response): number | null {
  const header = response.headers.get("retry-after");
  const value = header == null ? Number.NaN : Number(header);
  return Number.isFinite(value) && value >= 0 ? Math.min(86_400, Math.ceil(value)) : null;
}

async function brandWebhook(value: string, title: string, fetcher: typeof fetch) {
  const webhook = parseDiscordWebhook(value);
  const name = Array.from(`UniFlow | ${title.trim()}`.replace(/\s+/g, " ")).slice(0, 80).join("");
  let response: Response;
  try {
    response = await fetcher(`https://discord.com/api/webhooks/${webhook.id}/${webhook.token}`, {
      method: "PATCH", headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ name, avatar: webhookAvatar }),
      redirect: "error", signal: AbortSignal.timeout(8_000),
    });
  } catch {
    throw new HttpsError("unavailable", "Discord is temporarily unavailable");
  }
  if (response.status === 429) throw new HttpsError("resource-exhausted", "Discord rate limit reached");
  if (response.status === 401 || response.status === 403 || response.status === 404) {
    throw new HttpsError("failed-precondition", "This Discord webhook was deleted or revoked");
  }
  if (!response.ok) throw new HttpsError("unavailable", "Discord could not update the webhook name and icon");
  await response.body?.cancel();
}

async function markInvalid(pid: string, saved: Record<string, unknown>) {
  const db = getFirestore();
  const ref = db.doc(`projectDiscordIntegrations/${pid}`);
  await db.runTransaction(async tx => {
    const current = await tx.get(ref);
    if (current.exists && current.get("connectionId") === saved.connectionId) {
      tx.update(ref, { status: "INVALID", updatedAt: Timestamp.now() });
    }
  });
}

async function testWebhook(pid: string, saved: Record<string, unknown>, fetcher: typeof fetch) {
  if (saved.status !== "ACTIVE") throw new HttpsError("failed-precondition", "Connect a Discord webhook first");
  const response = await sendWebhook(await decryptWebhook(saved), "UniFlow Discord webhook test. No project content was included.", fetcher);
  if (response.status === 404 || response.status === 401 || response.status === 403) {
    await markInvalid(pid, saved);
    throw new HttpsError("failed-precondition", "This Discord webhook was deleted or revoked. Replace it to reconnect.");
  }
  if (response.status === 429) {
    const delay = retryDelay(response);
    throw new HttpsError("resource-exhausted", delay == null ? "Discord rate limit reached. Retry later" : `Discord rate limit reached. Retry after ${delay} seconds`);
  }
  if (!response.ok) throw new HttpsError("unavailable", "Discord could not accept the test message");
  return { tested: true };
}

export async function runProjectDiscordCommand(request: DiscordRequest, fetcher: typeof fetch = fetch) {
  const uid = request.auth?.uid;
  if (!uid) throw new HttpsError("unauthenticated", "Sign in required");
  const action = request.data?.action, pid = projectId(request.data?.projectId);
  const payload = request.data?.payload && typeof request.data.payload === "object" && !Array.isArray(request.data.payload)
    ? request.data.payload as Record<string, unknown> : {};
  const db = getFirestore(), integration = db.doc(`projectDiscordIntegrations/${pid}`);

  if (action === "readSettings") {
    const context = await projectContext(uid, pid, false);
    return settingsView(context.saved);
  }

  if (action === "configure") {
    const context = await projectContext(uid, pid, true);
    const webhook = parseDiscordWebhook(payload.url);
    const url = `https://discord.com/api/webhooks/${webhook.id}/${webhook.token}`;
    const encrypted = await encryptWebhook(url);
    await brandWebhook(url, context.title, fetcher);
    return await db.runTransaction(async tx => {
      const [root, member, previous] = await Promise.all([
        tx.get(db.doc(`projects/${pid}`)), tx.get(db.doc(`projects/${pid}/members/${uid}`)), tx.get(integration),
      ]);
      if (!root.exists || root.get("deleted") === true) throw new HttpsError("not-found", "Project is unavailable");
      if (!member.exists || !["OWNER", "LEADER"].includes(member.get("role") as string)) {
        throw new HttpsError("permission-denied", "Project manager permission required");
      }
      const events = readEvents(previous.get("events"));
      tx.set(integration, { ...encrypted, webhookId: webhook.id, maskedWebhook: maskedWebhook(webhook.id, webhook.token),
        status: "ACTIVE", events, connectionId: crypto.randomUUID(), updatedAt: Timestamp.now(), updatedBy: uid });
      return settingsView({ status: "ACTIVE", maskedWebhook: maskedWebhook(webhook.id, webhook.token), events });
    });
  }

  if (action === "updateEvents") {
    const changes = payload.events;
    if (!changes || typeof changes !== "object" || Array.isArray(changes) ||
        Object.keys(changes).some(key => !discordEventNames.includes(key as DiscordEventName)) ||
        Object.values(changes).some(value => typeof value !== "boolean")) invalid("Invalid Discord event options");
    await projectContext(uid, pid, true);
    return await db.runTransaction(async tx => {
      const [root, member, saved] = await Promise.all([
        tx.get(db.doc(`projects/${pid}`)), tx.get(db.doc(`projects/${pid}/members/${uid}`)), tx.get(integration),
      ]);
      if (!root.exists || root.get("deleted") === true) throw new HttpsError("not-found", "Project is unavailable");
      if (!member.exists || !["OWNER", "LEADER"].includes(member.get("role") as string)) {
        throw new HttpsError("permission-denied", "Project manager permission required");
      }
      if (!saved.exists || saved.get("status") !== "ACTIVE") throw new HttpsError("failed-precondition", "Connect a Discord webhook first");
      const events = { ...readEvents(saved.get("events")), ...(changes as Partial<DiscordEvents>) };
      tx.update(integration, { events, updatedAt: Timestamp.now(), updatedBy: uid });
      return settingsView({ status: "ACTIVE", maskedWebhook: saved.get("maskedWebhook"), events });
    });
  }

  const context = await projectContext(uid, pid, true);
  if (action === "brandWebhook") {
    if (context.saved?.status !== "ACTIVE") throw new HttpsError("failed-precondition", "Connect a Discord webhook first");
    await brandWebhook(await decryptWebhook(context.saved), context.title, fetcher);
    return { branded: true };
  }
  if (action === "test") return await testWebhook(pid, context.saved ?? {}, fetcher);
  if (action === "disconnect") {
    await db.runTransaction(async tx => {
      const [root, member, saved] = await Promise.all([
        tx.get(db.doc(`projects/${pid}`)), tx.get(db.doc(`projects/${pid}/members/${uid}`)), tx.get(integration),
      ]);
      if (!root.exists || root.get("deleted") === true) throw new HttpsError("not-found", "Project is unavailable");
      if (!member.exists || !["OWNER", "LEADER"].includes(member.get("role") as string)) {
        throw new HttpsError("permission-denied", "Project manager permission required");
      }
      if (saved.exists) tx.delete(integration);
    });
    return { connected: false };
  }
  invalid("Unknown Discord project action");
}

export function verifyDiscordDispatchToken(received: string, expected: string): boolean {
  return received.length > 0 && expected.length > 0 && constantTimeEqual(received, expected);
}

export async function runProjectDiscordDispatch(eventId: unknown, fetcher: typeof fetch = fetch) {
  if (typeof eventId !== "string" || !/^[A-Za-z0-9_-]{1,128}$/.test(eventId)) invalid("Invalid notification event ID");
  const db = getFirestore(), eventRef = db.doc(`projectDiscordOutbox/${eventId}`);
  const claim = await db.runTransaction(async tx => {
    const event = await tx.get(eventRef);
    if (!event.exists) throw new HttpsError("not-found", "Notification event is unavailable");
    const state = event.get("state");
    if (state === "SENT" || state === "SKIPPED" || state === "FAILED" || state === "UNKNOWN") return { state };
    if (state === "PROCESSING") {
      const startedAt = event.get("startedAt") as Timestamp | undefined;
      if (!startedAt || startedAt.toMillis() > Date.now() - 120_000) return { state: "PROCESSING" };
      tx.update(eventRef, { state: "UNKNOWN", completedAt: Timestamp.now(), dispatchAt: FieldValue.delete(), lastError: "delivery_uncertain" });
      return { state: "UNKNOWN" };
    }
    const pid = projectId(event.get("projectId"));
    const integrationRef = db.doc(`projectDiscordIntegrations/${pid}`);
    const integration = await tx.get(integrationRef);
    const saved = integration.data();
    const eventType = event.get("eventType");
    if (typeof eventType !== "string" || !(eventType in messages)) throw new HttpsError("invalid-argument", "Invalid notification event type");
    const project = await tx.get(db.doc(`projects/${pid}`));
    if (!project.exists || project.get("deleted") === true ||
        (event.get("connectionId") != null && event.get("connectionId") !== saved?.connectionId) ||
        !saved || saved.status !== "ACTIVE" || readEvents(saved.events)[eventType as DiscordEventName] !== true) {
      tx.update(eventRef, { state: "SKIPPED", completedAt: Timestamp.now(), dispatchAt: FieldValue.delete() });
      return { state: "SKIPPED" };
    }
    const nextAttempt = event.get("nextAttemptAt") as Timestamp | undefined;
    if (nextAttempt && nextAttempt.toMillis() > Date.now()) return { state: "RETRY" };
    const attempts = Number(event.get("attempts") ?? 0);
    if (attempts >= maxAttempts) {
      tx.update(eventRef, { state: "FAILED", completedAt: Timestamp.now(), dispatchAt: FieldValue.delete(), lastError: "retry_limit" });
      return { state: "FAILED" };
    }
    tx.update(eventRef, { state: "PROCESSING", attempts: attempts + 1, startedAt: Timestamp.now(), dispatchAt: Timestamp.fromMillis(Date.now() + 120_000) });
    return { state: "CLAIMED", pid, eventType, saved, attempts: attempts + 1 };
  });
  if (claim.state !== "CLAIMED" || !claim.saved || typeof claim.pid !== "string" || typeof claim.eventType !== "string") {
    return { state: claim.state };
  }

  let response: Response;
  try { response = await sendWebhook(await decryptWebhook(claim.saved), messages[claim.eventType], fetcher); }
  catch {
    await eventRef.update({ state: "UNKNOWN", completedAt: Timestamp.now(), dispatchAt: FieldValue.delete(), lastError: "delivery_uncertain" });
    return { state: "UNKNOWN" };
  }
  if (response.ok) {
    await eventRef.update({ state: "SENT", completedAt: Timestamp.now(), dispatchAt: FieldValue.delete() });
    return { state: "SENT" };
  }
  if (response.status === 429) {
    const delay = retryDelay(response);
    if (delay == null) {
      await eventRef.update({ state: "FAILED", completedAt: Timestamp.now(), dispatchAt: FieldValue.delete(), lastError: "rate_limit_without_retry_after" });
      return { state: "FAILED" };
    }
    if (claim.attempts >= maxAttempts) {
      await eventRef.update({ state: "FAILED", completedAt: Timestamp.now(), dispatchAt: FieldValue.delete(), lastError: "retry_limit" });
      return { state: "FAILED" };
    }
    await eventRef.update({ state: "RETRY", nextAttemptAt: Timestamp.fromMillis(Date.now() + delay * 1000), dispatchAt: Timestamp.fromMillis(Date.now() + delay * 1000), lastError: "rate_limited" });
    return { state: "RETRY", retryAfterSeconds: delay };
  }
  if (response.status === 404 || response.status === 401 || response.status === 403) {
    await markInvalid(claim.pid, claim.saved);
    await eventRef.update({ state: "FAILED", completedAt: Timestamp.now(), dispatchAt: FieldValue.delete(), lastError: "webhook_invalid" });
    return { state: "FAILED" };
  }
  await eventRef.update({ state: "UNKNOWN", completedAt: Timestamp.now(), dispatchAt: FieldValue.delete(), lastError: "delivery_uncertain" });
  return { state: "UNKNOWN" };
}

export async function dispatchDueDiscordEvents(fetcher: typeof fetch = fetch) {
  const due = await getFirestore().collection("projectDiscordOutbox")
    .where("dispatchAt", "<=", Timestamp.now()).orderBy("dispatchAt").limit(30).get();
  const results = await Promise.allSettled(due.docs.map(event => runProjectDiscordDispatch(event.id, fetcher)));
  return { processed: results.filter(result => result.status === "fulfilled").length,
    errors: results.filter(result => result.status === "rejected").length };
}
