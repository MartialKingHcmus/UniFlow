import { mkdirSync, writeFileSync } from 'node:fs';
import { dirname, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';

// A public demo-only build fixture. Android debug uses the same demo project in FirebaseServices.
const target = resolve(dirname(fileURLToPath(import.meta.url)),
  '../../android/app/src/debug/google-services.json');
const config = {
  project_info: {
    project_number: '1234567890',
    project_id: 'demo-uniflow',
    storage_bucket: 'demo-uniflow.appspot.com'
  },
  client: [{
    client_info: {
      mobilesdk_app_id: '1:1234567890:android:0123456789abcdef',
      android_client_info: { package_name: 'vn.hcmus.uniflow' }
    },
    api_key: [{ current_key: 'demo-uniflow-local-only' }]
  }],
  configuration_version: '1'
};

mkdirSync(dirname(target), { recursive: true });
writeFileSync(target, `${JSON.stringify(config, null, 2)}\n`, { flag: 'wx' });
console.log('Created ignored debug-only Google Services demo fixture for CI.');
