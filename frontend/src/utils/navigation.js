export function homeForRole(user) {
  if (!user) return '/';
  if (user.role === 'STUDENT') return '/student';
  if (user.role === 'VENDOR') return '/vendor';
  return '/';
}

/** Only allow same-site relative paths as post-login redirects. */
export function safeNextPath(next, fallback = '/') {
  if (typeof next === 'string' && next.startsWith('/') && !next.startsWith('//')) {
    return next;
  }
  return fallback;
}
