// Sessão do web renovada com o uso (07/12/2026): token com mais de 1 dia recebe X-Novo-Token (mesmo `lg`);
// token novo (< 1 dia), token de admin (scope) e login de mais de 60 dias não renovam.
const { test } = require('node:test');
const assert = require('node:assert');
const jwt = require('jsonwebtoken');
process.env.JWT_SECRET = process.env.JWT_SECRET || 'x'.repeat(40);
const { jwtSecret } = require('../src/config/auth');
const { _renovarSessaoWeb: renovar } = require('../src/middleware/auth');

const res = () => { const h = {}; return { h, setHeader: (k, v) => { h[k] = v; } }; };
const agora = Math.floor(Date.now() / 1000);

test('token de 2 dias renova e mantém o login original', () => {
  const r = res();
  renovar(r, { id: 'u1', email: 'a@b.c', iat: agora - 2 * 86400, lg: agora - 10 * 86400 });
  const novo = jwt.verify(r.h['X-Novo-Token'], jwtSecret);
  assert.equal(novo.id, 'u1');
  assert.equal(novo.lg, agora - 10 * 86400);
  assert.ok(novo.exp - novo.iat >= 6 * 86400);
});

test('token antigo sem lg usa o iat como login', () => {
  const r = res();
  renovar(r, { id: 'u1', email: 'a@b.c', iat: agora - 3 * 86400 });
  assert.equal(jwt.verify(r.h['X-Novo-Token'], jwtSecret).lg, agora - 3 * 86400);
});

test('não renova: token de menos de 1 dia, admin com escopo, login de mais de 60 dias', () => {
  for (const d of [
    { id: 'u1', iat: agora - 3600, lg: agora - 3600 },
    { id: 'u1', iat: agora - 2 * 86400, scope: 'admin' },
    { id: 'u1', iat: agora - 2 * 86400, lg: agora - 61 * 86400 },
  ]) {
    const r = res();
    renovar(r, d);
    assert.equal(r.h['X-Novo-Token'], undefined, JSON.stringify(d));
  }
});
