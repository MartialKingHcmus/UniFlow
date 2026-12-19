import { cert, getApps, initializeApp } from "npm:firebase-admin@14.5.1/app";
import { initializeFirestore } from "npm:firebase-admin@14.5.1/firestore";
import { OAuth2Client } from "npm:google-auth-library@11.4.1";

const local = Deno.env.get("UNIFLOW_LOCAL_TEST") === "true";
if (local) {
  if (Deno.env.get("GCLOUD_PROJECT") !== "demo-uniflow" ||
      !Deno.env.get("FIRESTORE_EMULATOR_HOST") || !Deno.env.get("FIREBASE_AUTH_EMULATOR_HOST")) {
    throw new Error("Local mode requires the demo Auth and Firestore services");
  }
} else {
  for (const name of ["FIRESTORE_EMULATOR_HOST", "FIREBASE_AUTH_EMULATOR_HOST"]) {
    if (Deno.env.get(name)) throw new Error("Cloud mode cannot use local Firebase services");
  }
}
if (!getApps().length) {
  const encoded = Deno.env.get("FIREBASE_SERVICE_ACCOUNT_BASE64");
  const account = !local && encoded ? JSON.parse(atob(encoded)) : null;
  const app = local ? initializeApp({ projectId: "demo-uniflow" }) : initializeApp({ credential: cert(account) });
  // Edge runtime uses HTTP, not native gRPC channels.
  const db = initializeFirestore(app, { preferRest: true });
  if (local) {
    // REST fallback asks for an auth client even against the local service.
    // This inert credential works ONLY with the demo-only guards above.
    const auth = new OAuth2Client();
    auth.setCredentials({ access_token: "owner", expiry_date: Date.now() + 86400000 });
    db.settings({ auth } as Parameters<typeof db.settings>[0]);
  }
}
