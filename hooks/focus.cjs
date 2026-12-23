'use strict';
// No prompt, assistant reply, tool result or transcript contents are persisted.
const fs = require('node:fs');
const path = require('node:path');
const { randomUUID } = require('node:crypto');
const root = path.resolve(__dirname,'..');
function select(event) {
  const {session_id, transcript_path, cwd, hook_event_name} = event;
  if (hook_event_name !== 'UserPromptSubmit' || event.agent_id || event.parent_session_id) return;
  if (typeof cwd !== 'string' || path.relative(root,path.resolve(cwd)) !== '') return;
  if (typeof transcript_path !== 'string' || !path.isAbsolute(transcript_path)) return;
  if (!/^[0-9a-f-]{36}$/i.test(session_id) || !transcript_path.endsWith('-'+session_id+'.jsonl')) return;
  const state = path.join(root,'.mindgit');
  fs.mkdirSync(state,{recursive:true,mode:0o700});
  if (fs.lstatSync(state).isSymbolicLink()) return;
  const nonce = randomUUID();
  const temp = path.join(state,nonce+'.tmp');
  fs.writeFileSync(temp,JSON.stringify({session_id,transcript_path,cwd,nonce}),{flag:'wx',mode:0o600});
  fs.renameSync(temp,path.join(state,'active.local'));
}
try { select(JSON.parse(fs.readFileSync(0,'utf8'))); } catch { /* Never block the user's turn. */ }
