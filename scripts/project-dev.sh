#!/usr/bin/env bash
# TV3 emulator workflow and explicit cloud phone builds. No Cloud deployment.
set -euo pipefail
repo_dir="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$repo_dir"

node_major="$(node -p 'process.versions.node.split(".")[0]')"
if [[ "$node_major" != 22 ]]; then
  printf '%s\n' "Node 22 is required by functions/package.json (current: $node_major). Select Node 22, for example with nvm use 22, then retry." >&2
  exit 1
fi

# The repository's Gradle daemon uses JDK 25; Firebase also needs a modern JDK.
cached_jdk="$HOME/.gradle/jdks/eclipse_adoptium-25-amd64-linux.2"
if [[ -n "${JAVA_HOME:-}" && -x "$JAVA_HOME/bin/java" ]]; then
  export PATH="$JAVA_HOME/bin:$PATH"
elif [[ -x "$cached_jdk/bin/java" ]]; then
  export JAVA_HOME="$cached_jdk"
  export PATH="$JAVA_HOME/bin:$PATH"
fi
if [[ -n "${FIREBASE_CLI:-}" ]]; then
  firebase_cmd=("$FIREBASE_CLI")
elif command -v firebase >/dev/null 2>&1; then
  firebase_cmd=(firebase)
else
  firebase_cmd=(npx --yes firebase-tools)
fi

prepare_backend() {
  node scripts/project-ai-env.mjs
  if [[ ! -d functions/node_modules ]]; then npm ci --prefix functions; fi
  npm run build --prefix functions
}
fixture() {
  if [[ ! -f android/app/google-services.json && ! -f android/app/src/debug/google-services.json ]]; then
    node firebase/tests/write-demo-google-services.mjs
  fi
}
ports_free() {
  node --input-type=module <<'JS'
import net from 'node:net';
const busy = [];
for (const port of [8080, 9099, 5001, 4400]) {
  const open = await new Promise(resolve => {
    const socket = net.connect({ host: '127.0.0.1', port });
    socket.setTimeout(500);
    socket.once('connect', () => { socket.destroy(); resolve(true); });
    socket.once('error', () => resolve(false));
    socket.once('timeout', () => { socket.destroy(); resolve(false); });
  });
  if (open) busy.push(port);
}
if (busy.length) {
  console.error(`Ports already in use: ${busy.join(', ')}. If your local suite is running, use the phone command in another terminal. Stop that suite with Ctrl+C before starting services or isolated tests again.`);
  process.exit(1);
}
JS
}
case "${1:-}" in
  services)
    ports_free
    prepare_backend
    mkdir -p .firebase
    persist_args=(--export-on-exit .firebase/project-dev-data)
    if [[ -f .firebase/project-dev-data/firebase-export-metadata.json ]]; then
      persist_args+=(--import .firebase/project-dev-data)
    fi
    exec "${firebase_cmd[@]}" emulators:start --config firebase/firebase.json --only auth,firestore,functions --project demo-uniflow "${persist_args[@]}"
    ;;
  stop)
    node --input-type=module <<'JS'
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
const locator = path.join(os.tmpdir(), 'hub-demo-uniflow.json');
if (!fs.existsSync(locator)) { console.log('No demo-uniflow suite is registered.'); process.exit(0); }
const { pid } = JSON.parse(fs.readFileSync(locator, 'utf8'));
if (!Number.isSafeInteger(pid) || pid < 2) throw new Error('Invalid local emulator PID');
let args;
try { args = execFileSync('ps', ['-p', String(pid), '-o', 'args='], { encoding: 'utf8' }); }
catch { console.error('The registered emulator process is gone. Inspect leftover ports with ss -ltnp.'); process.exit(1); }
if (!args.includes('firebase') || !args.includes('emulators:start') || !/--project\s+demo-uniflow(?:\s|$)/.test(args)) {
  throw new Error('PID does not match the demo-uniflow suite; no process was stopped.');
}
process.kill(pid, 'SIGINT');
for (let attempt = 0; attempt < 40; attempt++) {
  await new Promise(resolve => setTimeout(resolve, 500));
  try { process.kill(pid, 0); }
  catch { console.log('Local demo suite stopped; development data exported on exit.'); process.exit(0); }
}
console.log('Shutdown requested. Check the services log for export completion before restarting.');
JS
    ;;
  phone|mock-phone)
    node --input-type=module <<'JS'
