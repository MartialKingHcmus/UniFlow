import { getFirestore, FieldValue, Timestamp } from "npm:firebase-admin@14.5.1/firestore";
import { getAuth } from "npm:firebase-admin@14.5.1/auth";
import { HttpsError } from "npm:firebase-functions@7.4.0/v2/https";

const apiRoot = "https://api.github.com";
const apiVersion = "2026-03-10";
const pageSize = 10;

type ProjectGithubRequest = {
  auth: { uid: string };
  data: { action?: unknown; projectId?: unknown; payload?: unknown };
};

type PublicRepository = {
  id: number;
  full_name: string;
  html_url: string;
  private: boolean;
};

function invalid(message: string): never {
  throw new HttpsError("invalid-argument", message);
}

function projectId(value: unknown): string {
  if (typeof value !== "string" || !/^[A-Za-z0-9_-]{1,128}$/.test(value)) invalid("Invalid project ID");
  return value;
}

export function parsePublicGithubRepoUrl(value: unknown): { owner: string; repo: string } {
  if (typeof value !== "string" || value.length > 300) invalid("Enter a GitHub repository URL");
  let url: URL;
  try { url = new URL(value); } catch { return invalid("Enter a GitHub repository URL"); }
  if (url.protocol !== "https:" || url.hostname !== "github.com" || url.port || url.username || url.password || url.search || url.hash) {
    invalid("Only github.com repository URLs are supported");
  }
  const parts = url.pathname.split("/").filter(Boolean).map(part => {
    try { return decodeURIComponent(part); } catch { return ""; }
  });
  if (parts.length !== 2) invalid("Enter a URL in the form https://github.com/owner/repository");
  const owner = parts[0];
  const repo = parts[1].replace(/\.git$/i, "");
  if (!/^[A-Za-z0-9-]{1,39}$/.test(owner) || !/^[A-Za-z0-9._-]{1,100}$/.test(repo) || repo === "." || repo === "..") {
    invalid("The GitHub repository URL is invalid");
  }
  return { owner, repo };
}

async function githubJson(url: URL, fetcher: typeof fetch, emptyOnConflict = false): Promise<{ body: any; headers: Headers }> {
  let response: Response;
  try {
    response = await fetcher(url, {
      headers: { Accept: "application/vnd.github+json", "X-GitHub-Api-Version": apiVersion },
      redirect: "error",
      signal: AbortSignal.timeout(8_000),
    });
  } catch {
    throw new HttpsError("unavailable", "GitHub is temporarily unavailable");
  }
  if (emptyOnConflict && response.status === 409) return { body: [], headers: response.headers };
  if (response.status === 404 || response.status === 301 || response.status === 302) {
    throw new HttpsError("not-found", "The public GitHub repository is unavailable");
  }
  if (response.status === 403 || response.status === 429) {
    const retryAfter = response.headers.get("retry-after");
    const reset = Number(response.headers.get("x-ratelimit-reset"));
    const delay = retryAfter && /^\d{1,5}$/.test(retryAfter)
      ? Number(retryAfter)
      : Number.isSafeInteger(reset) && reset > 0 ? Math.max(1, reset - Math.floor(Date.now() / 1000)) : null;
    throw new HttpsError("resource-exhausted", delay == null
      ? "GitHub rate limit reached. Retry later"
      : `GitHub rate limit reached. Retry after ${delay} seconds`);
  }
  if (!response.ok) throw new HttpsError("unavailable", "GitHub is temporarily unavailable");
  try { return { body: await response.json(), headers: response.headers }; }
  catch { throw new HttpsError("unavailable", "GitHub returned an invalid response"); }
}

function repositoryEndpoint(owner: string, repo: string, suffix = ""): URL {
  return new URL(`${apiRoot}/repos/${encodeURIComponent(owner)}/${encodeURIComponent(repo)}${suffix}`);
}

