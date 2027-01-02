/**
 * Pure WebCrypto RS256 Firebase ID Token verifier.
 * Runs identically in Supabase Edge (Deno) and Node 22/24 without native deps.
 *
 * Security checks per Firebase Admin docs:
 * - Header alg MUST be "RS256" and contain kid
 * - Signature verified against Google SecureToken JWKS
 * - iss === "https://securetoken.google.com/<projectId>"
 * - aud === <projectId>
 * - sub non-empty string (<= 128 chars)
 * - exp > now, iat <= now + skew, auth_time <= now + skew
 */

export const FIREBASE_JWKS_URL =
  "https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com";

const DEFAULT_CLOCK_SKEW_SECONDS = 300;
const textDecoder = new TextDecoder();
const textEncoder = new TextEncoder();

export class JwtVerificationError extends Error {
  /** @param {string} code @param {string} message */
  constructor(code, message) {
    super(message);
    this.name = "JwtVerificationError";
    this.code = code;
  }
}

/** @param {string} input */
export function base64UrlDecode(input) {
  if (typeof input !== "string" || !/^[A-Za-z0-9\-_]+$/.test(input)) {
    throw new JwtVerificationError("UNAUTHENTICATED", "Malformed base64url segment.");
  }
  const padded = input + "=".repeat((4 - (input.length % 4)) % 4);
  const base64 = padded.replace(/-/g, "+").replace(/_/g, "/");
  const binary = atob(base64);
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) {
    bytes[i] = binary.charCodeAt(i);
  }
  return bytes;
}

/**
 * Creates a default JWKS fetcher that respects Cache-Control max-age.
 * @param {string} [jwksUrl]
 */
export function createCachedJwksFetcher(jwksUrl = FIREBASE_JWKS_URL) {
  /** @type {{ keys: Array<JsonWebKey & { kid?: string }>, expiresAtMs: number } | null} */
  let cache = null;

  return async function fetchJwks(forceRefresh = false) {
    const nowMs = Date.now();
    if (!forceRefresh && cache && cache.expiresAtMs > nowMs) {
      return cache.keys;
    }
    let res;
    try {
      res = await fetch(jwksUrl, {
        method: "GET",
        signal: AbortSignal.timeout(5000),
      });
    } catch {
      throw new JwtVerificationError("UNAVAILABLE", "Unable to fetch Firebase JWKS.");
    }
    if (!res.ok) {
      throw new JwtVerificationError("UNAVAILABLE", "Unable to fetch Firebase JWKS.");
    }
    let body;
    try {
      body = await res.json();
    } catch {
      throw new JwtVerificationError("UNAVAILABLE", "Invalid Firebase JWKS response.");
    }
    if (!body || !Array.isArray(body.keys)) {
      throw new JwtVerificationError("UNAVAILABLE", "Invalid Firebase JWKS response.");
    }
    const cc = res.headers.get("cache-control") || "";
    const maxAgeMatch = cc.match(/max-age=(\d+)/i);
    const maxAgeSec = maxAgeMatch ? Number(maxAgeMatch[1]) : 3600;
    cache = {
      keys: body.keys,
      expiresAtMs: nowMs + Math.max(60, Math.min(maxAgeSec, 86400)) * 1000,
    };
    return cache.keys;
  };
}

/**
 * Verifies a Firebase ID Token (RS256) using WebCrypto.
 * @param {string} token
 * @param {{
 *   projectId: string,
 *   jwksFetcher?: (forceRefresh?: boolean) => Promise<Array<JsonWebKey & { kid?: string }>>,
 *   now?: () => number,
 *   clockSkewSeconds?: number,
 * }} options
 * @returns {Promise<{ uid: string, email: string | null, claims: Record<string, unknown> }>}
 */
export async function verifyFirebaseIdToken(token, options) {
  const {
    projectId,
    jwksFetcher = createCachedJwksFetcher(),
    now = () => Math.floor(Date.now() / 1000),
    clockSkewSeconds = DEFAULT_CLOCK_SKEW_SECONDS,
  } = options || {};

  if (!projectId || typeof projectId !== "string") {
    throw new Error("verifyFirebaseIdToken requires projectId.");
  }
  if (!token || typeof token !== "string") {
    throw new JwtVerificationError("UNAUTHENTICATED", "Missing bearer token.");
  }

  const parts = token.split(".");
  if (parts.length !== 3) {
    throw new JwtVerificationError("UNAUTHENTICATED", "Invalid JWT structure.");
  }
  const [headerB64, payloadB64, signatureB64] = parts;

  let header;
  let claims;
  let signature;
  try {
    header = JSON.parse(textDecoder.decode(base64UrlDecode(headerB64)));
    claims = JSON.parse(textDecoder.decode(base64UrlDecode(payloadB64)));
    signature = base64UrlDecode(signatureB64);
  } catch {
    throw new JwtVerificationError("UNAUTHENTICATED", "Unable to decode JWT segments.");
  }

  if (!header || header.alg !== "RS256" || typeof header.kid !== "string" || !header.kid) {
    throw new JwtVerificationError("UNAUTHENTICATED", "Unsupported JWT algorithm or missing kid.");
  }

  const expectedIss = `https://securetoken.google.com/${projectId}`;
  if (!claims || typeof claims !== "object") {
    throw new JwtVerificationError("UNAUTHENTICATED", "Invalid JWT claims.");
  }
  if (claims.iss !== expectedIss) {
    throw new JwtVerificationError("UNAUTHENTICATED", "Invalid token issuer.");
  }
  if (claims.aud !== projectId) {
    throw new JwtVerificationError("UNAUTHENTICATED", "Invalid token audience.");
  }
  if (typeof claims.sub !== "string" || !claims.sub.trim() || claims.sub.length > 128) {
    throw new JwtVerificationError("UNAUTHENTICATED", "Invalid token subject.");
  }

  const currentSec = now();
  if (typeof claims.exp !== "number" || claims.exp <= currentSec) {
    throw new JwtVerificationError("UNAUTHENTICATED", "Token has expired.");
  }
  if (typeof claims.iat !== "number" || claims.iat > currentSec + clockSkewSeconds) {
    throw new JwtVerificationError("UNAUTHENTICATED", "Token issued-at claim is invalid.");
  }
  if (
    claims.auth_time !== undefined &&
    (typeof claims.auth_time !== "number" || claims.auth_time > currentSec + clockSkewSeconds)
  ) {
    throw new JwtVerificationError("UNAUTHENTICATED", "Token auth_time claim is invalid.");
  }

  let keys = await jwksFetcher(false);
  let jwk = keys.find((k) => k && k.kid === header.kid);
  if (!jwk) {
    keys = await jwksFetcher(true);
    jwk = keys.find((k) => k && k.kid === header.kid);
  }
  if (!jwk) {
    throw new JwtVerificationError("UNAUTHENTICATED", "Signing key not found for token kid.");
  }

  const cryptoKey = await crypto.subtle.importKey(
    "jwk",
    jwk,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["verify"],
  );

  const signingInput = textEncoder.encode(`${headerB64}.${payloadB64}`);
  const valid = await crypto.subtle.verify(
    "RSASSA-PKCS1-v1_5",
    cryptoKey,
    signature,
    signingInput,
  );
  if (!valid) {
    throw new JwtVerificationError("UNAUTHENTICATED", "Invalid token signature.");
  }

  return {
    uid: claims.sub,
    email: typeof claims.email === "string" ? claims.email : null,
    claims,
  };
}
