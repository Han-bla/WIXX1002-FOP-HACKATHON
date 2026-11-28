import { apiRequest } from './client.js';

/**
 * POST /api/errands/plan — the Java scheduler validates the errands, matches
 * providers, calculates the route and returns warnings. React only displays it.
 */
export function planErrands(payload) {
  return apiRequest('/api/errands/plan', { method: 'POST', body: payload });
}
