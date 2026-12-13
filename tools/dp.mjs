// One-off test client for the DroidPod MCP server.
// usage: node dp.mjs pair <https origin>  |  node dp.mjs list  |  node dp.mjs call <tool> '<json args>'
// The access token is kept in cred.json next to this file (0600). No refresh token is stored: pair again.
import fs from 'node:fs';
import { randomUUID } from 'node:crypto';
import { fileURLToPath } from 'node:url';

const CRED = fileURLToPath(new URL('cred.json', import.meta.url));
const form = o => new URLSearchParams(o);

// Takes https://host[:port], with or without /mcp. Everything the tool talks to is pinned to it.
export function httpsOrigin(input) {
  const u = new URL(input);
  if (u.protocol !== 'https:' || u.username || u.password || u.search || u.hash || !['/', '/mcp'].includes(u.pathname)) {
    throw new Error('need an https origin, such as https://phone.example.ts.net');
  }
  return u.origin;
}

// fetch that never leaves the origin, redirects included.
function pinned(origin, fetchFn) {
  return async (url, opts = {}) => {
    if (new URL(url).origin !== origin) throw new Error('refusing a URL outside the origin ' + origin);
    return fetchFn(url, { ...opts, redirect: 'error' });
  };
}

// A fresh 0600 file renamed over the old one, so a wider mode on the old file does not survive.
export function save(credPath, cred) {
  const tmp = `${credPath}.${randomUUID()}.tmp`;
  try {
    fs.writeFileSync(tmp, JSON.stringify(cred), { mode: 0o600, flag: 'wx' });
    fs.renameSync(tmp, credPath);
  } finally {
    fs.rmSync(tmp, { force: true });
  }
}

export async function pair(input, { fetchFn = fetch, credPath = CRED, log = console.log, sleep = ms => new Promise(r => setTimeout(r, ms)) } = {}) {
  const origin = httpsOrigin(input);
  const request = pinned(origin, fetchFn);
  const meta = await (await request(origin + '/.well-known/oauth-authorization-server')).json();
  if (meta.issuer !== origin) throw new Error('issuer does not match the origin ' + origin);
  for (const key of ['registration_endpoint', 'device_authorization_endpoint', 'token_endpoint']) {
    if (new URL(meta[key]).origin !== origin) throw new Error(key + ' is outside the origin ' + origin);
  }
  const reg = await (await request(meta.registration_endpoint, { method: 'POST', headers: { 'content-type': 'application/json' },
    body: JSON.stringify({ client_name: 'bimo-hub-test', grant_types: ['urn:ietf:params:oauth:grant-type:device_code'], token_endpoint_auth_method: 'none' }) })).json();
  const dev = await (await request(meta.device_authorization_endpoint, { method: 'POST', body: form({ client_id: reg.client_id, scope: 'phone:read phone:control' }) })).json();
  const verify = dev.verification_uri_complete || dev.verification_uri;
  if (new URL(verify).origin !== origin) throw new Error('verification page is outside the origin ' + origin);
  log('VERIFY', verify, 'USER_CODE', dev.user_code);
  let iv = (dev.interval || 5) * 1000;
  for (;;) {
    await sleep(iv);
    const t = await (await request(meta.token_endpoint, { method: 'POST', body: form({ client_id: reg.client_id, device_code: dev.device_code, grant_type: 'urn:ietf:params:oauth:grant-type:device_code' }) })).json();
    if (t.access_token) {
      const { access_token, token_type, expires_in, scope } = t;
      save(credPath, { origin, client_id: reg.client_id, access_token, token_type, expires_in, scope });
      log('PAIRED scope=' + scope);
      return;
    }
    if (t.error === 'slow_down') iv += 5000; else if (t.error !== 'authorization_pending') { log('ERR', t.error); return; }
  }
}

export function connect(cred, fetchFn = fetch) {
  const H = { authorization: 'Bearer ' + cred.access_token, 'content-type': 'application/json', accept: 'application/json, text/event-stream' };
  return async (body, sid) => {
    if (httpsOrigin(cred.origin) !== cred.origin) throw new Error('the stored origin is not an https origin');
    const r = await pinned(cred.origin, fetchFn)(cred.origin + '/mcp', { method: 'POST', headers: sid ? { ...H, 'mcp-session-id': sid } : H, body: JSON.stringify(body) });
    const txt = await r.text(); const sidOut = r.headers.get('mcp-session-id') || sid;
    const data = txt.includes('data:') ? txt.split('\n').filter(l => l.startsWith('data:')).map(l => l.slice(5)).pop() : txt;
    return { status: r.status, sid: sidOut, json: data ? JSON.parse(data) : null };
  };
}

async function main([cmd, a1, a2]) {
  if (cmd === 'pair') return pair(a1);
  if (cmd !== 'call' && cmd !== 'list') return;
  const rpc = connect(JSON.parse(fs.readFileSync(CRED, 'utf8')));
  const init = await rpc({ jsonrpc: '2.0', id: 1, method: 'initialize', params: { protocolVersion: '2025-06-18', capabilities: {}, clientInfo: { name: 'bimo-hub-test', version: '0' } } });
  if (init.status !== 200) { console.log('INIT', init.status, JSON.stringify(init.json)); process.exit(1); }
  await rpc({ jsonrpc: '2.0', method: 'notifications/initialized' }, init.sid);
  const res = cmd === 'list' ? await rpc({ jsonrpc: '2.0', id: 2, method: 'tools/list' }, init.sid)
    : await rpc({ jsonrpc: '2.0', id: 2, method: 'tools/call', params: { name: a1, arguments: a2 ? JSON.parse(a2) : {} } }, init.sid);
  const out = res.json?.result;
  if (cmd === 'list') console.log(out.tools.map(t => t.name).join(' '));
  else for (const p of out?.content || [res.json]) console.log(p.type === 'image' ? `[image ${p.mimeType} ${p.data.length}b64]` : (p.text ?? JSON.stringify(p)).slice(0, 1500));
}

if (process.argv[1] && fs.realpathSync(process.argv[1]) === fileURLToPath(import.meta.url)) await main(process.argv.slice(2));
