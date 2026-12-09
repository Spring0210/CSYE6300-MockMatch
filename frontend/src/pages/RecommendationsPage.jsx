import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import Notice from '../components/Notice.jsx';
import { TOPIC_LABEL, browserTimeZone, formatRange } from '../format.js';

// Native <dialog>-based modal for composing and sending an invitation to a recommended partner.
function InviteDialog({ draft, onClose, onFinish }) {
  const dialog = useRef(null);
  const [message, setMessage] = useState('');
  const [error, setError] = useState('');
  const [sending, setSending] = useState(false);

  useEffect(() => {
    const element = dialog.current;
    element.showModal();
    return () => element.close();
  }, []);

  const sendInvite = async (event) => {
    event.preventDefault();
    if (sending) return;
    setSending(true);
    setError('');
    try {
      await api.invite({ receiverId: draft.partnerId, topic: draft.topic, start: draft.start, message });
      onFinish('success', `Invitation sent to ${draft.displayName} for ${formatRange(draft.start)}.`);
    } catch (e) {
      if (e.status === 409) {
        onFinish('error', e.message);
      } else {
        setError(e.message);
        setSending(false);
      }
    }
  };

  return (
    <dialog ref={dialog} className="invite-dialog" aria-labelledby="invite-title"
      onCancel={(e) => { e.preventDefault(); if (!sending) onClose(); }}
      onClick={(e) => { if (e.target === e.currentTarget && !sending) onClose(); }}>
      <form className="card dialog" onSubmit={sendInvite}>
        <h2 id="invite-title">Invite {draft.displayName}</h2>
        <p><b>{TOPIC_LABEL[draft.topic]}</b> mock interview · 60 minutes</p>
        <p>{formatRange(draft.start)} ({browserTimeZone()})</p>
        <Notice>{error}</Notice>
        <label className="form">Message (optional)
          <textarea rows={3} maxLength={500} value={message} onChange={(e) => setMessage(e.target.value)}
            disabled={sending} />
        </label>
        <div className="row end">
          <button type="button" className="btn ghost" onClick={onClose} disabled={sending}>Cancel</button>
          <button className="btn primary" disabled={sending}>{sending ? 'Sending…' : 'Send invitation'}</button>
        </div>
      </form>
    </dialog>
  );
}

// Ranked partner suggestions for a chosen topic/strategy, with inline invite and optimistic refresh after sending.
export default function RecommendationsPage() {
  const { user } = useAuth();
  const [query, setQuery] = useState(() => ({ topic: user.wantsToPractice[0] || 'ALGORITHM', strategy: 'earliest' }));
  const [result, setResult] = useState(null);
  const [strategies, setStrategies] = useState([]);
  const [draft, setDraft] = useState(null);
  const [notice, setNotice] = useState(null);

  useEffect(() => {
    let active = true;
    api.recommendations(query.topic, query.strategy).then((data) => {
      if (active) {
        setStrategies(data.strategies);
        setResult({ query, data });
      }
    }).catch((e) => {
      if (active) setResult({ query, error: e.message });
    });
    return () => { active = false; };
  }, [query]);

  // Hide previous results immediately, even when refreshing the same topic and strategy.
  const current = result?.query === query ? result : null;
  const data = current?.data;
  const refresh = () => setQuery((previous) => ({ ...previous }));

  const finishInvite = (kind, text) => {
    setDraft(null);
    setNotice({ kind, text });
    refresh();
  };

  return (
    <div className="page">
      <h1>Find a practice partner</h1>
      <div className="toolbar">
        <label className="inline">Practise
          <select value={query.topic} onChange={(e) => setQuery({ ...query, topic: e.target.value })}>
            {Object.entries(TOPIC_LABEL).map(([t, label]) => <option key={t} value={t}>{label}</option>)}
          </select>
        </label>
        {strategies.length > 0 && (
          <div className="segmented" role="group" aria-label="Ranking strategy">
            {strategies.map((s) => (
              <button key={s.key} aria-pressed={query.strategy === s.key} className={query.strategy === s.key ? 'on' : ''}
                onClick={() => setQuery({ ...query, strategy: s.key })} title={s.description}>
                {s.label}
              </button>
            ))}
          </div>
        )}
        <button className="btn ghost small" onClick={refresh} disabled={!current}>Refresh</button>
      </div>
      <p className="muted small">{strategies.find((s) => s.key === query.strategy)?.description}</p>
      {!current && <p className="muted" role="status">Loading recommendations…</p>}
      <Notice>{current?.error}</Notice>
      {notice && <Notice kind={notice.kind} onClose={() => setNotice(null)}>{notice.text}</Notice>}
      {data?.hint && (
        <Notice kind="info">
          {data.hint} <Link to="/profile">Update my profile</Link>
        </Notice>
      )}

      {data?.partners.length > 0 && <p className="muted small">Shared times in {browserTimeZone()}</p>}
      <ol className="partner-list">
        {data?.partners.map((p, i) => (
          <li key={p.partnerId} className="card partner">
            <div className="partner-head">
              <span className="rank">#{i + 1}</span>
              <div>
                <h2>{p.displayName}</h2>
                <p className="muted small">{p.reason} · earliest {formatRange(p.earliestSlot)}</p>
              </div>
            </div>
            <div className="slot-buttons">
              {p.commonSlots.map((s) => {
                const received = p.receivedInvitations?.find((invitation) => invitation.start === s);
                if (received) {
                  return (
                    <Link key={s} className="btn slot received-slot" to={`/sessions?invitation=${received.invitationId}`}>
                      {formatRange(s)} <span>View received invitation</span>
                    </Link>
                  );
                }
                const invited = p.invitedSlots.includes(s);
                return (
                  <button key={s} className="btn slot" disabled={invited}
                    onClick={() => setDraft({ partnerId: p.partnerId, displayName: p.displayName, topic: data.topic, start: s })}>
                    {formatRange(s)}{invited ? ' · invited' : ''}
                  </button>
                );
              })}
            </div>
          </li>
        ))}
      </ol>
      {draft && <InviteDialog draft={draft} onClose={() => setDraft(null)} onFinish={finishInvite} />}
    </div>
  );
}
