export const TOPIC_LABEL = {
  ALGORITHM: 'Algorithm',
  OOD: 'OOD',
  BQ: 'Behavioral Questions (BQ)',
};

export const STATUS_LABEL = {
  PENDING: 'Pending',
  CONFIRMED: 'Confirmed',
  DECLINED: 'Declined',
  CANCELLED: 'Cancelled',
  EXPIRED: 'Expired',
  COMPLETED: 'Completed',
};

export function browserTimeZone() {
  try {
    return Intl.DateTimeFormat().resolvedOptions().timeZone || 'UTC';
  } catch {
    return 'UTC';
  }
}

function sameDay(a, b) {
  return a.getFullYear() === b.getFullYear() && a.getMonth() === b.getMonth() && a.getDate() === b.getDate();
}

/** "Today 8:00 PM", "Tomorrow 7:00 PM", "Wed, Dec 3 · 7:00 PM" in the viewer's local time. */
export function formatSlot(iso, timeOptions = {}) {
  const d = new Date(iso);
  const now = new Date();
  const tomorrow = new Date(now);
  tomorrow.setDate(now.getDate() + 1);
  const time = d.toLocaleTimeString([], { hour: 'numeric', minute: '2-digit', ...timeOptions });
  if (sameDay(d, now)) return `Today ${time}`;
  if (sameDay(d, tomorrow)) return `Tomorrow ${time}`;
  const day = d.toLocaleDateString([], { weekday: 'short', month: 'short', day: 'numeric' });
  return `${day} · ${time}`;
}

export function formatRange(startIso, endIso) {
  const start = new Date(startIso);
  // Recommendations supply a start only. Every MockMatch session lasts one hour.
  const end = endIso ? new Date(endIso) : new Date(start.getTime() + 60 * 60 * 1000);
  const zone = start.getTimezoneOffset() !== end.getTimezoneOffset() ? { timeZoneName: 'short' } : {};
  const endLabel = sameDay(start, end)
    ? end.toLocaleTimeString([], { hour: 'numeric', minute: '2-digit', ...zone })
    : formatSlot(end, zone);
  return `${formatSlot(start, zone)} – ${endLabel}`;
}

export function formatDateTime(iso) {
  return new Date(iso).toLocaleString([], { month: 'short', day: 'numeric', hour: 'numeric', minute: '2-digit' });
}
