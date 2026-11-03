import { expect, test } from '@playwright/test';

const customer = { name: 'Integration Customer', email: 'customer@example.test', password: 'Test-password-123', contact: '9999900001' };
let eventId;
let customerId;
let token;
let otherToken;

test.describe.serial('Frontend → gateway → real services', () => {
  test.beforeAll(async ({ request }) => {
    const created = await request.post('/api/events/addEvent', { data: {
      eventName: 'Connected Live Event', totalSeats: 4, eventDate: '2030-11-20',
      eventTime: '19:30:00', price: 450, description: 'End-to-end integration event.',
    } });
    expect(created.ok()).toBeTruthy();
    eventId = (await created.json()).eventId;
  });

  test('registration, JWT login, profile, and session restoration', async ({ page, request }) => {
    await page.goto('/register');
    await page.getByLabel('Full name').fill(customer.name);
    await page.getByLabel('Email address').fill(customer.email);
    await page.getByLabel('Contact number').fill(customer.contact);
    await page.getByLabel('Password').fill(customer.password);
    await page.getByRole('button', { name: 'Create account' }).click();
    await expect(page).toHaveURL(/\/login$/);
    await expect(page.getByRole('status')).toContainText('Account ready');
    await page.getByLabel('Email address').fill(customer.email);
    await page.getByLabel('Password').fill(customer.password);
    await page.getByRole('button', { name: 'Continue' }).click();
    await expect(page.locator('.user-name')).toHaveText(customer.name);
    token = await page.evaluate(() => localStorage.getItem('sf_token'));
    expect(token).toBeTruthy();
    const profile = await request.get('/api/users/profile', { headers: { Authorization: `Bearer ${token}` } });
    const user = await profile.json();
    customerId = user.id;
    expect(user.password).toBeUndefined();
    await page.reload();
    await expect(page.locator('.user-name')).toHaveText(customer.name);
    await page.goto('/events');
    await expect(page.getByRole('heading', { name: 'Connected Live Event' })).toBeVisible();
    await expect(page.locator('.event-card')).toHaveCount(1);
    await request.post('/api/users/register', { data: { ...customer, email: 'other@example.test' } });
    const login = await request.post('/api/users/login', { data: { email: 'other@example.test', password: customer.password } });
    otherToken = (await login.json()).token;
  });

  test('live detail → hold → confirm → cancel → database history', async ({ page, request }) => {
    const browserErrors = [];
    page.on('pageerror', (error) => browserErrors.push(error.message));
    await page.addInitScript((sessionToken) => localStorage.setItem('sf_token', sessionToken), token);
    await page.goto(`/events/${eventId}`);
    await expect(page.getByRole('heading', { name: 'Connected Live Event' })).toBeVisible();
    await expect(page.locator('.availability-number')).toHaveText('4');
    await expect(page.getByText('7:30 pm', { exact: false })).toBeVisible();
    await page.getByRole('button', { name: 'Hold seats for 5 minutes' }).click();
    await expect(page).toHaveURL(/\/bookings\/\d+$/);
    const bookingId = Number(page.url().split('/').at(-1));
    const headers = { Authorization: `Bearer ${token}` };
    const held = await request.get(`/api/users/bookings/${bookingId}`, { headers });
    expect(await held.json()).toMatchObject({ userId: customerId, bookingStatus: 'HELD', seatsBooked: 1 });
    const forbidden = await request.post(`/api/users/bookings/cancel/${bookingId}`, { headers: { Authorization: `Bearer ${otherToken}` } });
    expect(forbidden.status()).toBe(403);
    await page.getByRole('button', { name: 'Confirm booking', exact: true }).click();
    await expect(page.locator('.status-badge')).toContainText('Confirmed');
    let availability = await (await request.get(`/api/bookings/availability/${eventId}`)).json();
    expect(availability).toMatchObject({ availableSeats: 3, seatsHeld: 0, seatsBooked: 1 });
    const attendees = await request.get(`/api/events/users/${eventId}`);
    expect(attendees.ok()).toBeTruthy();
    expect(await attendees.json()).toEqual([expect.objectContaining({ userId: customerId })]);
    await page.getByRole('button', { name: 'Cancel booking', exact: true }).click();
    await page.getByRole('button', { name: 'Yes, cancel booking' }).click();
    await expect(page.locator('.status-badge')).toContainText('Cancelled');
    availability = await (await request.get(`/api/bookings/availability/${eventId}`)).json();
    expect(availability).toMatchObject({ availableSeats: 4, seatsHeld: 0, seatsBooked: 0 });
    await page.goto('/my-bookings');
    await expect(page.locator('.booking-list-item')).toHaveCount(1);
    await expect(page.locator('.booking-list-item')).toContainText('Connected Live Event');
    await expect(page.locator('.booking-list-item')).toContainText('Cancelled');
    expect(browserErrors).toEqual([]);
  });

  test('exact remaining seats, hold cancellation, insufficient capacity, and account isolation', async ({ request }) => {
    const headers = { Authorization: `Bearer ${token}` };
    const overCapacity = await request.post('/api/users/bookings/hold', { headers, data: { eventId, seatCount: 5 } });
    expect(overCapacity.status()).toBe(400);
    const held = await request.post('/api/users/bookings/hold', { headers, data: { eventId, seatCount: 4 } });
    expect(held.ok()).toBeTruthy();
    const booking = await held.json();
    expect(booking).toMatchObject({ userId: customerId, bookingStatus: 'HELD' });
    const availability = await (await request.get(`/api/bookings/availability/${eventId}`)).json();
    expect(availability).toMatchObject({ availableSeats: 0, seatsHeld: 4, seatsBooked: 0 });
    const cancelled = await request.post(`/api/users/bookings/cancel/${booking.bookingId}`, { headers });
    expect((await cancelled.json()).bookingStatus).toBe('CANCELLED');
    const otherHistory = await request.get('/api/users/bookings', { headers: { Authorization: `Bearer ${otherToken}` } });
    expect(await otherHistory.json()).toEqual([]);
    expect((await request.get('/api/users/bookings')).status()).toBe(401);
    expect((await request.get(`/api/users/bookings/${booking.bookingId}`, { headers: { Authorization: `Bearer ${otherToken}` } })).status()).toBe(403);
    expect((await request.get('/api/users/bookings/99999999', { headers })).status()).toBe(404);
  });

  test('invalid sign-in and invalid sessions never create demo access', async ({ page }) => {
    await page.goto('/login');
    await page.getByLabel('Email address').fill(customer.email);
    await page.getByLabel('Password').fill('wrong-password');
    await page.getByRole('button', { name: 'Continue' }).click();
    await expect(page.getByRole('alert')).toContainText('Invalid email or password');
    await expect(page).toHaveURL(/\/login$/);
    await page.evaluate(() => localStorage.setItem('sf_token', 'invalid-token'));
    await page.goto('/my-bookings');
    await expect(page).toHaveURL(/\/login$/);
  });

  test('unavailable event catalog shows an error instead of sample events', async ({ page }) => {
    await page.route('**/api/events/displayEvents', (route) => route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ message: 'Event service offline for test' }) }));
    await page.goto('/events');
    await expect(page.getByRole('alert')).toContainText('Event service offline for test');
    await expect(page.locator('.event-card')).toHaveCount(0);
  });

  test('Swagger documents load for all three services', async ({ request }) => {
    for (const port of [18081, 18082, 18083]) {
      const docs = await request.get(`http://127.0.0.1:${port}/v3/api-docs`);
      expect(docs.status()).toBe(200);
      expect((await docs.json()).openapi).toBeTruthy();
    }
  });
});
