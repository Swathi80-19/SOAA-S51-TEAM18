import { expect, test } from '@playwright/test';
import { createHmac } from 'node:crypto';

test('authentication failures return consistent JSON directly and through the gateway', async ({ request }) => {
  const account = {
    name: 'Authentication Errors Customer', email: 'auth-errors@example.test',
    password: 'Test-password-123', contact: '9999900099', role: 'USER',
  };
  expect((await request.post('/api/users/register', { data: account })).ok()).toBeTruthy();
  const login = await request.post('/api/users/login', {
    data: { email: account.email, password: account.password },
  });
  expect(login.ok()).toBeTruthy();
  const { token } = await login.json();
  const claims = JSON.parse(Buffer.from(token.split('.')[1], 'base64url').toString());
  const sign = (payload, secret = process.env.JWT_SECRET || 'mySecretKeyForSDPProjectAuthentication123456789') => {
    const header = Buffer.from(JSON.stringify({ alg: 'HS256' })).toString('base64url');
    const data = `${header}.${Buffer.from(JSON.stringify(payload)).toString('base64url')}`;
    return `${data}.${createHmac('sha256', secret).update(data).digest('base64url')}`;
  };
  const endpoints = [
    ['get', 'http://127.0.0.1:18081/users/profile'],
    ['get', 'http://127.0.0.1:18083/bookings'],
    ['put', 'http://127.0.0.1:18082/events/updateEventById/99999999'],
    ['get', '/api/users/profile'],
    ['get', '/api/bookings'],
    ['put', '/api/events/updateEventById/99999999'],
  ];
  const credentials = [
    undefined, 'invalid-token',
    sign({ ...claims, exp: Math.floor(Date.now() / 1000) - 3600 }),
    sign(claims, 'different-signing-secret-at-least-32-bytes-long'),
  ];
  for (const credential of credentials) {
    const headers = credential ? { Authorization: `Bearer ${credential}` } : {};
    for (const [method, path] of endpoints) {
      const response = await request[method](path, { headers });
      expect(response.status(), path).toBe(401);
      expect(response.headers()['content-type']).toContain('application/json');
      expect(response.headers()['www-authenticate']).toBe('Bearer');
      expect(await response.json()).toEqual({ status: 401, message: 'Authentication Required' });
    }
  }
  // A signed token with an unreadable role exercises UserService's filter exception path.
  const malformedRole = await request.get('/api/users/profile', {
    headers: { Authorization: `Bearer ${sign({ ...claims, role: { invalid: true } })}` },
  });
  expect(malformedRole.status()).toBe(401);
  expect(await malformedRole.json()).toEqual({ status: 401, message: 'Authentication Required' });
  const headers = { Authorization: `Bearer ${token}` };
  expect((await request.get('/api/users/profile', { headers })).status()).toBe(200);
  expect((await request.get('/api/bookings', { headers })).status()).toBe(200);
  // A valid customer identity without organizer permissions remains forbidden.
  expect((await request.put('/api/events/updateEventById/99999999', { headers })).status()).toBe(403);
});
