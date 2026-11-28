/**
 * Small fetch wrapper around the Spring Boot REST API.
 *
 * The React app never calculates prices, booking statuses or schedules. It only
 * sends requests and renders the JSON that Java returns.
 */

const rawBaseUrl = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';

export const API_BASE_URL = rawBaseUrl.replace(/\/+$/, '');

const STORAGE_KEY = 'campus-errand-hub.auth';

export class ApiError extends Error {
  constructor(message, { status = 0, fieldErrors = [], path = '', body = null } = {}) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.fieldErrors = fieldErrors;
    this.path = path;
    this.body = body;
  }
}

export function isApiError(error) {
  return error instanceof ApiError;
}

export function readStoredAuth() {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    if (!parsed || typeof parsed.token !== 'string') return null;
    return parsed;
  } catch {
    return null;
  }
}

export function writeStoredAuth(auth) {
  try {
    if (auth) {
      window.localStorage.setItem(STORAGE_KEY, JSON.stringify(auth));
    } else {
      window.localStorage.removeItem(STORAGE_KEY);
    }
  } catch {
    // Storage can be unavailable in private mode. The app still works for the
    // current page, it just will not remember the session after a refresh.
  }
}

export function getStoredToken() {
  const auth = readStoredAuth();
  return auth ? auth.token : null;
}

export function buildQuery(params) {
  const search = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && String(value).trim() !== '') {
      search.set(key, String(value));
    }
  });
  const query = search.toString();
  return query ? `?${query}` : '';
}

/**
 * @param {string} path e.g. "/api/services"
 * @param {{method?: string, body?: unknown, auth?: boolean, signal?: AbortSignal}} options
 */
export async function apiRequest(path, { method = 'GET', body, auth = true, signal } = {}) {
  const headers = { Accept: 'application/json' };

  if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
  }

  const token = getStoredToken();
  if (auth && token) {
    headers.Authorization = `Bearer ${token}`;
  }

  let response;
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      method,
      headers,
      signal,
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch (error) {
    if (error.name === 'AbortError') throw error;
    throw new ApiError(
      `Cannot reach the Campus Errand Hub server at ${API_BASE_URL}. Make sure Spring Boot is running.`,
      { status: 0 },
    );
  }

  if (response.status === 204) {
    return null;
  }

  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = text;
    }
  }

  if (!response.ok) {
    const message =
      (data && typeof data === 'object' && data.message) ||
      `The request failed with status ${response.status}.`;

    if (response.status === 401 && !path.includes('/api/auth/login')) {
      window.dispatchEvent(new CustomEvent('campus:unauthorized'));
    }

    throw new ApiError(message, {
      status: response.status,
      fieldErrors: data && Array.isArray(data.fieldErrors) ? data.fieldErrors : [],
      path: (data && data.path) || path,
      body: data,
    });
  }

  return data;
}
