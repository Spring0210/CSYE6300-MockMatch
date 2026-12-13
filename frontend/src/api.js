// Thin fetch wrapper: adds the bearer token and turns {"error": "..."} responses into exceptions.
const TOKEN_KEY = 'mockmatch.token';

export function getToken() {
  try {
    return localStorage.getItem(TOKEN_KEY);
  } catch {
    return null;
  }
}

export function setToken(token) {
  try {
    if (token) localStorage.setItem(TOKEN_KEY, token);
    else localStorage.removeItem(TOKEN_KEY);
  } catch {
    /* storage unavailable: session lasts until reload */
  }
}

export class ApiError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

async function request(method, path, body) {
  const headers = { 'Content-Type': 'application/json' };
  const token = getToken();
  if (token) headers.Authorization = `Bearer ${token}`;
  const res = await fetch(path, { method, headers, body: body === undefined ? undefined : JSON.stringify(body) });
  if (res.status === 204) return null;
  const text = await res.text();
  const data = text ? JSON.parse(text) : null;
  if (!res.ok) {
    if (res.status === 401) window.dispatchEvent(new Event('mockmatch:unauthorized'));
    throw new ApiError(res.status, data?.error || `Request failed (${res.status})`);
  }
  return data;
}

export const api = {
  login: (email, password) => request('POST', '/api/auth/login', { email, password }),
  register: (payload) => request('POST', '/api/auth/register', payload),
  logout: () => request('POST', '/api/auth/logout'),

  me: () => request('GET', '/api/me'),
  updateProfile: (payload) => request('PUT', '/api/me/profile', payload),
  slots: () => request('GET', '/api/me/availability'),
  addSlot: (start) => request('POST', '/api/me/availability', { start }),
  deleteSlot: (id) => request('DELETE', `/api/me/availability/${id}`),

  recommendations: (topic, strategy) =>
    request('GET', `/api/recommendations?topic=${encodeURIComponent(topic)}&strategy=${encodeURIComponent(strategy)}`),

  blocks: () => request('GET', '/api/me/blocks'),
  block: (userId) => request('POST', '/api/me/blocks', { userId }),
  unblock: (userId) => request('DELETE', `/api/me/blocks/${userId}`),

  invitations: (box = 'all') => request('GET', `/api/invitations?box=${box}`),
  invite: (payload) => request('POST', '/api/invitations', payload),
  accept: (id) => request('POST', `/api/invitations/${id}/accept`),
  decline: (id, reason) => request('POST', `/api/invitations/${id}/decline`, { reason }),
  cancel: (id, reason) => request('POST', `/api/invitations/${id}/cancel`, { reason }),
  setMeetingLink: (id, meetingLink) => request('PUT', `/api/invitations/${id}/meeting-link`, { meetingLink }),
  leaveFeedback: (id, text, rating) => request('POST', `/api/invitations/${id}/feedback`, { text, rating }),

  notifications: () => request('GET', '/api/notifications'),
  unreadCount: () => request('GET', '/api/notifications/unread-count'),
  markRead: (id) => request('POST', `/api/notifications/${id}/read`),
  markAllRead: () => request('POST', '/api/notifications/read-all'),

  adminUsers: () => request('GET', '/api/admin/users'),
  adminInvitations: () => request('GET', '/api/admin/invitations'),
  auditLog: () => request('GET', '/api/admin/audit-log'),
};
