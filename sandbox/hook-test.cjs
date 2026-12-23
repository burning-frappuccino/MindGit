const fs=require("node:fs"),p=require("node:path"),assert=require("node:assert/strict");
const {spawnSync}=require("node:child_process"),{randomUUID}=require("node:crypto");
fs.mkdirSync(p.join(__dirname,'tmp'),{recursive:true});
const cwd=fs.mkdtempSync(p.join(__dirname,"tmp","hook-"));
fs.mkdirSync(p.join(cwd,'hooks'));
fs.copyFileSync(p.join(__dirname,'..','hooks','focus.cjs'),p.join(cwd,'hooks','focus.cjs'));
const hook=JSON.parse(fs.readFileSync(p.join(__dirname,'..','hooks','hooks.json'))).hooks.UserPromptSubmit[0].hooks[0];
const signal=p.join(cwd,'.mindgit','active.local');
function test(data){
 const r=spawnSync(process.execPath,[hook.command.split(' ')[1]],{cwd,input:JSON.stringify(data)});
 assert.equal(r.status,0);assert.equal(r.stdout.length,0);
}
const sid=randomUUID();
const a={hook_event_name:"UserPromptSubmit",session_id:sid,cwd,transcript_path:p.join(cwd,"rollout-"+sid+".jsonl"),prompt:"NOT_FOR_STORAGE"};
test({...a,hook_event_name:"Stop"});test({...a,cwd:__dirname});assert(!fs.existsSync(signal));
test(a);const x=JSON.parse(fs.readFileSync(signal));assert.equal(x.session_id,sid);
assert.deepEqual(Object.keys(x).sort(),["cwd","nonce","session_id","transcript_path"]);
const b=randomUUID();test({...a,session_id:b,transcript_path:p.join(cwd,"rollout-"+b+".jsonl")});
assert.equal(JSON.parse(fs.readFileSync(signal)).session_id,b);
console.log("PASS: A -> B selection; no prompt in signal; Stop and foreign cwd ignored");

