import { useEffect, useState } from 'react';
import { api } from '../api.js';
import Notice from '../components/Notice.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import { TOPIC_LABEL, formatDateTime, formatRange } from '../format.js';

// Read-only oversight view: lists all users and all invitations/sessions for admins.
export default function AdminPage() {
  const [users, setUsers] = useState([]);
  const [invitations, setInvitations] = useState([]);
  const [error, setError] = useState('');

  useEffect(() => {
    Promise.all([api.adminUsers(), api.adminInvitations()])
      .then(([u, i]) => { setUsers(u); setInvitations(i); })
      .catch((e) => setError(e.message));
  }, []);

  const topics = (list) => list.map((t) => TOPIC_LABEL[t]).join(', ') || '—';

  return (
    <div className="page wide">
      <h1>Administration</h1>
      <Notice>{error}</Notice>
      <section className="card">
        <h2>Users ({users.length})</h2>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Wants to practise</th><th>Can coach</th><th>Time zone</th><th>Joined</th></tr></thead>
            <tbody>
              {users.map((u) => (
                <tr key={u.id}><td>{u.displayName}</td><td>{u.email}</td><td>{u.role}</td>
                  <td>{topics(u.wantsToPractice)}</td><td>{topics(u.canCoach)}</td><td>{u.timezone}</td>
                  <td>{formatDateTime(u.createdAt)}</td></tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
      <section className="card">
        <h2>Invitations and sessions ({invitations.length})</h2>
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
    </div>
  );
}
