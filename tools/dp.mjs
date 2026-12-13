// usage: node dp.mjs pair <origin>   |  node dp.mjs call <tool> '<json args>'
import fs from 'node:fs';
const DIR = new URL('.', import.meta.url).pathname, CRED = DIR + 'cred.json';
const save = o => fs.writeFileSync(CRED, JSON.stringify(o), { mode: 0o600 });
const load = () => JSON.parse(fs.readFileSync(CRED, 'utf8'));
const [cmd, a1, a2] = process.argv.slice(2);
const form = o => new URLSearchParams(o);
if (cmd === 'pair') {
  const origin = a1.replace(/\/mcp$/, '');
  const meta = await (await fetch(origin + '/.well-known/oauth-authorization-server')).json();
  const reg = await (await fetch(meta.registration_endpoint, { method: 'POST', headers: { 'content-type': 'application/json' },
    body: JSON.stringify({ client_name: 'bimo-hub-test', grant_types: ['urn:ietf:params:oauth:grant-type:device_code', 'refresh_token'], token_endpoint_auth_method: 'none' }) })).json();
  const dev = await (await fetch(meta.device_authorization_endpoint, { method: 'POST', body: form({ client_id: reg.client_id, scope: 'phone:read phone:control' }) })).json();
  console.log('VERIFY', dev.verification_uri_complete || dev.verification_uri, 'USER_CODE', dev.user_code);
  let iv = (dev.interval || 5) * 1000;
  for (;;) {
    await new Promise(r => setTimeout(r, iv));
    const t = await (await fetch(meta.token_endpoint, { method: 'POST', body: form({ client_id: reg.client_id, device_code: dev.device_code, grant_type: 'urn:ietf:params:oauth:grant-type:device_code' }) })).json();
    if (t.access_token) { save({ origin, client_id: reg.client_id, token_endpoint: meta.token_endpoint, ...t }); console.log('PAIRED scope=' + t.scope); break; }
    if (t.error === 'slow_down') iv += 5000; else if (t.error !== 'authorization_pending') { console.log('ERR', t.error); break; }
  }
} else if (cmd === 'call' || cmd === 'list') {
  const c = load();
  const H = { authorization: 'Bearer ' + c.access_token, 'content-type': 'application/json', accept: 'application/json, text/event-stream' };
  const rpc = async (body, sid) => {
    const r = await fetch(c.origin + '/mcp', { method: 'POST', headers: sid ? { ...H, 'mcp-session-id': sid } : H, body: JSON.stringify(body) });
    const txt = await r.text(); const sidOut = r.headers.get('mcp-session-id') || sid;
    const data = txt.includes('data:') ? txt.split('\n').filter(l => l.startsWith('data:')).map(l => l.slice(5)).pop() : txt;
    return { status: r.status, sid: sidOut, json: data ? JSON.parse(data) : null };
  };
  const init = await rpc({ jsonrpc: '2.0', id: 1, method: 'initialize', params: { protocolVersion: '2025-06-18', capabilities: {}, clientInfo: { name: 'bimo-hub-test', version: '0' } } });
  if (init.status !== 200) { console.log('INIT', init.status, JSON.stringify(init.json)); process.exit(1); }
  await rpc({ jsonrpc: '2.0', method: 'notifications/initialized' }, init.sid);
  const res = cmd === 'list' ? await rpc({ jsonrpc: '2.0', id: 2, method: 'tools/list' }, init.sid)
    : await rpc({ jsonrpc: '2.0', id: 2, method: 'tools/call', params: { name: a1, arguments: a2 ? JSON.parse(a2) : {} } }, init.sid);
  const out = res.json?.result;
  if (cmd === 'list') console.log(out.tools.map(t => t.name).join(' '));
  else for (const p of out?.content || [res.json]) console.log(p.type === 'image' ? `[image ${p.mimeType} ${p.data.length}b64]` : (p.text ?? JSON.stringify(p)).slice(0, 1500));
}
