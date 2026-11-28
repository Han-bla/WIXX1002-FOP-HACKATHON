import { apiRequest } from './client.js';

/** POST /api/auth/login — identifier may be a username or an email. */
export function loginRequest(identifier, password) {
  return apiRequest('/api/auth/login', {
    method: 'POST',
    auth: false,
    body: { identifier, password },
  });
}

/** POST /api/auth/register — role is STUDENT or VENDOR. */
export function registerRequest(payload) {
  return apiRequest('/api/auth/register', {
    method: 'POST',
    auth: false,
    body: payload,
  });
}

/** GET /api/auth/me — confirms which user the stored token belongs to. */
export function meRequest() {
  return apiRequest('/api/auth/me');
}

/** POST /api/auth/logout — invalidates the token on the server. */
export function logoutRequest() {
  return apiRequest('/api/auth/logout', { method: 'POST' });
}
