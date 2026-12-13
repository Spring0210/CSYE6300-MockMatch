import assert from 'node:assert/strict';
import test from 'node:test';
import { canExportCalendar, toICalendar } from '../src/calendarAdapter.js';

const session = {
  id: 12, topic: 'OOD', status: 'CONFIRMED', direction: 'SENT',
  sender: { displayName: 'Murphy' }, receiver: { displayName: 'Ben' },
  updatedAt: '2026-10-31T22:30:15.123Z',
  // The same local time occurs twice as daylight saving time ends in New York.
  start: '2026-11-01T01:30:00-04:00', end: '2026-11-01T01:30:00-05:00',
  meetingLink: 'https://zoom.us/j/1234', message: 'Private note',
};

test('a confirmed session exports one private event with UTC times and a stable ID', () => {
  const file = toICalendar(session);
  assert.ok(file.startsWith('BEGIN:VCALENDAR\r\nVERSION:2.0\r\n'));
  assert.ok(file.endsWith('END:VEVENT\r\nEND:VCALENDAR\r\n'));
  assert.ok(file.includes('UID:session-12-20261101T053000Z@mockmatch.dev\r\n'));
  assert.ok(file.includes('DTSTAMP:20261031T223015Z\r\n'));
  assert.ok(file.includes('DTSTART:20261101T053000Z\r\nDTEND:20261101T063000Z\r\n'));
  assert.ok(file.includes('SUMMARY:MockMatch OOD with Ben\r\n'));
  assert.ok(file.includes('CLASS:PRIVATE\r\n'));
  assert.ok(file.includes(session.meetingLink));
  assert.ok(!file.includes(session.message));
  const received = toICalendar({ ...session, direction: 'RECEIVED', meetingLink: null });
  assert.ok(received.includes('SUMMARY:MockMatch OOD with Murphy\r\n'));
  assert.ok(!received.includes('DESCRIPTION:'));
  assert.equal(received.match(/UID:.+/)[0], file.match(/UID:.+/)[0]);
});

test('the adapter rejects admin views, missing sessions and all non-confirmed statuses', () => {
  for (const inv of [undefined, { ...session, direction: null },
    ...['PENDING', 'CANCELLED', 'COMPLETED', 'EXPIRED', 'DECLINED'].map((status) => ({ ...session, status }))]) {
    assert.equal(canExportCalendar(inv), false);
    assert.throws(() => toICalendar(inv), /confirmed sessions/);
  }
});

test('user text is escaped and folded without splitting Unicode characters or creating properties', () => {
  const name = '林🌱'.repeat(14);
  const file = toICalendar({ ...session, receiver: { displayName: name + ',A;B\\C\r\nEND:VEVENT' } });
  const lines = file.split('\r\n');
  assert.ok(lines.every((line) => Buffer.byteLength(line) <= 75));
  assert.equal(lines.filter((line) => line === 'END:VEVENT').length, 1);
  assert.ok(file.replaceAll('\r\n ', '').includes(name + '\\,A\\;B\\\\C\\nEND:VEVENT'));
});
