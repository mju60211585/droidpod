import test from 'node:test';
import assert from 'node:assert/strict';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { httpsOrigin, pair, save, connect } from './dp.mjs';

const O = 'https://phone.example.ts.net';
const tmp = () => path.join(fs.mkdtempSync(path.join(os.tmpdir(), 'dp-')), 'cred.json');
const META = {
  issuer: O,
  registration_endpoint: O + '/oauth/register',
  device_authorization_endpoint: O + '/oauth/device',
  token_endpoint: O + '/oauth/token',
};
const TOKEN = { access_token: 'at', refresh_token: 'rt', token_type: 'Bearer', expires_in: 3600, scope: 'phone:read', origin: 'https://evil.example', extra: 1 };

function server({ meta = META, token = TOKEN, verify = O + '/oauth/device/verify' } = {}) {
  const seen = [];
  const fetchFn = async (url, opts = {}) => {
    seen.push({ url: String(url), opts });
    const body = String(url).includes('.well-known') ? meta
      : String(url).endsWith('/register') ? { client_id: 'c1' }
      : String(url).endsWith('/device') ? { device_code: 'd', user_code: 'U', verification_uri: verify, interval: 0 }
      : token;
    return { status: 200, headers: new Headers(), json: async () => body, text: async () => JSON.stringify(body) };
  };
  return { seen, fetchFn };
}
const run = (s, credPath) => pair(O + '/mcp', { fetchFn: s.fetchFn, credPath, log: () => {}, sleep: async () => {} });

test('only an https origin is accepted', () => {
  assert.equal(httpsOrigin(O + '/mcp'), O);
  for (const bad of ['http://phone.example.ts.net', 'https://u:p@phone.example.ts.net', 'ftp://x', 'nonsense', undefined]) {
    assert.throws(() => httpsOrigin(bad), String(bad));
  }
});

test('issuer and endpoints are pinned to the origin', async () => {
  for (const key of Object.keys(META)) {
    const s = server({ meta: { ...META, [key]: 'https://evil.example/x' } });
    await assert.rejects(run(s, tmp()), /origin|issuer/, key);
    assert.ok(s.seen.every(r => r.url.startsWith(O + '/')), key);
  }
});

test('a foreign verification page is refused', async () => {
  await assert.rejects(run(server({ verify: 'https://evil.example/v' }), tmp()), /origin/);
});

test('redirects are refused on every request', async () => {
  const s = server();
  await run(s, tmp());
  assert.ok(s.seen.length >= 4 && s.seen.every(r => r.opts.redirect === 'error'));
});

test('only named token fields are stored, and no refresh token', async () => {
  const cred = tmp();
  await run(server(), cred);
  assert.deepEqual(JSON.parse(fs.readFileSync(cred, 'utf8')),
    { origin: O, client_id: 'c1', access_token: 'at', token_type: 'Bearer', expires_in: 3600, scope: 'phone:read' });
});

test('a wide-open credential file ends up 0600 with no temp file left', () => {
  const cred = tmp();
  fs.writeFileSync(cred, '{}');
  fs.chmodSync(cred, 0o644);
  save(cred, { origin: O });
  assert.equal(fs.statSync(cred).mode & 0o777, 0o600);
  assert.deepEqual(fs.readdirSync(path.dirname(cred)), ['cred.json']);
});

test('the bearer token only goes to a stored https origin', async () => {
  for (const origin of ['http://phone.example.ts.net', O + '/elsewhere']) {
    const s = server();
    await assert.rejects(async () => connect({ origin, access_token: 'at' }, s.fetchFn)('initialize', {}));
    assert.equal(s.seen.length, 0);
  }
  const s = server();
  await connect({ origin: O, access_token: 'at' }, s.fetchFn)({ jsonrpc: '2.0' });
  assert.equal(s.seen[0].url, O + '/mcp');
  assert.equal(s.seen[0].opts.redirect, 'error');
});
