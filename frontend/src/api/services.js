import { apiRequest, buildQuery } from './client.js';

/**
 * GET /api/services with optional filters.
 * Mirrors the backend query parameters exactly.
 */
export function listServices(filters = {}) {
  const params = {
    keyword: filters.keyword,
    category: filters.category,
    location: filters.location,
    minPrice: filters.minPrice,
    maxPrice: filters.maxPrice,
    availableOnly: filters.availableOnly,
    vendorId: filters.vendorId,
  };
  return apiRequest(`/api/services${buildQuery(params)}`);
}

/** GET /api/services/{id} */
export function getService(id) {
  return apiRequest(`/api/services/${encodeURIComponent(id)}`);
}

/** GET /api/services/{id}/availability?time=HH:mm */
export function checkServiceAvailability(id, time) {
  return apiRequest(
    `/api/services/${encodeURIComponent(id)}/availability${buildQuery({ time })}`,
  );
}

/** POST /api/services — the vendor id comes from the Bearer token. */
export function createService(payload) {
  return apiRequest('/api/services', { method: 'POST', body: payload });
}

/** PUT /api/services/{id} — replaces the listing; available is optional. */
export function updateService(id, payload) {
  return apiRequest(`/api/services/${encodeURIComponent(id)}`, {
    method: 'PUT',
    body: payload,
  });
}

/** DELETE /api/services/{id} — soft delete (deactivate) by default. */
export function deleteService(id) {
  return apiRequest(`/api/services/${encodeURIComponent(id)}`, { method: 'DELETE' });
}