async function publicRepository(owner: string, repo: string, fetcher: typeof fetch): Promise<PublicRepository> {
  const { body } = await githubJson(repositoryEndpoint(owner, repo), fetcher);
  if (!Number.isSafeInteger(body?.id) || typeof body?.full_name !== "string" || typeof body?.html_url !== "string") {
    throw new HttpsError("unavailable", "GitHub returned an invalid repository");
  }
  if (body.private !== false) throw new HttpsError("failed-precondition", "Only public GitHub repositories are enabled");
  let htmlUrl: URL;
  try { htmlUrl = new URL(body.html_url); } catch { throw new HttpsError("unavailable", "GitHub returned an invalid repository"); }
  if (htmlUrl.protocol !== "https:" || htmlUrl.hostname !== "github.com" || htmlUrl.username || htmlUrl.password) {
    throw new HttpsError("unavailable", "GitHub returned an invalid repository");
  }
  return { id: body.id, full_name: body.full_name, html_url: htmlUrl.origin + htmlUrl.pathname.replace(/\/$/, ""), private: false };
}

function hasNextPage(headers: Headers): boolean {
  return /<[^>]+>;\s*rel="next"/.test(headers.get("link") ?? "");
}

async function listItems(owner: string, repo: string, kind: "issues" | "pulls", page: number, fetcher: typeof fetch) {
  const url = repositoryEndpoint(owner, repo, `/${kind}`);
  url.search = new URLSearchParams({ state: "all", sort: "updated", direction: "desc", per_page: String(pageSize), page: String(page) }).toString();
  const { body, headers } = await githubJson(url, fetcher);
  if (!Array.isArray(body)) throw new HttpsError("unavailable", "GitHub returned an invalid activity list");
  const items = body.flatMap(item => {
    if (!Number.isSafeInteger(item?.number) || typeof item?.title !== "string" ||
        typeof item?.state !== "string" || typeof item?.html_url !== "string") return [];
    if (kind === "issues" && item.pull_request) return [];
    let htmlUrl: URL;
    try { htmlUrl = new URL(item.html_url); } catch { return []; }
    if (htmlUrl.protocol !== "https:" || htmlUrl.hostname !== "github.com") return [];
    return [{ number: item.number, title: item.title.slice(0, 300), state: item.state,
      htmlUrl: htmlUrl.origin + htmlUrl.pathname, updatedAt: typeof item.updated_at === "string" ? item.updated_at : "",
      ...(kind === "pulls" ? { merged: typeof item.merged_at === "string" } : {}) }];
  });
  return { items, hasMore: hasNextPage(headers) };
}

async function loadProjectContext(uid: string, pid: string) {
  const db = getFirestore();
  const projectRef = db.collection("projects").doc(pid);
  const memberRef = projectRef.collection("members").doc(uid);
  return await db.runTransaction(async tx => {
    const project = await tx.get(projectRef);
    const member = await tx.get(memberRef);
    if (!project.exists || project.get("deleted") === true) throw new HttpsError("not-found", "Project is unavailable");
    if (!member.exists) throw new HttpsError("permission-denied", "Project membership required");
    return { projectRef, project: project.data()!, role: member.get("role") as string };
  });
}

async function requireManager(uid: string, pid: string) {
  const context = await loadProjectContext(uid, pid);
  if (context.role !== "OWNER" && context.role !== "LEADER") throw new HttpsError("permission-denied", "Project manager permission required");
  return context;
}

