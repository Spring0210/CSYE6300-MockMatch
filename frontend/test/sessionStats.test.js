import assert from 'node:assert/strict';
import test from 'node:test';
import { sessionStats } from '../src/sessionStats.js';

test('the admin table counts each invitation once in the corresponding topic and status', () => {
  const invitations = [
    { topic: 'OOD', status: 'PENDING' },
    { topic: 'OOD', status: 'CONFIRMED' },
    { topic: 'OOD', status: 'CONFIRMED' },
    { topic: 'ALGORITHM', status: 'CONFIRMED' },
    { topic: 'ALGORITHM', status: 'CANCELLED' },
  ];
  const { byTopic, overall } = sessionStats(invitations);
  assert.equal(overall.total, 5);
  assert.deepEqual(overall.counts, {
    PENDING: 1, CONFIRMED: 3, CANCELLED: 1, COMPLETED: 0, EXPIRED: 0, DECLINED: 0,
  });
  assert.equal(byTopic.OOD.counts.CONFIRMED, 2);
  assert.equal(byTopic.OOD.total, 3);
  assert.equal(byTopic.ALGORITHM.total, 2);
  assert.equal(byTopic.BQ.total, 0);
  assert.equal(byTopic.BQ.counts.CONFIRMED, 0);
});

test('empty data shows zero for every topic and status', () => {
  const { byTopic, overall } = sessionStats([]);
  assert.deepEqual(Object.keys(byTopic).sort(), ['ALGORITHM', 'BQ', 'OOD']);
  for (const row of [...Object.values(byTopic), overall]) {
    assert.equal(row.total, 0);
    assert.deepEqual(Object.values(row.counts), [0, 0, 0, 0, 0, 0]);
  }
});
