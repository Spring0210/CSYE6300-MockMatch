import { useEffect, useRef, useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../api.js';
import { canExportCalendar, downloadCalendar } from '../calendarAdapter.js';
import Avatar from '../components/Avatar.jsx';
import EmptyState from '../components/EmptyState.jsx';
import Icon from '../components/Icon.jsx';
import Notice from '../components/Notice.jsx';
import PageHeader from '../components/PageHeader.jsx';
import Skeleton from '../components/Skeleton.jsx';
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
  const [mode, setMode] = useState(null); // 'decline' | 'cancel' | 'link' | 'feedback'
  const [text, setText] = useState('');
  const [rating, setRating] = useState('');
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

  const exportCalendar = async () => {
    // Fetch the latest link and status in case the other participant changed the session.
    const latest = (await api.invitations(inv.direction.toLowerCase())).find((i) => i.id === inv.id);
    if (!canExportCalendar(latest)) {
      onChanged();
      throw new Error('This session is no longer available for export.');
    }
    downloadCalendar(latest);
  };

  const open = (m) => {
    setMode(m);
    setRating('');
    setText(m === 'link' ? inv.meetingLink || '' : '');
  };

  return (
    <li ref={card} tabIndex={selected ? -1 : undefined} className={`card session${selected ? ' selected-session' : ''}`}>
      <div className="session-head">
        <div className="session-who">
          <Avatar name={other.displayName} size={42} />
          <div>
            <h2>{sent ? `You invited ${other.displayName}` : `${other.displayName} invited you`}</h2>
            <div className="session-meta">
              <span><Icon name="target" size={14} />{TOPIC_LABEL[inv.topic]}</span>
              <span><Icon name="clock" size={14} />{formatRange(inv.start, inv.end)}</span>
            </div>
          </div>
        </div>
        <StatusBadge status={inv.status} />
      </div>
      {(inv.message || inv.statusNote || inv.status === 'CONFIRMED' || inv.myFeedback || inv.partnerFeedback
        || (inv.status === 'COMPLETED' && inv.meetingLink)) && (
        <div className="session-body">
          {inv.message && <p className="quote">“{inv.message}”</p>}
          {inv.statusNote && <p className="status-note">{inv.statusNote}</p>}
          {inv.status === 'CONFIRMED' && (inv.meetingLink ? (
            <div className="meeting-link"><Icon name="link" size={15} />
              <a href={inv.meetingLink} target="_blank" rel="noreferrer">{inv.meetingLink}</a></div>
          ) : (
            <div className="meeting-link missing"><Icon name="link" size={15} />No meeting link yet</div>
          ))}
          {inv.status === 'COMPLETED' && inv.meetingLink && <p className="status-note">Link: {inv.meetingLink}</p>}
          {inv.partnerFeedback && (
            <div className="feedback partner">
              <div className="feedback-head"><Icon name="message" size={14} />Feedback from {other.displayName}
                <span className="feedback-date">{formatDateTime(inv.partnerFeedback.createdAt)}</span></div>
              {inv.partnerFeedback.rating != null && <p>Rating received · {inv.partnerFeedback.rating}/5</p>}
              <p>{inv.partnerFeedback.text}</p>
            </div>
          )}
          {inv.myFeedback && (
            <div className="feedback mine">
              <div className="feedback-head"><Icon name="check" size={14} />Your feedback for {other.displayName}
                <span className="feedback-date">{formatDateTime(inv.myFeedback.createdAt)}</span></div>
              {inv.myFeedback.rating != null && <p>Your rating · {inv.myFeedback.rating}/5</p>}
              <p>{inv.myFeedback.text}</p>
            </div>
          )}
        </div>
      )}

      {inv.allowedActions.length > 0 && (
        <fieldset className="session-actions" disabled={busy} aria-label="Invitation actions">
          {mode === 'feedback' ? (
            <div className="feedback-form">
              <label>Feedback for {other.displayName}
                <textarea rows={4} maxLength={1000} autoFocus value={text} onChange={(e) => setText(e.target.value)}
                  placeholder="What went well? What should they practise next?" />
                <span className="field-hint"><span>Only you and {other.displayName} can read this.</span><span>{text.length}/1000</span></span>
              </label>
              <label>Session rating (optional)
                <select value={rating} onChange={(e) => setRating(e.target.value)}>
                  <option value="">No rating</option>
                  {[5, 4, 3, 2, 1].map((value) => <option key={value} value={value}>{value} out of 5</option>)}
                </select>
                <span className="field-hint">Other students can see {other.displayName}’s average rating and rating count.</span>
              </label>
              <div className="row end" style={{ marginTop: 0 }}>
                <button className="btn quiet small" onClick={() => setMode(null)}>Cancel</button>
                <button className="btn primary small" disabled={!text.trim()}
                  onClick={() => run(() => api.leaveFeedback(inv.id, text, rating ? Number(rating) : null))}>Send feedback</button>
              </div>
            </div>
          ) : mode ? (
            <>
              <input className="grow" autoFocus value={text} onChange={(e) => setText(e.target.value)}
                placeholder={mode === 'link' ? 'https://zoom.us/j/…  ·  meet.google.com  ·  teams.microsoft.com' : 'Reason (optional)'} />
              {mode === 'link' && <button className="btn primary small" onClick={() => run(() => api.setMeetingLink(inv.id, text))}>Save link</button>}
              {mode === 'decline' && <button className="btn danger small" onClick={() => run(() => api.decline(inv.id, text))}>Decline</button>}
              {mode === 'cancel' && <button className="btn danger small" onClick={() => run(() => api.cancel(inv.id, text))}>{inv.status === 'PENDING' ? 'Withdraw' : 'Cancel session'}</button>}
              <button className="btn quiet small" onClick={() => setMode(null)}>Back</button>
            </>
          ) : (
            <>
              {can('ACCEPT') && <button className="btn primary small" onClick={() => run(() => api.accept(inv.id))}><Icon name="check" size={15} />Accept</button>}
              {can('DECLINE') && <button className="btn ghost small" onClick={() => open('decline')}>Decline</button>}
              {can('UPDATE_LINK') && <button className="btn secondary small" onClick={() => open('link')}><Icon name="link" size={15} />{inv.meetingLink ? 'Change link' : 'Add meeting link'}</button>}
              {canExportCalendar(inv) && <button className="btn ghost small" onClick={() => run(exportCalendar)}>
                <Icon name="calendar" size={15} />Export calendar (.ics)
              </button>}
              {can('LEAVE_FEEDBACK') && <button className="btn primary small" onClick={() => open('feedback')}><Icon name="message" size={15} />Leave feedback</button>}
              {can('CANCEL') && <button className="btn danger-ghost small" onClick={() => open('cancel')}>{inv.status === 'PENDING' ? 'Withdraw' : 'Cancel session'}</button>}
            </>
          )}
        </fieldset>
      )}
      <p className="tiny">Sent {formatDateTime(inv.createdAt)}</p>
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
      <PageHeader title="My sessions" subtitle={`Invitations you sent and received, and your confirmed sessions. Times in ${browserTimeZone()}.`} />
      <div className="toolbar">
        <div className="segmented" role="tablist">
          {TABS.map((t) => (
            <button key={t.key} role="tab" aria-selected={tab === t.key} className={tab === t.key ? 'on' : ''}
              onClick={() => switchTab(t.key)}>{t.label}</button>
          ))}
        </div>
      </div>
      <Notice onClose={() => setError('')}>{error}</Notice>
      {!current && <Skeleton rows={3} />}
      {current?.error && <Notice>{current.error} <button className="btn ghost small" onClick={refresh}>Retry</button></Notice>}
      {selectedId && items && !items.some((i) => String(i.id) === selectedId)
        && <Notice kind="info">This invitation is unavailable.</Notice>}
      {items && items.length === 0 && (
        <EmptyState icon="calendar" title="Nothing here yet"
          action={<Link className="btn primary small" to="/partners"><Icon name="users" size={15} />Find a partner</Link>}>
          Pick a shared hour on a partner's card to send your first invitation.
        </EmptyState>
      )}
      {upcoming.length > 0 && <h3>Active · {upcoming.length}</h3>}
      <ul className="session-list">
        {upcoming.map(renderSession)}
      </ul>
      {history.length > 0 && <h3>History · {history.length}</h3>}
      <ul className="session-list">
        {history.map(renderSession)}
      </ul>
    </div>
  );
}