async function weeklyCommits(
  projectRef: FirebaseFirestore.DocumentReference, owner: string, repo: string,
  payload: Record<string, unknown>, fetcher: typeof fetch,
) {
  const { start, end } = payload;
  const now = Date.now();
  if (typeof start !== "number" || typeof end !== "number" || !Number.isSafeInteger(start) ||
      !Number.isSafeInteger(end) || start < now - 8 * 86_400_000 || start > now || end <= now ||
      end - start > 8 * 86_400_000) invalid("Invalid commit week");

  const memberRefs = await projectRef.collection("members").get();
  const identifiers = memberRefs.docs.map(member => ({ uid: member.id }));
  const linked = new Map<string, string>();
  for (let cursor = 0; cursor < identifiers.length; cursor += 100) {
    const result = await getAuth().getUsers(identifiers.slice(cursor, cursor + 100));
    for (const user of result.users) {
      const github = user.providerData.find(provider => provider.providerId === "github.com");
      if (github) linked.set(github.uid, user.uid);
    }
  }
  const counts: Record<string, number> = Object.fromEntries([...linked.values()].map(uid => [uid, 0]));
  const seen = new Set<string>();
  let hasNext = false;
  if (linked.size > 0) for (let page = 1; page <= 2; page++) {
    const url = repositoryEndpoint(owner, repo, "/commits");
    url.search = new URLSearchParams({
      since: new Date(start).toISOString(), until: new Date(Math.min(now, end - 1)).toISOString(),
      per_page: "100", page: String(page),
    }).toString();
    const { body, headers } = await githubJson(url, fetcher, true);
    if (!Array.isArray(body)) throw new HttpsError("unavailable", "GitHub returned an invalid commit list");
    for (const commit of body) {
      const uid = linked.get(String(commit?.author?.id));
      const timestamp = Date.parse(commit?.commit?.committer?.date ?? "");
      if (!uid || !Number.isFinite(timestamp) || timestamp < start || timestamp >= end ||
          typeof commit.sha !== "string" || seen.has(commit.sha)) continue;
      seen.add(commit.sha);
      counts[uid]++;
    }
    hasNext = hasNextPage(headers);
    if (!hasNext) break;
  }
  return { counts, partial: hasNext };
}

async function unlinkRepository(uid: string, pid: string) {
  const db = getFirestore();
  const projectRef = db.collection("projects").doc(pid);
  const memberRef = projectRef.collection("members").doc(uid);
  await db.runTransaction(async tx => {
    const project = await tx.get(projectRef);
    const member = await tx.get(memberRef);
    if (!project.exists || project.get("deleted") === true) throw new HttpsError("not-found", "Project is unavailable");
    if (!member.exists || !["OWNER", "LEADER"].includes(member.get("role") as string)) {
      throw new HttpsError("permission-denied", "Project manager permission required");
    }
    tx.update(projectRef, { github: FieldValue.delete(), updatedAt: Timestamp.now() });
  });
  return { linked: false };
}

