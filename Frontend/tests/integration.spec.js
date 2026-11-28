import { expect, test } from '@playwright/test';
import { createHmac } from 'node:crypto';

const customer = { name: 'Integration Customer', email: 'customer@example.test', password: 'Test-password-123', contact: '9999900001' };
const organizer = { ...customer, name: 'Integration Organizer', email: 'organizer@example.test', role: 'ORGANIZER' };
let organizerToken;
let eventId;
let customerId;
let token;
let otherToken;
let managedEventId;

test.describe.serial('Frontend → gateway → real services', () => {
  test.beforeAll(async ({ request }) => {
    await request.post('/api/users/register', { data: organizer });
    const login = await request.post('/api/users/login', { data: { email: organizer.email, password: organizer.password } });
    organizerToken = (await login.json()).token;
    const created = await request.post('/api/events/addEvent', { headers: { Authorization: `Bearer ${organizerToken}` }, data: {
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
    await page.getByLabel('Password', { exact: true }).fill(customer.password);
    await page.getByRole('button', { name: 'Create account' }).click();
    await expect(page).toHaveURL(/\/login$/);
    await expect(page.getByRole('status')).toContainText('Account ready');
    await page.getByLabel('Email address').fill(customer.email);
    await page.getByLabel('Password', { exact: true }).fill(customer.password);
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
    // Backends run in UTC while the browser uses Asia/Kolkata, like EC2 users in India.
    await expect(page.locator('.hold-timer output')).toHaveText(/^(4:[0-5]\d|5:00)$/);
    await expect(page.getByRole('button', { name: 'Confirm booking', exact: true })).toBeEnabled();
    await page.reload();
    await expect(page.locator('.hold-timer output')).toHaveText(/^(4:[0-5]\d|5:00)$/);
    const bookingId = Number(page.url().split('/').at(-1));
    const headers = { Authorization: `Bearer ${token}` };
    const held = await request.get(`/api/bookings/displayBooking/${bookingId}`, { headers });
    const heldBooking = await held.json();
    expect(heldBooking).toMatchObject({ userId: customerId, bookingStatus: 'HELD', seatsBooked: 1 });
    expect(heldBooking.createdAt).toMatch(/(Z|\+00:00)$/);
    expect(Math.abs(Date.now() - Date.parse(heldBooking.createdAt))).toBeLessThan(30000);
    const forbidden = await request.post(`/api/bookings/cancel/${bookingId}`, { headers: { Authorization: `Bearer ${otherToken}` } });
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
    const anonymousHold = await request.post('/api/bookings/hold', { data: { eventId, seatCount: 1 } });
    expect(anonymousHold.status()).toBe(401);
    const invalidHold = await request.post('/api/bookings/hold', { headers, data: { eventId, seatCount: 0 } });
    expect(invalidHold.status()).toBe(400);
    const overCapacity = await request.post('/api/bookings/hold', { headers, data: { eventId, seatCount: 5 } });
    expect(overCapacity.status()).toBe(400);
    const held = await request.post('/api/bookings/hold', { headers, data: { eventId, seatCount: 4, userId: customerId + 1 } });
    expect(held.ok()).toBeTruthy();
    const booking = await held.json();
    expect(booking).toMatchObject({ userId: customerId, bookingStatus: 'HELD' });
    const availability = await (await request.get(`/api/bookings/availability/${eventId}`)).json();
    expect(availability).toMatchObject({ availableSeats: 0, seatsHeld: 4, seatsBooked: 0 });
    const cancelled = await request.post(`/api/bookings/cancel/${booking.bookingId}`, { headers });
    expect((await cancelled.json()).bookingStatus).toBe('CANCELLED');
    const otherHistory = await request.get('/api/bookings', { headers: { Authorization: `Bearer ${otherToken}` } });
    expect(await otherHistory.json()).toEqual([]);
    expect((await request.get('/api/bookings')).status()).toBe(401);
    expect((await request.get(`/api/bookings/displayBooking/${booking.bookingId}`, { headers: { Authorization: `Bearer ${otherToken}` } })).status()).toBe(403);
    expect((await request.get('/api/bookings/displayBooking/99999999', { headers })).status()).toBe(404);
  });

  test('invalid sign-in and invalid sessions never create demo access', async ({ page }) => {
    await page.goto('/login');
    await page.getByLabel('Email address').fill(customer.email);
    await page.getByLabel('Password', { exact: true }).fill('wrong-password');
    await page.getByRole('button', { name: 'Continue' }).click();
    await expect(page.getByRole('alert')).toContainText('Invalid email or password');
    await expect(page).toHaveURL(/\/login$/);
    await page.evaluate(() => localStorage.setItem('sf_token', 'invalid-token'));
    await page.goto('/my-bookings');
    await expect(page).toHaveURL(/\/login$/);
  });

  test('BookingService validates signed identity and expiration locally', async ({ request }) => {
    const sign = (claims) => {
      const header = Buffer.from(JSON.stringify({ alg: 'HS256' })).toString('base64url');
      const payload = Buffer.from(JSON.stringify(claims)).toString('base64url');
      const data = `${header}.${payload}`;
      const signature = createHmac('sha256', process.env.JWT_SECRET || 'mySecretKeyForSDPProjectAuthentication123456789')
        .update(data).digest('base64url');
      return `${data}.${signature}`;
    };
    const now = Math.floor(Date.now() / 1000);
    const claims = { sub: customer.email, role: 'USER', userId: customerId, exp: now + 3600 };
    const valid = sign(claims);
    const missingIdentity = { ...claims };
    delete missingIdentity.userId;
    for (const invalid of [
      'invalid-token',
      sign({ ...claims, exp: now - 3600 }),
      sign(missingIdentity),
      sign({ ...claims, userId: -1 }),
      `${valid.slice(0, -10)}0000000000`,
    ]) {
      const response = await request.post('/api/bookings/hold', {
        headers: { Authorization: `Bearer ${invalid}` }, data: { eventId, seatCount: 1 },
      });
      expect(response.status()).toBe(401);
    }
    const history = await request.get('http://127.0.0.1:18083/bookings', {
      headers: { Authorization: `Bearer ${valid}` },
    });
    expect(history.status()).toBe(200);
    expect(Array.isArray(await history.json())).toBeTruthy();
    const otherHeaders = { Authorization: `Bearer ${otherToken}` };
    expect((await request.get(`/api/bookings/user/${customerId}`, { headers: otherHeaders })).status()).toBe(403);
    const bookings = await (await request.get('/api/bookings', { headers: { Authorization: `Bearer ${token}` } })).json();
    const bookingId = bookings[0].bookingId;
    expect((await request.get(`/api/bookings/displayBooking/${bookingId}`, { headers: otherHeaders })).status()).toBe(403);
    expect((await request.post(`/api/bookings/confirm/${bookingId}`, { headers: otherHeaders })).status()).toBe(403);
  });

  test('unavailable event catalog shows an error instead of sample events', async ({ page }) => {
    await page.route('**/api/events/displayEvents', (route) => route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ message: 'Event service offline for test' }) }));
    await page.goto('/events');
    await expect(page.getByRole('alert')).toContainText('Event service offline for test');
    await expect(page.locator('.event-card')).toHaveCount(0);
  });

  test('organizer registration, role-based login, validation, create and edit', async ({ page, request }) => {
    await page.goto('/register');
    await page.getByLabel('Full name').fill('Venue Team');
    await page.getByLabel('Email address').fill('venue-team@example.test');
    await page.getByLabel('Contact number').fill(customer.contact);
    await page.getByLabel('Password', { exact: true }).fill(customer.password);
    await page.getByLabel('Organize events').check();
    await page.getByRole('button', { name: 'Create account' }).click();
    await expect(page).toHaveURL(/\/login$/);
    await page.getByLabel('Email address').fill('venue-team@example.test');
    await page.getByLabel('Password', { exact: true }).fill(customer.password);
    await page.getByRole('button', { name: 'Continue' }).click();
    await expect(page).toHaveURL(/\/organizer$/);
    await expect(page.getByRole('heading', { name: 'Set the stage.' })).toBeVisible();
    await expect(page.getByRole('link', { name: 'Browse events', exact: true })).toHaveCount(0);
    await expect(page.locator('header a[href="/events"], footer a[href="/events"]')).toHaveCount(0);
    await expect(page.getByRole('link', { name: 'My bookings', exact: true }).first()).not.toBeVisible();
    await page.reload();
    await expect(page.getByRole('link', { name: 'Manage events', exact: true }).first()).toBeVisible();
    await page.screenshot({ path: '../.runtime/screenshots/organizer-desktop.png', fullPage: true });
    await page.getByRole('link', { name: 'Create event', exact: true }).first().click();
    await page.getByRole('button', { name: 'Create event', exact: true }).click();
    await expect(page.getByLabel('Event name', { exact: true })).toBeFocused();
    await expect(page.getByText('Enter an event name.')).toBeVisible();
    await page.getByLabel('Event name', { exact: true }).fill('Community Live Session');
    await page.getByLabel('Location', { exact: true }).fill('Hyderabad');
    await page.getByLabel('Category', { exact: true }).fill('Music');
    await page.getByLabel('Subcategory', { exact: true }).fill('Acoustic');
    await page.getByLabel('Description', { exact: true }).fill('An evening of live acoustic music.');
    await page.getByLabel('Event date', { exact: true }).fill('2030-12-20');
    await page.getByLabel('Event time', { exact: true }).fill('18:30');
    await page.getByLabel('Total seats', { exact: true }).fill('20');
    await page.getByLabel('Ticket price (₹)', { exact: true }).fill('250');
    await page.getByRole('link', { name: 'Cancel', exact: true }).click();
    await expect(page.getByRole('dialog')).toBeVisible();
    await expect(page.getByRole('button', { name: 'Keep working' })).toBeFocused();
    await page.keyboard.press('Escape');
    await expect(page.getByRole('dialog')).not.toBeVisible();
    await expect(page.getByLabel('Event name', { exact: true })).toHaveValue('Community Live Session');
    await page.route('**/api/events/addEvent', (route) => route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ message: 'Save unavailable for test. Try again.' }) }));
    await page.getByRole('button', { name: 'Create event', exact: true }).click();
    await expect(page.getByRole('alert')).toContainText('Save unavailable');
    await expect(page.getByLabel('Event name', { exact: true })).toHaveValue('Community Live Session');
    await page.screenshot({ path: '../.runtime/screenshots/organizer-form.png', fullPage: true });
    await page.unroute('**/api/events/addEvent');
    await page.getByRole('button', { name: 'Create event', exact: true }).click();
    await expect(page).toHaveURL(/\/organizer$/);
    await expect(page.getByRole('status').filter({ hasText: 'created' })).toContainText('created');
    await page.getByLabel('Search event catalog').fill('Community');
    await page.getByRole('button', { name: 'Search', exact: true }).click();
    await expect(page).toHaveURL(/q=Community/);
    const row = page.getByRole('row').filter({ hasText: 'Community Live Session' });
    await row.getByRole('link', { name: 'Edit', exact: true }).click();
    managedEventId = Number(page.url().split('/').at(-2));
    await expect(page.getByLabel('Total seats', { exact: true })).toHaveValue('20');
    await page.getByLabel('Event name', { exact: true }).fill('Community Acoustic Night');
    await page.getByRole('button', { name: 'Save changes', exact: true }).click();
    await expect(page).toHaveURL(/q=Community/);
    await expect(page.getByRole('status').filter({ hasText: 'updated' })).toContainText('updated');
    const actual = await request.get(`/api/events/displayEventById/${managedEventId}`);
    expect(await actual.json()).toMatchObject({ eventName: 'Community Acoustic Night', location: 'Hyderabad', category: 'Music', subcategory: 'Acoustic', totalSeats: 20, availableSeats: 20 });
  });

  test('organizer attendees and API permissions protect customers and reserved events', async ({ page, request }) => {
    const customerHeaders = { Authorization: `Bearer ${token}` };
    const organizerHeaders = { Authorization: `Bearer ${organizerToken}` };
    expect((await request.post('/api/events/addEvent', { data: {} })).status()).toBe(401);
    expect((await request.post('/api/events/addEvent', { headers: customerHeaders, data: {} })).status()).toBe(403);
    expect((await request.put(`/api/events/updateEventById/${managedEventId}`, { headers: customerHeaders, data: {} })).status()).toBe(403);
    expect((await request.delete(`/api/events/removeEventById/${managedEventId}`, { headers: customerHeaders })).status()).toBe(403);
    await page.addInitScript((sessionToken) => localStorage.setItem('sf_token', sessionToken), token);
    await page.goto('/organizer');
    await expect(page.getByRole('heading', { name: 'Organizer access required' })).toBeVisible();
    await page.evaluate((sessionToken) => localStorage.setItem('sf_token', sessionToken), organizerToken);
    // Remove the customer-only init script by using a fresh context below.
    const organizerContext = await page.context().browser().newContext({ baseURL: 'http://127.0.0.1:15173' });
    await organizerContext.addInitScript((sessionToken) => localStorage.setItem('sf_token', sessionToken), organizerToken);
    const workspace = await organizerContext.newPage();
    await workspace.goto(`/organizer/events/${managedEventId}/attendees`);
    await expect(workspace.getByRole('heading', { name: 'No confirmed attendees yet' })).toBeVisible();
    const held = await request.post('/api/bookings/hold', { headers: customerHeaders, data: { eventId: managedEventId, seatCount: 2 } });
    const booking = await held.json();
    expect(held.status()).toBe(200);
    expect((await request.post(`/api/bookings/confirm/${booking.bookingId}`, { headers: customerHeaders })).status()).toBe(200);
    await workspace.getByRole('button', { name: 'Refresh', exact: true }).click();
    await expect(workspace.getByRole('cell', { name: `Customer #${customerId}`, exact: true })).toBeVisible();
    expect((await request.delete(`/api/events/removeEventById/${managedEventId}`, { headers: organizerHeaders })).status()).toBe(400);
    await workspace.getByRole('link', { name: 'Event catalog', exact: true }).click();
    const row = workspace.getByRole('row').filter({ hasText: 'Community Acoustic Night' });
    await expect(row.getByRole('button', { name: 'Delete Community Acoustic Night' })).toBeDisabled();
    await row.getByRole('link', { name: 'Edit', exact: true }).click();
    await workspace.getByLabel('Total seats', { exact: true }).fill('1');
    await workspace.getByRole('button', { name: 'Save changes', exact: true }).click();
    await expect(workspace.getByText('Enter a whole number of at least 2 seats.')).toBeVisible();
    expect((await request.post(`/api/bookings/cancel/${booking.bookingId}`, { headers: customerHeaders })).status()).toBe(200);
    await organizerContext.close();
  });

  test('organizer responsive catalog, failure recovery, search and confirmed deletion', async ({ page }) => {
    await page.addInitScript((sessionToken) => localStorage.setItem('sf_token', sessionToken), organizerToken);
    await page.setViewportSize({ width: 390, height: 844 });
    await page.emulateMedia({ reducedMotion: 'reduce' });
    await page.goto('/organizer');
    await expect(page.getByRole('heading', { name: 'Set the stage.' })).toBeVisible();
    await expect(page.getByRole('link', { name: 'Community Acoustic Night', exact: true })).toBeVisible();
    await page.screenshot({ path: '../.runtime/screenshots/organizer-mobile.png', fullPage: true });
    expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBeTruthy();
    await page.getByLabel('Search event catalog').fill('nothing-matches-here');
    await page.getByRole('button', { name: 'Search', exact: true }).click();
    await expect(page.getByRole('heading', { name: 'No matching events' })).toBeVisible();
    await page.getByRole('button', { name: 'Clear search', exact: true }).click();
    await page.route('**/api/events/displayEvents', (route) => route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ message: 'Catalog unavailable for test' }) }));
    await page.getByRole('button', { name: 'Refresh', exact: true }).click();
    await expect(page.getByRole('alert')).toContainText('Catalog unavailable');
    await page.unroute('**/api/events/displayEvents');
    await page.getByRole('button', { name: 'Try again', exact: true }).click();
    const row = page.getByRole('row').filter({ hasText: 'Community Acoustic Night' });
    await row.getByRole('button', { name: 'Delete Community Acoustic Night' }).click();
    await expect(page.getByRole('dialog')).toBeVisible();
    await page.route(`**/api/events/removeEventById/${managedEventId}`, (route) => route.fulfill({ status: 503, contentType: 'application/json', body: JSON.stringify({ message: 'Delete unavailable for test' }) }));
    await page.getByRole('button', { name: 'Delete event', exact: true }).click();
    await expect(page.getByRole('dialog')).toBeVisible();
    await expect(page.getByRole('alert')).toContainText('Delete unavailable');
    await page.unroute(`**/api/events/removeEventById/${managedEventId}`);
    await page.getByRole('button', { name: 'Delete event', exact: true }).click();
    await expect(page.getByRole('dialog')).not.toBeVisible();
    await expect(page.getByRole('status').filter({ hasText: 'deleted' })).toContainText('deleted');
    await expect(page.getByRole('link', { name: 'Community Acoustic Night', exact: true })).toHaveCount(0);
    await page.getByRole('button', { name: 'Toggle menu' }).click();
    await expect(page.locator('.mobile-menu a[href="/events"]')).toHaveCount(0);
    await page.getByRole('button', { name: 'Sign out', exact: true }).click();
    await expect(page).toHaveURL(/\/login$/);
  });

  test('scheduled booking opening survives organizer edits and reaches customers through the gateway', async ({ request, page }) => {
    await page.addInitScript((sessionToken) => localStorage.setItem('sf_token', sessionToken), organizerToken);
    await page.goto('/organizer/events/new');
    await page.getByLabel('Event name', { exact: true }).fill('Scheduled opening integration event');
    await page.getByLabel('Description', { exact: true }).fill('A scheduled booking window.');
    await page.getByLabel('Event date', { exact: true }).fill('2031-02-15');
    await page.getByLabel('Event time', { exact: true }).fill('19:30');
    await page.getByLabel('Bookings open', { exact: true }).fill('2031-02-01T09:00');
    await page.getByLabel('Total seats', { exact: true }).fill('20');
    await page.getByLabel('Ticket price (₹)', { exact: true }).fill('250');
    await page.getByRole('button', { name: 'Create event', exact: true }).click();
    await expect(page).toHaveURL(/\/organizer$/);
    const row = page.getByRole('row').filter({ hasText: 'Scheduled opening integration event' });
    await expect(row).toContainText('Opens');
    const title = row.getByRole('link', { name: 'Scheduled opening integration event', exact: true });
    await expect(title).toHaveAttribute('href', /\/organizer\/events\/\d+\/edit$/);
    await title.click();
    const scheduledId = Number(page.url().split('/').at(-2));
    await expect(page.getByLabel('Bookings open', { exact: true })).toHaveValue(/^2031-02-01T09:00(?::00)?$/);
    await page.getByLabel('Description', { exact: true }).fill('Updated description, same opening time.');
    await page.getByRole('button', { name: 'Save changes', exact: true }).click();
    await expect(page).toHaveURL(/\/organizer$/);
    const availability = await (await request.get(`/api/bookings/availability/${scheduledId}`)).json();
    expect(availability).toMatchObject({ bookingOpen: false, availableSeats: 0, totalSeats: 20 });
    expect(availability.bookingAvailableFrom).toMatch(/^2031-02-01T09:00/);
    const earlyHold = await request.post('/api/bookings/hold', { headers: { Authorization: `Bearer ${token}` }, data: { eventId: scheduledId, seatCount: 1 } });
    expect(earlyHold.status()).toBe(400);
    const customerContext = await page.context().browser().newContext({ baseURL: 'http://127.0.0.1:15173', timezoneId: 'America/New_York' });
    await customerContext.addInitScript((sessionToken) => localStorage.setItem('sf_token', sessionToken), token);
    const customerPage = await customerContext.newPage();
    await customerPage.goto(`/events/${scheduledId}`);
    await expect(customerPage.getByText('Bookings are not open yet', { exact: true })).toBeVisible();
    await expect(customerPage.getByRole('button', { name: 'Bookings open soon', exact: true })).toBeDisabled();
    await expect(customerPage.getByText(/Bookings open .*IST\./)).toBeVisible();
    await customerPage.goto('/events');
    const card = customerPage.locator('.event-card').filter({ hasText: 'Scheduled opening integration event' });
    await expect(card).toContainText('Booking opens soon');
    await expect(card).not.toContainText('Sold out');
    await customerContext.close();
    // Clearing the optional opening time explicitly restores immediate booking.
    await row.getByRole('link', { name: 'Edit', exact: true }).click();
    await page.getByLabel('Bookings open', { exact: true }).fill('');
    await page.getByRole('button', { name: 'Save changes', exact: true }).click();
    await expect(page).toHaveURL(/\/organizer$/);
    const opened = await (await request.get(`/api/bookings/availability/${scheduledId}`)).json();
    expect(opened).toMatchObject({ bookingOpen: true, bookingAvailableFrom: null, availableSeats: 20 });
    expect((await request.delete(`/api/events/removeEventById/${scheduledId}`, { headers: { Authorization: `Bearer ${organizerToken}` } })).status()).toBe(200);
  });

  test('Swagger documents load for all three services', async ({ request, page }) => {
    for (const port of [18081, 18082, 18083]) {
      const docs = await request.get(`http://127.0.0.1:${port}/v3/api-docs`);
      expect(docs.status()).toBe(200);
      const document = await docs.json();
      expect(document.openapi).toBeTruthy();
      expect(Object.keys(document.paths).length).toBeGreaterThan(0);
      if (port === 18082) {
        expect(document.paths['/events/addEvent'].post).toBeTruthy();
        expect(Object.keys(document.paths).some((path) => path.startsWith('/events/inventory/'))).toBe(false);
      }
      if (port === 18083) {
        expect(document.info.title).toBe('Booking Service API');
        expect(document.paths['/bookings/hold'].post).toBeTruthy();
        expect(document.paths['/bookings/confirm/{bookingId}'].post).toBeTruthy();
        expect(document.components.securitySchemes.bearerAuth.scheme).toBe('bearer');
      }
    }
    await page.goto('http://127.0.0.1:18083/swagger-ui/index.html');
    await expect(page.locator('.info .title')).toContainText('Booking Service API');
    await expect(page.locator('.opblock-summary-path').filter({ hasText: '/bookings/hold' })).toBeVisible();
  });
});
