import { TOPIC_LABEL } from './format.js';

// The API sets direction only for participants. The read-only admin view has no direction.
export function canExportCalendar(inv) {
  return inv?.status === 'CONFIRMED' && (inv.direction === 'SENT' || inv.direction === 'RECEIVED');
}

function utc(instant) {
  return new Date(instant).toISOString().replace(/[-:]/g, '').replace(/\.\d{3}Z$/, 'Z');
}

function escapeText(value) {
  return value.replace(/[\\;,]/g, '\\$&').replace(/\r\n?|\n/g, '\\n');
}

// RFC 5545 folds at 75 UTF-8 octets including the space starting a continuation line.
function fold(line) {
  const encoder = new TextEncoder();
  let result = '';
  let bytes = 0;
  for (const character of line) {
    const size = encoder.encode(character).length;
    if (bytes + size > 75) {
      result += '\r\n ';
      bytes = 1;
    }
    result += character;
    bytes += size;
  }
  return result;
}

/** Adapter from the participant's InvitationView to a standalone iCalendar event. */
export function toICalendar(inv) {
  if (!canExportCalendar(inv)) throw new Error('Only confirmed sessions can be exported.');
  const partner = inv.direction === 'SENT' ? inv.receiver : inv.sender;
  const start = utc(inv.start);
  const lines = [
    'BEGIN:VCALENDAR',
    'VERSION:2.0',
    'PRODID:-//MockMatch//Peer interviews//EN',
    'BEGIN:VEVENT',
    `UID:session-${inv.id}-${start}@mockmatch.dev`,
    `DTSTAMP:${utc(inv.updatedAt)}`,
    `DTSTART:${start}`,
    `DTEND:${utc(inv.end)}`,
    `SUMMARY:MockMatch ${TOPIC_LABEL[inv.topic]} with ${escapeText(partner.displayName)}`,
    'STATUS:CONFIRMED',
    'CLASS:PRIVATE',
  ];
  if (inv.meetingLink) lines.push(`DESCRIPTION:Join the meeting at ${escapeText(inv.meetingLink)}`);
  lines.push('END:VEVENT', 'END:VCALENDAR');
  return lines.map(fold).join('\r\n') + '\r\n';
}

export function downloadCalendar(inv) {
  const file = new Blob([toICalendar(inv)], { type: 'text/calendar;charset=utf-8' });
  const link = document.createElement('a');
  link.href = URL.createObjectURL(file);
  link.download = `mockmatch-${inv.id}.ics`;
  link.click();
  setTimeout(() => URL.revokeObjectURL(link.href), 1000);
}