export async function runProjectGithubCommand(request: ProjectGithubRequest, fetcher: typeof fetch = fetch) {
  const uid = request.auth?.uid;
  if (!uid) throw new HttpsError("unauthenticated", "Sign in required");
  const action = request.data?.action;
  const pid = projectId(request.data?.projectId);
  const payload = request.data?.payload && typeof request.data.payload === "object" && !Array.isArray(request.data.payload)
    ? request.data.payload as Record<string, unknown> : {};

  if (action === "listMyRepos") {
    await requireManager(uid, pid);
    const user = await getAuth().getUser(uid);
    const githubId = user.providerData.find(provider => provider.providerId === "github.com")?.uid;
    if (!githubId || !/^[0-9]{1,20}$/.test(githubId)) {
      throw new HttpsError("failed-precondition", "Link a GitHub account first");
    }
    const page = payload.page ?? 1;
    if (typeof page !== "number" || !Number.isSafeInteger(page) || page < 1) invalid("Invalid repository page");
    const { body: profile } = await githubJson(new URL(`${apiRoot}/user/${githubId}`), fetcher);
    const login = profile?.login;
    if (String(profile?.id) !== githubId || typeof login !== "string" || !/^[A-Za-z0-9-]{1,39}$/.test(login)) {
      throw new HttpsError("unavailable", "GitHub returned an invalid account");
    }
    const url = new URL(`${apiRoot}/users/${login}/repos`);
    url.search = new URLSearchParams({ type: "owner", sort: "updated", per_page: "30", page: String(page) }).toString();
    const { body, headers } = await githubJson(url, fetcher);
    if (!Array.isArray(body)) throw new HttpsError("unavailable", "GitHub returned an invalid repository list");
    const repositories = body.flatMap(repo => {
      if (repo?.private !== false || !Number.isSafeInteger(repo.id) || String(repo.owner?.id) !== githubId ||
          typeof repo.name !== "string" || !/^[A-Za-z0-9._-]{1,100}$/.test(repo.name) || /^\.{1,2}$/.test(repo.name)) return [];
      const fullName = `${login}/${repo.name}`;
      return [{ repoId: repo.id, fullName, htmlUrl: `https://github.com/${fullName}` }];
    });
    return { repositories, hasMore: hasNextPage(headers) };
  }

  if (action === "linkPublicRepo") {
    await requireManager(uid, pid);
    const { owner, repo } = parsePublicGithubRepoUrl(payload.url);
    const remote = await publicRepository(owner, repo, fetcher);
    const db = getFirestore();
    const projectRef = db.collection("projects").doc(pid);
    const memberRef = projectRef.collection("members").doc(uid);
    await db.runTransaction(async tx => {
      const project = await tx.get(projectRef);
      const member = await tx.get(memberRef);
      if (!project.exists || project.get("deleted") === true) throw new HttpsError("not-found", "Project is unavailable");
      if (!member.exists || !["OWNER", "LEADER"].includes(member.get("role") as string)) {
        throw new HttpsError("permission-denied", "Project manager permission required");
      }
      tx.update(projectRef, { github: { repoId: remote.id, fullName: remote.full_name, htmlUrl: remote.html_url,
        private: false, linkedAt: Timestamp.now(), linkedBy: uid }, updatedAt: Timestamp.now() });
    });
    return { linked: true, repository: { repoId: remote.id, fullName: remote.full_name, htmlUrl: remote.html_url, private: false } };
  }

  if (action === "unlinkRepo") return await unlinkRepository(uid, pid);
  if (action !== "readActivity" && action !== "readLink" && action !== "readWeeklyCommits") invalid("Unknown GitHub project action");

  const context = await loadProjectContext(uid, pid);
  const linked = context.project.github;
  const repository = linked?.private === false && typeof linked.fullName === "string" && Number.isSafeInteger(linked.repoId)
    ? { repoId: linked.repoId, fullName: linked.fullName, htmlUrl: linked.htmlUrl, private: false }
    : null;
  if (action === "readLink") return { repository };
  if (action === "readWeeklyCommits" && !repository) return { repository: null, counts: {}, partial: false };
  if (!repository) {
    return { repository: null, issues: [], pullRequests: [], hasMoreIssues: false, hasMorePullRequests: false, page: 1 };
  }
  const page = payload.page == null ? 1 : payload.page;
  if (!Number.isSafeInteger(page) || (page as number) < 1 || (page as number) > 10) invalid("Invalid GitHub activity page");
  const [owner, repo, ...extra] = repository.fullName.split("/");
  if (!owner || !repo || extra.length) throw new HttpsError("failed-precondition", "Linked GitHub repository is invalid");
  const remote = await publicRepository(owner, repo, fetcher);
  if (remote.id !== repository.repoId || remote.full_name.toLowerCase() !== repository.fullName.toLowerCase()) {
    throw new HttpsError("not-found", "The linked public GitHub repository is unavailable");
  }
  if (action === "readWeeklyCommits") {
    return { repository, ...await weeklyCommits(context.projectRef, owner, repo, payload, fetcher) };
  }
  const [issues, pulls] = await Promise.all([
    listItems(owner, repo, "issues", page as number, fetcher),
    listItems(owner, repo, "pulls", page as number, fetcher),
  ]);
  return { repository: { repoId: remote.id, fullName: remote.full_name, htmlUrl: remote.html_url, private: false },
    issues: issues.items, pullRequests: pulls.items, hasMoreIssues: issues.hasMore, hasMorePullRequests: pulls.hasMore, page };
}
