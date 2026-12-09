// Сервер «сейчас играет» Yfeekogram. Разработчик: @yfeeeee
// Без зависимостей. Подписи: ECDSA P-256 (SHA-256), ключ клиента закрепляется за Telegram ID при первой отправке.
// Трек видят все пользователи Yfeekogram (запрашивать может только тот, чей ключ зарегистрирован). Треки живут в памяти и протухают за 10 минут.
const http = require('http');
const crypto = require('crypto');
const fs = require('fs');
const path = require('path');

const PORT = process.env.PORT || 3000;
const DATA_DIR = process.env.DATA_DIR || '/data';
const FRESH_MS = 10 * 60 * 1000;
const SKEW_MS = 5 * 60 * 1000;

let keys = {}; // uid -> base64(SPKI)
const KEYFILE = path.join(DATA_DIR, 'keys.json');
try { fs.mkdirSync(DATA_DIR, { recursive: true }); keys = JSON.parse(fs.readFileSync(KEYFILE, 'utf8')); } catch (e) { keys = {}; }
function saveKeys() { try { fs.writeFileSync(KEYFILE, JSON.stringify(keys)); } catch (e) { console.error('keys save', e.message); } }

const tracks = new Map(); // uid -> {title, artist, playing, ts, allow:Set}
const hits = new Map();

function limited(ip) {
  const now = Date.now();
  const h = (hits.get(ip) || []).filter(t => now - t < 60000);
  h.push(now);
  hits.set(ip, h);
  return h.length > 120;
}

function verify(pkB64, message, sigB64) {
  try {
    const pub = crypto.createPublicKey({ key: Buffer.from(pkB64, 'base64'), format: 'der', type: 'spki' });
    return crypto.verify('sha256', Buffer.from(message), pub, Buffer.from(sigB64, 'base64'));
  } catch (e) { return false; }
}

function send(res, code, obj) {
  const b = JSON.stringify(obj);
  res.writeHead(code, { 'content-type': 'application/json; charset=utf-8', 'cache-control': 'no-store' });
  res.end(b);
}

function body(req) {
  return new Promise((ok, no) => {
    let s = '';
    req.on('data', c => { s += c; if (s.length > 4096) { req.destroy(); no(new Error('big')); } });
    req.on('end', () => { try { ok(JSON.parse(s || '{}')); } catch (e) { no(e); } });
  });
}

// чистим память: устаревшие треки и счётчики запросов
setInterval(() => {
  const now = Date.now();
  for (const [k, t] of tracks) if (now - t.ts > FRESH_MS * 3) tracks.delete(k);
  for (const [k, h] of hits) if (!h.length || now - h[h.length - 1] > 120000) hits.delete(k);
}, 60000).unref();

const OWNER_ID = process.env.OWNER_ID || '993958415';
const GH_REPO = process.env.GH_REPO || 'den1511bol/yfeekogram';
const GH_REF = process.env.GH_REF || 'ccr-51f3a556-92ho6k';
function ghDispatch(target) {
  return new Promise(resolve => {
    const data = JSON.stringify({ ref: GH_REF, inputs: { user_id: target } });
    const rq = require('https').request({
      host: 'api.github.com', method: 'POST', timeout: 10000,
      path: `/repos/${GH_REPO}/actions/workflows/issue-badge.yml/dispatches`,
      headers: { 'Authorization': 'Bearer ' + process.env.GH_TOKEN.trim(), 'Accept': 'application/vnd.github+json', 'User-Agent': 'yfee-np', 'Content-Type': 'application/json', 'Content-Length': Buffer.byteLength(data) }
    }, r => {
      let t = ''; r.on('data', c => { if (t.length < 2000) t += c; });
      r.on('end', () => { let m = ''; try { m = JSON.parse(t).message || ''; } catch (e) {} resolve({ code: r.statusCode, msg: m }); });
    });
    rq.on('error', e => resolve({ code: 0, msg: e.message }));
    rq.on('timeout', () => { rq.destroy(); });
    rq.end(data);
  });
}

