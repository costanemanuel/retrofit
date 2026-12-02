// Copies your wardrobe (and outfit journal) from one RetroFit server to another, through the normal API.
// Used once after deploy: from the local backend (laptop) to the online one.
//
// Run from the project folder (the local backend must be running):
//   node tools/copy-wardrobe.mjs https://YOUR-BACKEND.onrender.com
//
// It asks for the email + password of the account on each server.

import readline from 'node:readline/promises';
import { stdin as input, stdout as output } from 'node:process';

const FROM = (process.env.FROM_URL || 'http://localhost:8080').replace(/\/$/, '');
const TO = (process.argv[2] || '').replace(/\/$/, '');
if (!TO) {
  console.error('Usage: node tools/copy-wardrobe.mjs https://your-backend.onrender.com');
  process.exit(1);
}

const rl = readline.createInterface({ input, output });

async function call(base, path, { method = 'GET', body, token } = {}) {
  const res = await fetch(base + path, {
    method,
    headers: {
      'Content-Type': 'application/json',
      ...(token ? { Authorization: `Bearer ${token}` } : {}),
    },
    body: body ? JSON.stringify(body) : undefined,
  });
  const text = await res.text();
  const data = text ? JSON.parse(text) : null;
  if (!res.ok) throw new Error(`${method} ${base}${path} -> ${res.status} ${data?.message ?? text}`);
  return data;
}

async function login(base, label) {
  const email = await rl.question(`${label} email: `);
  const password = await rl.question(`${label} password: `);
  const { token, user } = await call(base, '/api/auth/login', { method: 'POST', body: { email, password } });
  console.log(`  signed in as ${user.email}`);
  return token;
}

try {
  console.log(`From: ${FROM}\nTo:   ${TO}\n`);
  const fromToken = await login(FROM, 'LOCAL account');
  const toToken = await login(TO, 'ONLINE account');

  const items = await call(FROM, '/api/wardrobe', { token: fromToken });
  console.log(`\nCopying ${items.length} pieces...`);
  const idMap = new Map();
  for (const i of items) {
    const created = await call(TO, '/api/wardrobe', {
      method: 'POST',
      token: toToken,
      body: {
        customName: i.customName || i.effectiveName || 'Piece',
        category: i.category || i.effectiveCategory,
        color: i.color || i.effectiveColor,
        fabric: i.fabric || i.effectiveFabric,
        pattern: i.pattern || i.effectivePattern,
        fit: i.fit,
        season: i.season,
        notes: i.notes,
        garmentId: null,
      },
    });
    idMap.set(i.id, created.id);
    process.stdout.write('.');
  }

  const outfits = await call(FROM, '/api/outfits', { token: fromToken });
  console.log(`\nCopying ${outfits.length} outfits...`);
  for (const o of outfits) {
    const oldIds = o.itemIds ?? (o.items ?? []).map((x) => x.id);
    const newIds = oldIds.map((id) => idMap.get(id)).filter(Boolean);
    if (!newIds.length) continue;
    await call(TO, '/api/outfits', {
      method: 'POST',
      token: toToken,
      body: {
        title: o.title,
        occasion: o.occasion,
        wornDate: o.wornDate,
        notes: o.notes,
        itemIds: newIds,
      },
    });
  }
  console.log('\nDone.');
} catch (e) {
  console.error('\nFailed:', e.message);
  process.exitCode = 1;
} finally {
  rl.close();
}
