import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import Notice from '../components/Notice.jsx';
import { TOPIC_LABEL, formatSlot } from '../format.js';

export default function RecommendationsPage() {
  const { user } = useAuth();
  const [topic, setTopic] = useState(user.wantsToPractice[0] || 'ALGORITHM');
  const [strategy, setStrategy] = useState('earliest');
  const [data, setData] = useState(null);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [draft, setDraft] = useState(null); // { partner, slot }
  const [message, setMessage] = useState('');
  const [sending, setSending] = useState(false);

  const load = useCallback(() => {
    setError('');
    api.recommendations(topic, strategy).then(setData).catch((e) => setError(e.message));
  }, [topic, strategy]);

  useEffect(load, [load]);

  const sendInvite = async () => {
    setSending(true);
    try {
      await api.invite({ receiverId: draft.partner.partnerId, topic, start: draft.slot, message });
      setSuccess(`Invitation sent to ${draft.partner.displayName} for ${formatSlot(draft.slot)}.`);
      setDraft(null);
      setMessage('');
      load();
    } catch (e) {
      setError(e.message);
    } finally {
      setSending(false);
    }
  };

  return (
    <div className="page">
      <h1>Find a practice partner</h1>
      <div className="toolbar">
        <label className="inline">Practise
          <select value={topic} onChange={(e) => setTopic(e.target.value)}>
            {['ALGORITHM', 'OOD'].map((t) => <option key={t} value={t}>{TOPIC_LABEL[t]}</option>)}
          </select>
        </label>
        <div className="segmented" role="tablist" aria-label="Ranking strategy">
          {(data?.strategies || []).map((s) => (
            <button key={s.key} role="tab" aria-selected={strategy === s.key}
              className={strategy === s.key ? 'on' : ''} onClick={() => setStrategy(s.key)} title={s.description}>
              {s.label}
            </button>
          ))}
        </div>
      </div>
      {data && <p className="muted small">{data.strategies.find((s) => s.key === strategy)?.description}</p>}

      <Notice onClose={() => setError('')}>{error}</Notice>
      <Notice kind="success" onClose={() => setSuccess('')}>{success}</Notice>
      {data?.hint && (
        <Notice kind="info">
          {data.hint} <Link to="/profile">Update my profile</Link>
        </Notice>
      )}

      <ol className="partner-list">
        {data?.partners.map((p, i) => (
          <li key={p.partnerId} className="card partner">
            <div className="partner-head">
              <span className="rank">#{i + 1}</span>
              <div>
                <h2>{p.displayName}</h2>
                <p className="muted small">{p.reason} · earliest {formatSlot(p.earliestSlot)}</p>
              </div>
            </div>
            <div className="slot-buttons">
              {p.commonSlots.map((s) => {
                const invited = p.invitedSlots.includes(s);
                return (
                  <button key={s} className="btn slot" disabled={invited}
                    onClick={() => setDraft({ partner: p, slot: s })}>
                    {formatSlot(s)}{invited ? ' · invited' : ''}
                  </button>
                );
              })}
            </div>
          </li>
        ))}
      </ol>

      {draft && (
        <div className="overlay" onClick={() => setDraft(null)}>
          <div className="card dialog" role="dialog" aria-modal="true" onClick={(e) => e.stopPropagation()}>
            <h2>Invite {draft.partner.displayName}</h2>
            <p><b>{TOPIC_LABEL[topic]}</b> mock interview · {formatSlot(draft.slot)} · 60 minutes</p>
            <p className="muted small">{draft.partner.displayName} will be your interviewer.</p>
            <label className="form">Message (optional)
              <textarea rows={3} maxLength={500} value={message} onChange={(e) => setMessage(e.target.value)}
                placeholder="e.g. I'd like to try a parking-lot design question." />
            </label>
            <div className="row end">
              <button className="btn ghost" onClick={() => setDraft(null)}>Cancel</button>
              <button className="btn primary" onClick={sendInvite} disabled={sending}>
                {sending ? 'Sending…' : 'Send invitation'}
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
