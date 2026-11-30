import { useCallback, useEffect, useState } from 'react';
import { api } from '../api.js';
import Notice from '../components/Notice.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import { TOPIC_LABEL, formatDateTime, formatRange } from '../format.js';

const TABS = [
  { key: 'all', label: 'All' },
  { key: 'received', label: 'Received' },
  { key: 'sent', label: 'Sent' },
];

function SessionCard({ inv, onChanged, onError }) {
  const [mode, setMode] = useState(null); // 'decline' | 'cancel' | 'link'
  const [text, setText] = useState('');
  const sent = inv.direction === 'SENT';
  const other = sent ? inv.receiver : inv.sender;
  const can = (a) => inv.allowedActions.includes(a);

  const run = async (fn) => {
    try {
      await fn();
      setMode(null);
      setText('');
      onChanged();
    } catch (e) {
      onError(e.message);
    }
  };

  const open = (m) => {
    setMode(m);
    setText(m === 'link' ? inv.meetingLink || '' : '');
  };

  return (
    <li className="card session">
      <div className="session-head">
        <div>
          <h2>{sent ? `You invited ${other.displayName}` : `${other.displayName} invited you`}</h2>
          <p className="muted small">
            {TOPIC_LABEL[inv.topic]} · {formatRange(inv.start, inv.end)} ·{' '}
            {sent ? `${other.displayName} interviews you first` : 'You interview first'}, then you swap roles
          </p>
        </div>
        <StatusBadge status={inv.status} />
      </div>
      {inv.message && <p className="quote">“{inv.message}”</p>}
      {inv.statusNote && <p className="small muted">{inv.statusNote}</p>}
      {inv.status === 'CONFIRMED' && (
        <p className="small">
          Meeting link:{' '}
          {inv.meetingLink ? <a href={inv.meetingLink} target="_blank" rel="noreferrer">{inv.meetingLink}</a>
            : <span className="muted">not added yet</span>}
        </p>
      )}
      {inv.status === 'COMPLETED' && inv.meetingLink && <p className="small muted">Link: {inv.meetingLink}</p>}

      {mode ? (
        <div className="row">
          <input className="grow" autoFocus value={text} onChange={(e) => setText(e.target.value)}
            placeholder={mode === 'link' ? 'https://zoom.us/j/…  ·  meet.google.com  ·  teams.microsoft.com' : 'Reason (optional)'} />
          {mode === 'link' && <button className="btn primary small" onClick={() => run(() => api.setMeetingLink(inv.id, text))}>Save link</button>}
          {mode === 'decline' && <button className="btn danger small" onClick={() => run(() => api.decline(inv.id, text))}>Decline</button>}
          {mode === 'cancel' && <button className="btn danger small" onClick={() => run(() => api.cancel(inv.id, text))}>{inv.status === 'PENDING' ? 'Withdraw' : 'Cancel session'}</button>}
          <button className="btn ghost small" onClick={() => setMode(null)}>Back</button>
        </div>
      ) : (
        inv.allowedActions.length > 0 && (
          <div className="row">
            {can('ACCEPT') && <button className="btn primary small" onClick={() => run(() => api.accept(inv.id))}>Accept</button>}
            {can('DECLINE') && <button className="btn ghost small" onClick={() => open('decline')}>Decline</button>}
            {can('UPDATE_LINK') && <button className="btn primary small" onClick={() => open('link')}>{inv.meetingLink ? 'Change link' : 'Add meeting link'}</button>}
            {can('CANCEL') && <button className="btn ghost small" onClick={() => open('cancel')}>{inv.status === 'PENDING' ? 'Withdraw' : 'Cancel session'}</button>}
          </div>
        )
      )}
      <p className="tiny muted">Sent {formatDateTime(inv.createdAt)}</p>
    </li>
  );
}

export default function SessionsPage() {
  const [tab, setTab] = useState('all');
  const [items, setItems] = useState(null);
  const [error, setError] = useState('');

  const load = useCallback(() => {
    api.invitations(tab).then(setItems).catch((e) => setError(e.message));
  }, [tab]);

  useEffect(load, [load]);

  const upcoming = items?.filter((i) => i.status === 'PENDING' || i.status === 'CONFIRMED') || [];
  const history = items?.filter((i) => i.status !== 'PENDING' && i.status !== 'CONFIRMED') || [];

  return (
    <div className="page">
      <h1>My sessions</h1>
      <div className="segmented" role="tablist">
        {TABS.map((t) => (
          <button key={t.key} role="tab" aria-selected={tab === t.key} className={tab === t.key ? 'on' : ''}
            onClick={() => setTab(t.key)}>{t.label}</button>
        ))}
      </div>
      <Notice onClose={() => setError('')}>{error}</Notice>
      {items && items.length === 0 && <p className="muted">Nothing here yet. Find a partner and send an invitation.</p>}
      {upcoming.length > 0 && <h3>Active</h3>}
      <ul className="session-list">
        {upcoming.map((inv) => <SessionCard key={inv.id} inv={inv} onChanged={load} onError={setError} />)}
      </ul>
      {history.length > 0 && <h3>History</h3>}
      <ul className="session-list">
        {history.map((inv) => <SessionCard key={inv.id} inv={inv} onChanged={load} onError={setError} />)}
      </ul>
    </div>
  );
}
