import { STATUS_LABEL, TOPIC_LABEL } from './format.js';

// Count each invitation once, under its current status, even if its audit history has many events.
export function sessionStats(invitations) {
  const emptyRow = () => ({
    total: 0,
    counts: Object.fromEntries(Object.keys(STATUS_LABEL).map((status) => [status, 0])),
  });
  const byTopic = Object.fromEntries(Object.keys(TOPIC_LABEL).map((topic) => [topic, emptyRow()]));
  const overall = emptyRow();
  for (const { topic, status } of invitations) {
    byTopic[topic].counts[status]++;
    byTopic[topic].total++;
    overall.counts[status]++;
    overall.total++;
  }
  return { byTopic, overall };
}
