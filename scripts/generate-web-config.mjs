#!/usr/bin/env node
import fs from 'node:fs';
import path from 'node:path';

// Writes a new staging file only. Never alters the tracked placeholder.
try {
  const [input, output, ...extra] = process.argv.slice(2);
  if (!input || !output || extra.length || !path.isAbsolute(input) || !path.isAbsolute(output)) throw Error('Supply absolute input and output paths');
  const project = 'uniflow-dev-9100d';
  const endpoint = 'https://xcktvpzqjcianiszpfvo.supabase.co/functions/v1/files-api';
  const keys = ['FIREBASE_PROJECT_ID', 'FIREBASE_WEB_AUTH_DOMAIN', 'UNIFLOW_WEB_ORIGINS', 'UNIFLOW_FILES_API_URL', 'FIREBASE_WEB_API_KEY', 'FIREBASE_WEB_APP_ID'];
  const data = {};
  for (const line of fs.readFileSync(input, 'utf8').split(/\r?\n/)) {
    if (!line || line.startsWith('#')) continue;
    const match = /^([A-Z_]+)=([^\r\n]*)$/.exec(line);
    if (!match || !keys.includes(match[1]) || Object.hasOwn(data, match[1])) throw Error('Invalid or duplicate input field');
    data[match[1]] = match[2];
  }
  if (keys.some(k => !data[k])) throw Error('Missing required client field');
  if (data.FIREBASE_PROJECT_ID !== project ||
      data.FIREBASE_WEB_AUTH_DOMAIN !== project + '.firebaseapp.com' ||
      data.UNIFLOW_WEB_ORIGINS !== 'https://' + project + '.web.app' ||
      data.UNIFLOW_FILES_API_URL !== endpoint ||
      !/^1:971569847695:web:[a-f0-9]+$/.test(data.FIREBASE_WEB_APP_ID) ||
      !/^AIza[\w-]{20,}$/.test(data.FIREBASE_WEB_API_KEY)) throw Error('Unexpected project or client configuration');
  const config = { apiKey: data.FIREBASE_WEB_API_KEY, authDomain: data.FIREBASE_WEB_AUTH_DOMAIN, projectId: project, endpoint };
  fs.writeFileSync(output, 'export const FIREBASE_CONFIG = Object.freeze(' + JSON.stringify(config, null, 2) + ');\n', { flag: 'wx', mode: 0o600 });
  console.log('Client config generated in a new staging file. No deployment performed.');
} catch (error) {
  console.error('Client configuration failed:', error.message);
  process.exitCode = 1;
}
