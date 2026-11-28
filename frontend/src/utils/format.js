import { CURRENCY_SYMBOL } from './constants.js';

export function formatPrice(value) {
  const amount = Number(value);
  return `${CURRENCY_SYMBOL} ${Number.isFinite(amount) ? amount.toFixed(2) : '0.00'}`;
}

export function formatEnum(value) {
  if (!value) return '';
  return String(value)
    .toLowerCase()
    .split('_')
    .map((part) => part.charAt(0).toUpperCase() + part.slice(1))
    .join(' ');
}

/** "2026-12-05" -> "Sat, Dec 5, 2026" (local date, no timezone shift). */
export function formatDate(isoDate) {
  if (!isoDate) return '—';
  const date = new Date(`${isoDate}T00:00:00`);
  if (Number.isNaN(date.getTime())) return isoDate;
  return date.toLocaleDateString(undefined, {
    weekday: 'short',
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  });
}

/** "13:00" -> "1:00 PM" for display. */
export function formatTime(time) {
  if (!time || !/^\d{1,2}:\d{2}$/.test(time)) return time || '—';
  const [hours, minutes] = time.split(':').map(Number);
  const date = new Date();
  date.setHours(hours, minutes, 0, 0);
  return date.toLocaleTimeString(undefined, {
    hour: 'numeric',
    minute: '2-digit',
  });
}

export function formatDateTime(date, time) {
  if (!date) return '—';
  return `${formatDate(date)} · ${formatTime(time)}`;
}

export function formatDateTimeInput(value) {
  if (!value) return '—';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return date.toLocaleString(undefined, {
    weekday: 'short',
    month: 'short',
    day: 'numeric',
    hour: 'numeric',
    minute: '2-digit',
  });
}

export function initials(name) {
  if (!name) return '?';
  const parts = String(name).trim().split(/\s+/);
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase();
  return `${parts[0][0]}${parts[parts.length - 1][0]}`.toUpperCase();
}

export function pluralize(count, singular, plural) {
  return count === 1 ? singular : plural;
}

function pad(value) {
  return String(value).padStart(2, '0');
}

export function toLocalDateInput(date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

export function toLocalDateTimeInput(date) {
  return `${toLocalDateInput(date)}T${pad(date.getHours())}:${pad(date.getMinutes())}`;
}

export function todayISO() {
  return toLocalDateInput(new Date());
}

/**
 * Default booking slot: the next half hour at least an hour from now, kept
 * inside a normal campus day. This is only a convenience default; the backend
 * re-checks the date, time and opening hours.
 */
export function defaultBookingSlot() {
  const slot = new Date(Date.now() + 60 * 60 * 1000);
  slot.setSeconds(0, 0);
  const minutes = slot.getMinutes();
  if (minutes <= 30) {
    slot.setMinutes(30);
  } else {
    slot.setMinutes(0);
    slot.setHours(slot.getHours() + 1);
  }
  if (slot.getHours() < 8) {
    slot.setHours(9, 0, 0, 0);
  }
  if (slot.getHours() >= 20) {
    slot.setDate(slot.getDate() + 1);
    slot.setHours(9, 0, 0, 0);
  }
  return { date: toLocalDateInput(slot), time: `${pad(slot.getHours())}:${pad(slot.getMinutes())}` };
}

/** Default assistant deadline: today 18:00, or tomorrow 18:00 late in the day. */
export function defaultDeadline() {
  const deadline = new Date();
  if (deadline.getHours() >= 15) {
    deadline.setDate(deadline.getDate() + 1);
  }
  deadline.setHours(18, 0, 0, 0);
  return toLocalDateTimeInput(deadline);
}

/** Groups real service listings by vendor for the landing page. */
export function groupServicesByVendor(services) {
  const groups = {};
  const list = Array.isArray(services) ? services : [];

  list.forEach((service) => {
    const key = String(service.vendorId);
    if (!groups[key]) {
      groups[key] = {
        vendorId: service.vendorId,
        vendorName: service.vendorName,
        location: service.location,
        categories: [],
        services: [],
        count: 0,
      };
    }
    const group = groups[key];
    group.services.push(service);
    group.count += 1;
    if (!group.categories.includes(service.category)) {
      group.categories.push(service.category);
    }
    if (!group.location && service.location) {
      group.location = service.location;
    }
  });

  return Object.values(groups).sort((a, b) => {
    if (b.count !== a.count) return b.count - a.count;
    return a.vendorName.localeCompare(b.vendorName);
  });
}

export function uniqueCategories(services) {
  const seen = {};
  const result = [];
  (Array.isArray(services) ? services : []).forEach((service) => {
    if (!seen[service.category]) {
      seen[service.category] = true;
      result.push(service.category);
    }
  });
  return result;
}

/** Reads the first field error for a named field, if the backend sent one. */
export function fieldErrorFor(error, field) {
  if (!error || !Array.isArray(error.fieldErrors)) return '';
  const match = error.fieldErrors.find((item) => item.field === field);
  return match ? match.message : '';
}
