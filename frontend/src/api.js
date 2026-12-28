async function request(path, options) {
  const response = await fetch(path, options);
  const data = await response.json().catch(() => null);
  if (!response.ok) {
    const error = new Error(data?.message || 'We couldn’t complete that request. Please try again.');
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

export async function createBooking(payload, requestKey) {
  const data = await request('/api/bookings', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'Idempotency-Key': requestKey },
    body: JSON.stringify(payload),
  });
  if (typeof data.reference !== 'string' || !data.reference || typeof data.tourName !== 'string'
    || !Number.isInteger(data.guests) || typeof data.total !== 'number' || !Number.isFinite(data.total)) {
    throw new Error('We couldn’t verify the booking response. Please try again.');
  }
  return data;
}
