import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';

const root=path.resolve(path.dirname(fileURLToPath(import.meta.url)),'..');
const envFile=path.join(root,'.env');
const values=new Map();
if(fs.existsSync(envFile)) for(const line of fs.readFileSync(envFile,'utf8').split(/\r?\n/)) {
  const match=line.match(/^([A-Z_]+)=(.*)$/); if(match) values.set(match[1],match[2].trim());
}
const secret=path.join(root,'functions/.secret.local');
if(values.has('GEMINI_API_KEY') || !fs.existsSync(secret)) {
  const lines=fs.existsSync(secret)?fs.readFileSync(secret,'utf8').split(/\r?\n/).filter(l=>l && !l.startsWith('GEMINI_API_KEY=')):[];
  lines.push(`GEMINI_API_KEY=${values.get('GEMINI_API_KEY')??''}`);
  fs.writeFileSync(secret,lines.join('\n')+'\n',{mode:0o600}); fs.chmodSync(secret,0o600);
}
const model=values.get('GEMINI_MODEL');
if(model) {
  if(!/^[a-zA-Z0-9.-]+$/.test(model)) throw new Error('Invalid GEMINI_MODEL; values hidden.');
  const file=path.join(root,'functions/.env');
  const lines=fs.existsSync(file)?fs.readFileSync(file,'utf8').split(/\r?\n/).filter(l=>l && !l.startsWith('GEMINI_MODEL=') && !l.startsWith('GEMINI_API_KEY=')):[];
  lines.push(`GEMINI_MODEL=${model}`); fs.writeFileSync(file,lines.join('\n')+'\n',{mode:0o600});
}
console.log('Prepared local Functions AI configuration. Secrets hidden; no Cloud changes.');
