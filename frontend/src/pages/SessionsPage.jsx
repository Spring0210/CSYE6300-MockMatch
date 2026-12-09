import { useEffect, useRef, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { api } from '../api.js';
import Notice from '../components/Notice.jsx';
import StatusBadge from '../components/StatusBadge.jsx';
import { TOPIC_LABEL, browserTimeZone, formatDateTime, formatRange } from '../format.js';

const TABS = [
  { key: 'all', label: 'All' },
  { key: 'received', label: 'Received' },
  { key: 'sent', label: 'Sent' },
];

// Single invitation/session row with its status-dependent set of allowed actions (accept/decline/etc).
function SessionCard({ inv, selected, onChanged, onError }) {
  const card = useRef(null);
  const [mode, setMode] = useState(null); // 'decline' | 'cancel' | 'link'
  const [text, setText] = useState('');
  const [busy, setBusy] = useState(false);
  const sent = inv.direction === 'SENT';
  const other = sent ? inv.receiver : inv.sender;
  const can = (a) => inv.allowedActions.includes(a);

  useEffect(() => {
    if (selected) {
      card.current.focus({ preventScroll: true });
      card.current.scrollIntoView({ block: 'center' });
    }
  }, [selected]);

  const run = async (fn) => {
    if (busy) return;
    setBusy(true);
    onError('');
    try {
      await fn();
      setMode(null);
      setText('');
      onChanged();
    } catch (e) {
      onError(`${other.displayName} · ${formatRange(inv.start, inv.end)}. ${e.message}`);
      if (e.status === 409) onChanged();
    } finally {
      setBusy(false);
    }
  };

  const open = (m) => {
    setMode(m);
    setText(m === 'link' ? inv.meetingLink || '' : '');
  };

  return (
    <li ref={card} tabIndex={selected ? -1 : undefined} className={`card session${selected ? ' selected-session' : ''}`}>
      <div className="session-head">
        <div>
          <h2>{sent ? `You invited ${other.displayName}` : `${other.displayName} invited you`}</h2>
          <p className="muted small">
            {TOPIC_LABEL[inv.topic]} · {formatRange(inv.start, inv.end)}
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

      {inv.allowedActions.length > 0 && (
        <fieldset className="row session-actions" disabled={busy} aria-label="Invitation actions">
          {mode ? (
            <>
              <input className="grow" autoFocus value={text} onChange={(e) => setText(e.target.value)}
                placeholder={mode === 'link' ? 'https://zoom.us/j/…  ·  meet.google.com  ·  teams.microsoft.com' : 'Reason (optional)'} />
              {mode === 'link' && <button className="btn primary small" onClick={() => run(() => api.setMeetingLink(inv.id, text))}>Save link</button>}
              {mode === 'decline' && <button className="btn danger small" onClick={() => run(() => api.decline(inv.id, text))}>Decline</button>}
              {mode === 'cancel' && <button className="btn danger small" onClick={() => run(() => api.cancel(inv.id, text))}>{inv.status === 'PENDING' ? 'Withdraw' : 'Cancel session'}</button>}
              <button className="btn ghost small" onClick={() => setMode(null)}>Back</button>
            </>
          ) : (
            <>
              {can('ACCEPT') && <button className="btn primary small" onClick={() => run(() => api.accept(inv.id))}>Accept</button>}
              {can('DECLINE') && <button className="btn ghost small" onClick={() => open('decline')}>Decline</button>}
              {can('UPDATE_LINK') && <button className="btn primary small" onClick={() => open('link')}>{inv.meetingLink ? 'Change link' : 'Add meeting link'}</button>}
              {can('CANCEL') && <button className="btn ghost small" onClick={() => open('cancel')}>{inv.status === 'PENDING' ? 'Withdraw' : 'Cancel session'}</button>}
            </>
          )}
        </fieldset>
      )}
      <p className="tiny muted">Sent {formatDateTime(inv.createdAt)}</p>
    </li>
  );
}

// Lists the signed-in user's invitations/sessions, split into active and history, filterable by tab.
export default function SessionsPage() {
  const [params, setParams] = useSearchParams();
  const selectedId = params.get('invitation');
  const box = params.get('box');
  const tab = TABS.find((t) => t.key === box)?.key || (selectedId ? 'received' : 'all');
  // version is bumped (not reset) to force a refetch of the same tab after an action, since tab alone wouldn't change.
  const [version, setVersion] = useState(0);
  const [list, setList] = useState(null);
  const [error, setError] = useState('');

  useEffect(() => {
    let active = true;
    api.invitations(tab).then((items) => {
      if (active) setList({ tab, version, items });
    }).catch((e) => {
      if (active) setList({ tab, version, error: e.message });
    });
    return () => { active = false; };
  }, [tab, version]);

  // Guards against a stale response from a superseded tab/version render (e.g. rapid tab switching).
  const current = list?.tab === tab && list.version === version ? list : null;
  const items = current?.items;
  const refresh = () => setVersion((v) => v + 1);
  const switchTab = (key) => {
    setError('');
    setParams(key === 'all' ? {} : { box: key });
  };

  const upcoming = items?.filter((i) => i.status === 'PENDING' || i.status === 'CONFIRMED') || [];
  const history = items?.filter((i) => i.status !== 'PENDING' && i.status !== 'CONFIRMED') || [];
  const renderSession = (inv) => (
    <SessionCard key={inv.id} inv={inv} selected={String(inv.id) === selectedId} onChanged={refresh} onError={setError} />
  );

  return (
    <div className="page">
      <h1>My sessions</h1>
      <div className="segmented" role="tablist">
        {TABS.map((t) => (
          <button key={t.key} role="tab" aria-selected={tab === t.key} className={tab === t.key ? 'on' : ''}
            onClick={() => switchTab(t.key)}>{t.label}</button>
        ))}
      </div>
      <Notice onClose={() => setError('')}>{error}</Notice>
      {!current && <p role="status" className="muted">Loading sessions…</p>}
      {current?.error && <Notice>{current.error} <button className="btn ghost small" onClick={refresh}>Retry</button></Notice>}
      {selectedId && items && !items.some((i) => String(i.id) === selectedId)
        && <Notice kind="info">This invitation is unavailable.</Notice>}
      {items?.length > 0 && <p className="muted small">Session times in {browserTimeZone()}</p>}
      {items && items.length === 0 && <p className="muted">Nothing here yet. Find a partner and send an invitation.</p>}
      {upcoming.length > 0 && <h3>Active</h3>}
      <ul className="session-list">
        {upcoming.map(renderSession)}
      </ul>
      {history.length > 0 && <h3>History</h3>}
      <ul className="session-list">
        {history.map(renderSession)}
      </ul>
    </div>
  );
}
