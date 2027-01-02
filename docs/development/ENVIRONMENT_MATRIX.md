# UniFlow - Environment matrix

**LOCAL_READY / CLOUD_PENDING**. Target confirmation is not permission to deploy.

| Mode | Firebase | Files | Use |
|---|---|---|---|
| Mock/tests | Fixtures | In-memory or fixture gateway | Unit tests and explicitly labelled independent development |
| Local default | demo-uniflow; Auth/Firestore Emulators | Local Storage Emulator for legacy; File API fixture/local stack | Daily debug; AVD 10.0.2.2, USB 127.0.0.1 with forwarding |
| Cloud candidate | uniflow-dev-9100d, Spark | Supabase uniflow-dev, xcktvpzqjcianiszpfvo, KorZ, eu-west-2 | Targets confirmed by Khoa; deployment candidate still unapproved |
| Release | Approved environment only | Approved private API only | Not accepted or distributed by this checkpoint |

## Read-only inventory and limits

Firebase Android package is vn.hcmus.uniflow. Email/Password and Google providers are enabled. Firestore is Native/Standard, (default), asia-southeast1; current Cloud Rules deny all. Hosting site exists, which does not prove Web Upload is deployed.

Supabase project visibility, ref, org and region were checked through CLI. Free plan and organization Owner role are OWNER_CONFIRMED by Khoa, not independently verified through the CLI. Do not use local config project_id uniflow-poc1 as the cloud target.

## Configuration

| Setting | Location | Meaning |
|---|---|---|
| firebaseEnvironment | Gradle property | emulator by default; explicit cloud opt-in |
| firebaseEmulatorHost | Gradle property | 10.0.2.2 AVD or 127.0.0.1 forwarded USB |
| learningFilesApiUrl | Gradle property | Explicit Files API URL; no sandbox fallback |
| Demo Firebase fixture | android/app/src/debug/google-services.json | Generated, ignored |
| Cloud Firebase config | android/app/google-services.json | Supplied privately, ignored |
| FIREBASE_PROJECT_ID | Edge Secret | uniflow-dev-9100d; existing secret name verified |
| FIREBASE_SERVICE_ACCOUNT_BASE64 | Edge Secret | Server credential only, never client/Git |
| UNIFLOW_CRON_SECRET | Edge Secret | Server maintenance authentication |
| UNIFLOW_WEB_ORIGINS | Edge Secret | Exact approved Web origin allow-list |
| SUPABASE_URL / SUPABASE_SERVICE_ROLE_KEY | Edge runtime | Do not recreate or overwrite |

Current expected Web origin is https://uniflow-dev-9100d.web.app. A candidate API URL is https://xcktvpzqjcianiszpfvo.supabase.co/functions/v1/files-api. Neither value proves hosted acceptance.

Firebase Auth UID is the sole identity. Firestore owns business metadata/ACL. Supabase holds private bytes and Edge/Cron compute. No Blaze, Firebase Functions/Storage deployment, parallel Supabase Auth, business PostgreSQL migration or Gemini setup is authorized.

## Configuration inventory

| Input | Status | Consumer and scope |
|---|---|---|
| FIREBASE_PROJECT_ID | CONFIGURED / CLOUD_PENDING | Edge runtime. Existing Cloud secret, local client file also records target |
| FIREBASE_WEB_API_KEY, FIREBASE_WEB_APP_ID, FIREBASE_WEB_AUTH_DOMAIN | CONFIGURED | Local Web generator input. Current Web code uses API key and auth domain; app ID verifies target |
| UNIFLOW_FILES_API_URL | CONFIGURED / CLOUD_PENDING | Generator input maps to Web endpoint. Android uses separate learningFilesApiUrl property |
| UNIFLOW_WEB_ORIGINS | CONFIGURED / CLOUD_PENDING | Generator validates origin. Edge secret is still pending |
| FIREBASE_SERVICE_ACCOUNT_BASE64 | AGENT_GENERATED / CLOUD_PENDING | Secret helper derives from existing JSON in memory. No client needs it |
| UNIFLOW_CRON_SECRET | AGENT_GENERATED / CLOUD_PENDING | Existing private file, helper reads it. No client needs it |
| SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY | RUNTIME_AUTOMATIC | Supabase Edge supplies these. Never recreate |
| firebaseEnvironment, firebaseEmulatorHost, firebaseFunctionsRegion, learningFilesApiUrl | USER_INPUT_REQUIRED when overriding defaults | Android Gradle properties. Default debug uses emulator and empty Files API URL |
| FIREBASE_AUTH_EMULATOR_HOST, FIRESTORE_EMULATOR_HOST | RUNTIME_AUTOMATIC / CONFIGURED | Firebase emulators:exec supplies them; integration guards against Cloud |
| UNIFLOW_LOCAL_STORAGE_URL, UNIFLOW_LOCAL_STORAGE_SERVICE_ROLE_KEY, UNIFLOW_LOCAL_STORAGE_DIRECT | NOT_REQUIRED for normal Emulator | Optional local Supabase Storage integration |
| UNIFLOW_POC_EDGE_URL, UNIFLOW_POC_FIREBASE_TOKEN_A, UNIFLOW_POC_FIREBASE_TOKEN_B | CLOUD_PENDING | Hosted smoke only after approved deployment |
| UNIFLOW_RUN_BROWSER_INTEGRATION, UNIFLOW_RUN_ANDROID_INTEGRATION, UNIFLOW_ADB, UNIFLOW_ANDROID_DEVICE, UNIFLOW_PR_ANDROID_SCREENSHOT_DIR | NOT_REQUIRED for normal Emulator | Optional test harness controls |
| CI secrets and variables | NOT_REQUIRED | Inspected workflows use no repository secret or vars references |

The Web implementation uses a REST client and does not consume messagingSenderId. Client Firebase configuration is public application configuration and is not a server credential. Preserve the tracked placeholder and generate a separate staging artifact.
