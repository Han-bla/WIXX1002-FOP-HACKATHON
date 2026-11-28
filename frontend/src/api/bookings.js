import { apiRequest } from './client.js';

/** POST /api/bookings — studentId and totalPrice are taken from the token/service. */
export function createBooking(payload) {
  return apiRequest('/api/bookings', { method: 'POST', body: payload });
}

/** GET /api/bookings/student/{id} */
export function listStudentBookings(studentId) {
  return apiRequest(`/api/bookings/student/${encodeURIComponent(studentId)}`);
}

/** GET /api/bookings/vendor/{id} */
export function listVendorBookings(vendorId) {
  return apiRequest(`/api/bookings/vendor/${encodeURIComponent(vendorId)}`);
}

/** PATCH /api/bookings/{id}/status — Java checks the lifecycle and the role. */
export function updateBookingStatus(bookingId, status) {
  return apiRequest(`/api/bookings/${encodeURIComponent(bookingId)}/status`, {
    method: 'PATCH',
    body: { status },
  });
}
