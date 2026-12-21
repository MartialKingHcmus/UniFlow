import { readFile, writeFile, mkdir } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';

// Generate the Edge-compatible copy from the SAME tested handlers, never maintain two implementations.
const root = new URL('../', import.meta.url);
const files = ['project/commands.ts', 'project/memberSlots.ts', 'project/meetingAvailability.ts', 'project/projectBlueprint.ts', 'project/projectTemplates.ts', 'project/p1.ts', 'project/validation.ts', 'project/p1Validation.ts', 'project/fileValidation.ts',
  'ai/projectGemini.ts', 'ai/draftNewProject.ts', 'ai/geminiClient.ts'];
for (const name of files) {
  const target = new URL(`supabase/functions/project-api/_shared/${name}`, root);
  await mkdir(new URL('./', target), { recursive: true });
  const source = (await readFile(new URL(`functions/src/${name}`, root), 'utf8'))
    .replace(/from "(\.[^"]+)"/g, (_, path) => `from "${path}.ts"`)
    .replace(/from "firebase-admin\//g, 'from "npm:firebase-admin@14.5.1/')
    .replace(/from "firebase-functions\//g, 'from "npm:firebase-functions@7.4.0/');
  await writeFile(target, source);
}
const launcher = await readFile(new URL('android/app/src/main/res/drawable-nodpi/ic_launcher_art.png', root));
await writeFile(new URL('supabase/functions/project-api/_shared/webhookAvatar.ts', root),
  `export const webhookAvatar = "data:image/png;base64,${launcher.toString('base64')}";\n`);
console.log(`Prepared ${files.length} shared modules for Supabase at ${fileURLToPath(new URL('supabase/functions/project-api/_shared/', root))}`);
