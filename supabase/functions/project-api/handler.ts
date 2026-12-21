import { runNewProjectDraft } from "./_shared/ai/draftNewProject.ts";
import { getAuth } from "npm:firebase-admin@14.5.1/auth";
import { HttpsError } from "npm:firebase-functions@7.4.0/v2/https";
import { runProjectCommand } from "./_shared/project/commands.ts";
import { runP1Command, runProjectDraft } from "./_shared/project/p1.ts";
import { fileCommand, uploadFile, downloadFile } from "./files.ts";
import { boundedBody, PrivateStorage } from "./storage.ts";
import { decodeCallableData } from "./callable.ts";
import { issueMeetingToken } from "./livekit.ts";
import { runProjectGithubCommand } from "./github.ts";
import { dispatchDueDiscordEvents, runProjectDiscordCommand, runProjectDiscordDispatch, verifyDiscordDispatchToken } from "./discord.ts";

// Compatible with the existing Firebase callable protocol; Android keeps its typed errors.
const statusCodes: Record<string, number> = { "invalid-argument": 400, unauthenticated: 401, "permission-denied": 403,
  "not-found": 404, "already-exists": 409, aborted: 409, "failed-precondition": 400, "resource-exhausted": 429,
  unavailable: 503, "deadline-exceeded": 504, unimplemented: 501 };
export function createHandler(store: PrivateStorage, providerFetch: typeof fetch = fetch) {
  return async (request: Request): Promise<Response> => {
    try {
      const name = new URL(request.url).pathname.split("/").filter(Boolean).at(-1);
      const downloads = name === "projectFileDownload", upload = name === "projectFileUpload";
      const allowed = ["projectCommand", "projectP1Command", "createInvite", "respondInvite", "publishMeetingMinutes",
        "analyzeAssignment", "draftMeetingMinutes", "draftNewProject", "projectFileCommand", "projectFileUpload", "projectFileDownload",
        "projectGithubCommand", "projectDiscordCommand", "projectDiscordDispatch", "projectMeetingToken"];
      if (!name || !allowed.includes(name)) throw new HttpsError("not-found", "Endpoint unavailable");
      if (request.method !== (downloads ? "GET" : "POST")) return new Response(null, { status: 405, headers: { Allow: downloads ? "GET" : "POST" } });
      const header = request.headers.get("authorization") ?? "";
      if (name === "projectDiscordDispatch") {
        const secret = Deno.env.get("DISCORD_DISPATCH_SECRET") ?? "";
        if (!header.startsWith("Bearer ") || !verifyDiscordDispatchToken(header.slice(7), secret)) {
          throw new HttpsError("unauthenticated", "Server authorization required");
        }
        let body;
        try { body = JSON.parse(new TextDecoder().decode(await boundedBody(request, 16 * 1024))); }
        catch { throw new HttpsError("invalid-argument", "Invalid notification request"); }
        const result = body?.eventId == null ? await dispatchDueDiscordEvents(providerFetch) : await runProjectDiscordDispatch(body.eventId, providerFetch);
        return Response.json({ result }, { headers: { "Cache-Control": "no-store" } });
      }
      if (!header.startsWith("Bearer ")) throw new HttpsError("unauthenticated", "Sign in required");
      let token;
      try { token = await getAuth().verifyIdToken(header.slice(7), true); }
      catch { throw new HttpsError("unauthenticated", "Sign in again"); }
      if (downloads) return await downloadFile(token.uid, request, store);
      if (upload) return Response.json({ result: await uploadFile(token.uid, request, store) });
      let body;
      try { body = JSON.parse(new TextDecoder().decode(await boundedBody(request, 256 * 1024))); }
      catch (error) { if (error instanceof HttpsError) throw error; throw new HttpsError("invalid-argument", "Invalid JSON request"); }
      if (!body || typeof body.data !== "object" || body.data === null || Array.isArray(body.data)) throw new HttpsError("invalid-argument", "Missing request data");
      const data = decodeCallableData(body.data);
      if (!data || typeof data !== "object" || Array.isArray(data)) throw new HttpsError("invalid-argument", "Missing request data");
      const input = { auth: { uid: token.uid, token, rawToken: header.slice(7) }, data };
      let result;
      switch (name) {
        case "projectCommand": result = await runProjectCommand(input); break;
        case "createInvite": case "respondInvite": result = await runProjectCommand({ ...input, data: { ...input.data, action: name } }); break;
        case "projectP1Command": result = await runP1Command(input); break;
        case "projectMeetingToken": result = await issueMeetingToken(token.uid, data); break;
        case "projectGithubCommand": result = await runProjectGithubCommand(input, providerFetch); break;
        case "projectDiscordCommand": result = await runProjectDiscordCommand(input, providerFetch); break;
        case "publishMeetingMinutes": result = await runP1Command({ ...input, data: { ...input.data, action: "publishMinutes" } }); break;
        case "projectFileCommand": result = await fileCommand(token.uid, input.data, store); break;
        default: {
          const key = Deno.env.get("GEMINI_API_KEY");
          if (!key) throw new HttpsError("failed-precondition", "AI has not been configured. Use the manual editor");
          result = name === "draftNewProject" ? await runNewProjectDraft(input, key) : await runProjectDraft(input, name === "analyzeAssignment" ? "assignment" : "minutes", key);
        }
      }
      return Response.json({ result }, { headers: { "Cache-Control": "private, no-store" } });
    } catch (error) {
      const known = error instanceof HttpsError;
      const code = known ? error.code : "unavailable";
      // Do not return service-account, provider responses, tokens or raw SDK exceptions.
      return Response.json({ error: { status: code.replaceAll("-", "_").toUpperCase(),
        message: known ? error.message : "Service unavailable. Retry later" } },
        { status: statusCodes[code] ?? 500, headers: { "Cache-Control": "no-store" } });
    }
  };
}
