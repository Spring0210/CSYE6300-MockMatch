import { useEffect, useState } from 'react';
import { api } from '../api.js';
import Avatar from '../components/Avatar.jsx';
import Notice from '../components/Notice.jsx';
import PageHeader from '../components/PageHeader.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import { EVENT_LABEL, STATUS_LABEL, TOPIC_LABEL, formatDateTime, formatRange } from '../format.js';
import { sessionStats } from '../sessionStats.js';

// Read-only oversight view: lists all users and all invitations/sessions for admins.
export default function AdminPage() {
  const [users, setUsers] = useState([]);
  const [invitations, setInvitations] = useState([]);
  const [audit, setAudit] = useState([]);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([api.adminUsers(), api.adminInvitations(), api.auditLog()])
      .then(([u, i, a]) => { setUsers(u); setInvitations(i); setAudit(a); })
      .catch((e) => setError(e.message));
  }, []);

  const topics = (list) => list.map((t) => TOPIC_LABEL[t]).join(', ') || '—';

  const { byTopic, overall } = sessionStats(invitations);
  const statuses = Object.keys(STATUS_LABEL);

  return (
    <div className="page wide">
      <PageHeader title="Administration" subtitle="Read-only overview of every account and every invitation." />
      <Notice>{error}</Notice>
      <div className="stat-grid">
        <div className="card stat"><div className="stat-label">Users</div><div className="stat-value">{users.length}</div></div>
        <div className="card stat"><div className="stat-label">Invitations</div><div className="stat-value">{invitations.length}</div></div>
        <div className="card stat"><div className="stat-label">Confirmed</div><div className="stat-value">{overall.counts.CONFIRMED}</div></div>
        <div className="card stat"><div className="stat-label">Completed</div><div className="stat-value">{overall.counts.COMPLETED}</div></div>
      </div>
      <section className="card">
        <h2 id="session-stats">Sessions by topic and status</h2>
        <p className="section-desc">Each invitation counts once under its current status.</p>
        <div className="table-wrap">
          <table aria-labelledby="session-stats">
            <thead>
              <tr>
                <th scope="col">Topic</th>
                {statuses.map((status) => <th key={status} scope="col">{STATUS_LABEL[status]}</th>)}
                <th scope="col">Total</th>
              </tr>
            </thead>
            <tbody>
              {Object.entries(byTopic).map(([topic, row]) => (
                <tr key={topic}>
                  <th scope="row">{TOPIC_LABEL[topic]}</th>
                  {statuses.map((status) => <td key={status}>{row.counts[status]}</td>)}
                  <td><strong>{row.total}</strong></td>
                </tr>
              ))}
              <tr>
                <th scope="row">All topics</th>
                {statuses.map((status) => <td key={status}><strong>{overall.counts[status]}</strong></td>)}
                <td><strong>{overall.total}</strong></td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
      <section className="card">
        <h2>Users</h2>
        <p className="section-desc">{users.length} accounts</p>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Wants to practise</th><th>Can coach</th><th>Time zone</th><th>Joined</th></tr></thead>
            <tbody>
              {users.map((u) => (
                <tr key={u.id}>
                  <td><span className="cell-user"><Avatar name={u.displayName} size={28} />{u.displayName}</span></td>
                  <td>{u.email}</td><td>{u.role === 'ADMIN' ? 'Admin' : 'Student'}</td>
                  <td>{topics(u.wantsToPractice)}</td><td>{topics(u.canCoach)}</td><td>{u.timezone}</td>
                  <td>{formatDateTime(u.createdAt)}</td></tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
      <section className="card">
        <h2>Invitations and sessions</h2>
        <p className="section-desc">{invitations.length} in total, newest first</p>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Invited by</th><th>Invited partner</th><th>Topic</th><th>When</th><th>Status</th><th>Note</th></tr></thead>
            <tbody>
              {invitations.map((i) => (
                <tr key={i.id}><td>{i.sender.displayName}</td><td>{i.receiver.displayName}</td><td>{TOPIC_LABEL[i.topic]}</td>
                  <td>{formatRange(i.start, i.end)}</td><td><StatusBadge status={i.status} /></td><td>{i.statusNote || ''}</td></tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
      <section className="card">
        <h2>Audit log</h2>
        <p className="section-desc">Every invitation event, recorded by the audit-log observer. Latest {audit.length} shown, newest first.</p>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Time</th><th>Event</th><th>Invitation</th><th>Summary</th></tr></thead>
            <tbody>
              {audit.map((a) => (
                <tr key={a.id}><td>{formatDateTime(a.occurredAt)}</td>
                  <td><span className="audit-type">{EVENT_LABEL[a.type] || a.type}</span></td>
                  <td>#{a.invitationId}</td><td>{a.summary}</td></tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
    </div>
  );
}