const isUid = v => /^\d{1,15}$/.test(String(v));
const clip = (v, n) => String(v == null ? '' : v).slice(0, n);

http.createServer(async (req, res) => {
  const ip = (req.headers['x-forwarded-for'] || req.socket.remoteAddress || '').split(',')[0].trim();
  if (limited(ip)) return send(res, 429, { error: 'rate' });
  const url = new URL(req.url, 'http://x');
  try {
    if (req.method === 'GET' && url.pathname === '/') return send(res, 200, { ok: true, service: 'yfee-nowplaying' });

    // отправка трека
    if (req.method === 'POST' && url.pathname === '/v1/np') {
      const b = await body(req);
      const { uid, pk, ts, sig } = b;
      if (!isUid(uid) || !pk || !sig || !Number.isFinite(ts)) return send(res, 400, { error: 'bad' });
      if (Math.abs(Date.now() - ts) > SKEW_MS) return send(res, 400, { error: 'time' });
      const title = clip(b.title, 200), artist = clip(b.artist, 200), playing = b.playing ? 1 : 0;
      const allow = Array.isArray(b.allow) ? b.allow.filter(isUid).slice(0, 500).map(String) : [];
      const msg = `np:v1:${uid}:${ts}:${title}|${artist}|${playing}|${allow.join(',')}`;
      if (keys[uid] && keys[uid] !== pk) return send(res, 403, { error: 'key' });
      if (!verify(pk, msg, sig)) return send(res, 403, { error: 'sig' });
      if (!keys[uid]) { keys[uid] = pk; saveKeys(); }
      tracks.set(String(uid), { title, artist, playing, ts: Date.now(), allow: new Set(allow) });
      return send(res, 200, { ok: true });
    }

    // выдача значка: подписывает только разработчик; токен GitHub хранится в переменной GH_TOKEN на сервере
    if (req.method === 'POST' && url.pathname === '/v1/badge') {
      const b = await body(req);
      const { ts, sig, target } = b;
      if (!process.env.GH_TOKEN) return send(res, 503, { error: 'notoken' });
      if (!isUid(target) || !sig || !Number.isFinite(ts) || Math.abs(Date.now() - ts) > SKEW_MS) return send(res, 400, { error: 'bad' });
      const ok = keys[OWNER_ID] && verify(keys[OWNER_ID], `badge:v1:${ts}:${target}`, sig);
      if (!ok) return send(res, 403, { error: keys[OWNER_ID] ? 'sig' : 'nokey' });
      const r = await ghDispatch(String(target));
      return send(res, r.code === 204 ? 200 : 502, { ok: r.code === 204, gh: r.code, msg: r.msg });
    }

    // чтение: GET /v1/np/<uid>?viewer=<uid>&ts=<ms>&sig=<base64>
    const m = url.pathname.match(/^\/v1\/np\/(\d{1,15})$/);
    if (req.method === 'GET' && m) {
      const uid = m[1], viewer = url.searchParams.get('viewer'), ts = Number(url.searchParams.get('ts')), sig = url.searchParams.get('sig') || '';
      if (!isUid(viewer) || !Number.isFinite(ts) || Math.abs(Date.now() - ts) > SKEW_MS) return send(res, 400, { error: 'bad' });
      let vk = keys[viewer];
      const vpk = url.searchParams.get('pk');
      if (!vk && vpk && verify(vpk, `get:v1:${viewer}:${uid}:${ts}`, sig)) { vk = vpk; keys[viewer] = vpk; saveKeys(); }
      if (!vk || !verify(vk, `get:v1:${viewer}:${uid}:${ts}`, sig)) return send(res, 403, { error: 'sig' });
      const t = tracks.get(uid);
      if (!t || Date.now() - t.ts > FRESH_MS || !t.playing) return send(res, 200, { playing: 0 });
      return send(res, 200, { playing: 1, title: t.title, artist: t.artist, ts: t.ts });
    }

    send(res, 404, { error: 'nf' });
  } catch (e) {
    send(res, 400, { error: 'bad' });
  }
}).listen(PORT, () => console.log('yfee-nowplaying on', PORT));
