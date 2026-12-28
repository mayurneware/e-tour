const tokenStorageKey = 'etour-access-token';
let accessToken;
try {
  accessToken = sessionStorage.getItem(tokenStorageKey);
} catch {
  accessToken = null;
}

function rememberToken(token) {
  accessToken = token;
  try {
    if (token) sessionStorage.setItem(tokenStorageKey, token);
    else sessionStorage.removeItem(tokenStorageKey);
  } catch {
    // The token is still available for this page when browser storage is disabled.
  }
}

async function request(path, options) {
  const headers = new Headers(options?.headers);
  if (accessToken) headers.set('Authorization', `Bearer ${accessToken}`);
  const response = await fetch(path, { ...options, headers, credentials: 'omit' });
  if (response.status === 204) return null;
  const data = await response.json().catch(() => null);
  if (!response.ok) {
    const fallback = { 401: 'Sign in to continue.', 403: 'Access denied or your session expired. Refresh and try again.' };
    const error = new Error(data?.message || fallback[response.status] || 'We couldn’t complete that request. Please try again.');
    error.status = response.status;
    throw error;
  }
  if (!data || typeof data !== 'object') {
    throw new Error('The booking service returned an unexpected response. Please try again.');
  }
  return data;
}

export async function findTours(filters, page, signal) {
  const params = new URLSearchParams({ ...filters, page, size: 6 });
  if (!filters.maxPrice) params.delete('maxPrice');
  const data = await request(`/api/tours?${params}`, { signal });
  if (!Array.isArray(data.content) || !Number.isInteger(data.totalPages) || !Number.isInteger(data.totalElements)) {
    throw new Error('Tour results are temporarily unavailable. Please try again.');
  }
  return data;
}

export async function getTour(id, signal) {
  const tour = await request(`/api/tours/${encodeURIComponent(id)}`, { signal });
  if (tour.id !== id || typeof tour.destination !== 'string' || typeof tour.name !== 'string'
    || !Number.isInteger(tour.availableSeats) || !Number.isInteger(tour.days)
    || typeof tour.price !== 'number' || !Number.isFinite(tour.price)) {
    throw new Error('Trip details are temporarily unavailable. Please try again.');
  }
  return tour;
}

export async function createBooking(payload, requestKey, payment) {
  const data = await request('/api/bookings', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Idempotency-Key': requestKey, 'X-Demo-Payment': payment },
    body: JSON.stringify(payload),
  });
  if (typeof data.reference !== 'string' || !data.reference || typeof data.tourName !== 'string'
    || !Number.isInteger(data.guests) || typeof data.total !== 'number' || !Number.isFinite(data.total)) {
    throw new Error('We couldn’t verify the booking response. Please try again.');
  }
  return data;
}

export async function getSession(signal) {
  try {
    const session = await request('/api/session', { signal, cache: 'no-store' });
    if (typeof session?.signedIn !== 'boolean') {
      throw new Error('The E-Tour backend returned an invalid session response.');
    }
    if (!session.signedIn && accessToken) rememberToken(null);
    return session;
  } catch (error) {
    if (error.status === 404) {
      throw new Error('The running E-Tour backend does not support accounts yet. Restart Spring Boot with the latest project code.');
    }
    throw error;
  }
}
export async function authenticate(signup, payload) {
  const result = await request(signup ? '/api/signup' : '/api/signin', {
    method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(payload),
  });
  if (result?.tokenType !== 'Bearer' || typeof result.accessToken !== 'string' || !result.accessToken) {
    throw new Error('The backend did not return a bearer token. Restart Spring Boot with the latest project code.');
  }
  rememberToken(result.accessToken);
}
export const listDestinations = signal => request('/api/destinations', { signal });
export const bookingHistory = (page, signal) => request(`/api/bookings?page=${page}`, { signal });
export const trackBooking = reference => request(`/api/bookings/${encodeURIComponent(reference)}`);
export async function signOut() {
  try {
    await request('/api/logout', { method: 'POST' });
  } catch (error) {
    if (error.status !== 401) throw error;
  }
  rememberToken(null);
}
export const addCatalogEntry = (type, payload, method = 'POST') => request(`/api/admin/${type}`, {
  method, headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify(payload),
});