const response = await fetch('http://127.0.0.1:4400/emulators').catch(() => null);
if (!response?.ok) { console.error('Start bash scripts/project-dev.sh services in another terminal first.'); process.exit(1); }
const emulators = await response.json();
if (!['auth', 'firestore', 'functions'].every(name => emulators[name])) {
  console.error('The suite must include auth, firestore AND functions. Restart it with the services command.'); process.exit(1);
}
JS
    if [[ -n "${ANDROID_SERIAL:-}" ]]; then adb_cmd=(adb -s "$ANDROID_SERIAL"); else adb_cmd=(adb -d); fi
    "${adb_cmd[@]}" get-state
    build_args=()
    package=vn.hcmus.uniflow
    if [[ "$1" == mock-phone ]]; then
      node firebase/tests/seed-project-team.mjs
      build_args+=(-PseparateLocalApp=true)
      package=vn.hcmus.uniflow.local
    else
      node firebase/tests/emulator-smoke.mjs --seed
      fixture
    fi
    (cd android && bash ./gradlew assembleDebug -PfirebaseEnvironment=emulator -PfirebaseEmulatorHost=127.0.0.1 -PprojectBackend=firebase "${build_args[@]}")
    for port in 9099 8080 5001; do "${adb_cmd[@]}" reverse "tcp:$port" "tcp:$port"; done
    "${adb_cmd[@]}" install -r android/app/build/outputs/apk/debug/app-debug.apk
    "${adb_cmd[@]}" shell am force-stop "$package"
    "${adb_cmd[@]}" shell am start -n "$package/vn.hcmus.uniflow.MainActivity"
    if [[ "$1" == mock-phone ]]; then
      printf '%s\n' 'Choose a test role in UniFlow Local. Keep USB connected and the local services running.'
    else
      printf '%s\n' 'Sign in: a@abc.cc / 12345678. Keep the USB cable connected and the services terminal running.'
    fi
    ;;
  cloud-phone)
    node --input-type=module <<'JS'
import fs from 'node:fs';
const path = 'android/app/google-services.json';
if (!fs.existsSync(path)) throw new Error(`Download your Firebase Android config to ${path} first.`);
const config = JSON.parse(fs.readFileSync(path, 'utf8'));
const project = config.project_info?.project_id;
const client = config.client?.find(c => c.client_info?.android_client_info?.package_name === 'vn.hcmus.uniflow');
if (!project || project.startsWith('demo-') || !client) throw new Error('Cloud config must name a real project and Android package vn.hcmus.uniflow.');
console.log(`Cloud phone target: ${project}. This command does not deploy backend services or seed accounts.`);
if (!client.oauth_client?.some(c => c.client_type === 3)) console.log('Google OAuth config is absent. Enable Google provider, register the signing SHA-1 and download an updated JSON for Google Sign-In.');
JS
    if [[ -n "${ANDROID_SERIAL:-}" ]]; then adb_cmd=(adb -s "$ANDROID_SERIAL"); else adb_cmd=(adb -d); fi
    "${adb_cmd[@]}" get-state
    (cd android && bash ./gradlew assembleDebug -PfirebaseEnvironment=cloud "-PfirebaseFunctionsRegion=${FIREBASE_FUNCTIONS_REGION:-us-central1}")
    "${adb_cmd[@]}" install -r android/app/build/outputs/apk/debug/app-debug.apk
    "${adb_cmd[@]}" shell am force-stop vn.hcmus.uniflow
    "${adb_cmd[@]}" shell am start -n vn.hcmus.uniflow/.MainActivity
    printf '%s\n' 'Cloud app opened. Use an account in the selected Firebase project; local demo accounts are separate.'
    ;;
  test)
    ports_free
    prepare_backend
    npm test --prefix functions
    fixture
    (cd android && bash ./gradlew assembleDebug testDebugUnitTest lintDebug -PfirebaseEnvironment=emulator -PfirebaseEmulatorHost=127.0.0.1 -PprojectBackend=firebase)
    exec "${firebase_cmd[@]}" emulators:exec --config firebase/firebase.json --only auth,firestore,functions --project demo-uniflow \
      'node firebase/tests/emulator-smoke.mjs && node firebase/tests/project-mvp-smoke.mjs && node firebase/tests/project-p1-smoke.mjs'
    ;;
  *) printf '%s\n' 'Usage: bash scripts/project-dev.sh services|phone|mock-phone|cloud-phone|stop|test'; exit 2 ;;
esac
