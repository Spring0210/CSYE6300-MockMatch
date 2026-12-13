import { useEffect, useRef, useState } from 'react';
import { Link } from 'react-router-dom';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import Avatar from '../components/Avatar.jsx';
import EmptyState from '../components/EmptyState.jsx';
import Icon from '../components/Icon.jsx';
import Notice from '../components/Notice.jsx';
import PageHeader from '../components/PageHeader.jsx';
import Skeleton from '../components/Skeleton.jsx';
import { LEVEL_LABEL, TOPIC_LABEL, browserTimeZone, formatRange } from '../format.js';

function formatGap(minutes) {
  const hours = minutes / 60;
  return Number.isInteger(hours) ? `${hours} h` : `${hours.toFixed(1)} h`;
}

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
        <div className="dialog-head">
          <Avatar name={draft.displayName} size={44} />
          <div>
            <h2 id="invite-title">Invite {draft.displayName}</h2>
            <p className="muted small" style={{ margin: 0 }}>They will get a notification and can accept or decline.</p>
          </div>
        </div>
        <div className="dialog-summary">
          <div><Icon name="target" size={16} /><span><b>{TOPIC_LABEL[draft.topic]}</b> mock interview · 60 minutes</span></div>
          <div><Icon name="clock" size={16} /><span>{formatRange(draft.start)} <span className="muted">({browserTimeZone()})</span></span></div>
        </div>
        <Notice>{error}</Notice>
        <label>Message <span className="field-hint"><span>Optional</span><span>{message.length}/500</span></span>
          <textarea rows={3} maxLength={500} value={message} onChange={(e) => setMessage(e.target.value)}
            placeholder="Hi! Want to run an OOD round together?" disabled={sending} />
        </label>
        <div className="row end">
          <button type="button" className="btn ghost" onClick={onClose} disabled={sending}>Cancel</button>
          <button className="btn primary" disabled={sending}>
            {sending ? <><span className="spinner" /> Sending…</> : <>Send invitation <Icon name="arrowRight" size={16} /></>}
          </button>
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
  const [confirmBlock, setConfirmBlock] = useState(null); // partnerId awaiting confirmation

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

  const block = async (p) => {
    try {
      await api.block(p.partnerId);
      setNotice({ kind: 'success', text: `${p.displayName} is blocked. Neither of you will be suggested to the other. You can unblock them on your profile.` });
      refresh();
    } catch (e) {
      setNotice({ kind: 'error', text: e.message });
    } finally {
      setConfirmBlock(null);
    }
  };

  const finishInvite = (kind, text) => {
    setDraft(null);
    setNotice({ kind, text });
    refresh();
  };

  return (
    <div className="page">
      <PageHeader title="Find a practice partner"
        subtitle="Classmates who share a free hour with you and either want the same topic or can swap coaching.">
        <button className="btn ghost small" onClick={refresh} disabled={!current}>
          <Icon name="refresh" size={15} />Refresh
        </button>
      </PageHeader>
      <div className="toolbar">
        <label className="inline">
          <span className="sr-only">Topic</span>
          <select value={query.topic} onChange={(e) => setQuery({ ...query, topic: e.target.value })} aria-label="Topic">
            {Object.entries(TOPIC_LABEL).map(([t, label]) => <option key={t} value={t}>{label}</option>)}
          </select>
        </label>
        {strategies.length > 0 && (
          <div className="segmented" role="group" aria-label="Ranking strategy" style={{ flexWrap: 'wrap' }}>
            {strategies.map((s) => (
              <button key={s.key} aria-pressed={query.strategy === s.key} className={query.strategy === s.key ? 'on' : ''}
                onClick={() => setQuery({ ...query, strategy: s.key })} title={s.description}>
                {s.label}
              </button>
            ))}
          </div>
        )}
      </div>
      <p className="toolbar-hint">
        <Icon name="sparkles" size={14} />
        {strategies.find((s) => s.key === query.strategy)?.description || 'Ranking partners…'}
        {data?.partners.length > 0 && <> · times in {browserTimeZone()}</>}
      </p>
      <Notice>{current?.error}</Notice>
      {notice && <Notice kind={notice.kind} onClose={() => setNotice(null)}>{notice.text}</Notice>}
      {!current && <Skeleton rows={2} />}
      {data?.hint && (
        <EmptyState icon={data.hint.startsWith('Add') ? 'calendar' : 'users'} title="No partners yet"
          action={<Link className="btn secondary small" to="/profile">Update my profile</Link>}>
          {data.hint}
        </EmptyState>
      )}

      <ol className="partner-list">
        {data?.partners.map((p, i) => (
          <li key={p.partnerId} className="card partner interactive">
            <div className="partner-head">
              <Avatar name={p.displayName} size={48} />
              <div className="partner-main">
                <div className="partner-title">
                  <h2>{p.displayName}</h2>
                  <span className="rank">#{i + 1}</span>
                  <div className="card-actions">
                    {confirmBlock === p.partnerId ? (
                      <span className="confirm-inline">
                        Block {p.displayName}?
                        <button className="btn danger small" onClick={() => block(p)}>Block</button>
                        <button className="btn quiet small" onClick={() => setConfirmBlock(null)}>Keep</button>
                      </span>
                    ) : (
                      <button className="btn quiet small" onClick={() => setConfirmBlock(p.partnerId)}
                        title={`Stop matching with ${p.displayName}`}>
                        <Icon name="ban" size={14} />Block
                      </button>
                    )}
                  </div>
                </div>
                <p className="reason"><Icon name="sparkles" size={14} />{p.reason}</p>
                {p.bio && <p className="bio">{p.bio}</p>}
                <ul className="pills">
                  <li className="pill">
                    <Icon name="star" size={13} />
                    {p.ratingCount > 0
                      ? `${p.averageRating.toFixed(1)}/5 · ${p.ratingCount} rating${p.ratingCount === 1 ? '' : 's'}`
                      : 'No ratings yet'}
                  </li>
                  {p.experienceLevel && <li className="pill accent"><Icon name="star" size={13} />{LEVEL_LABEL[p.experienceLevel]}</li>}
                  {p.targetRoles && <li className="pill"><Icon name="target" size={13} />{p.targetRoles}</li>}
                  <li className="pill"><Icon name="clock" size={13} />Earliest {formatRange(p.earliestSlot)}</li>
                  {p.timezone && (
                    <li className="pill"><Icon name="globe" size={13} />{p.timezone}
                      {p.timezoneGapMinutes > 0 && <> · {formatGap(p.timezoneGapMinutes)} apart</>}
                    </li>
                  )}
                </ul>
              </div>
            </div>
            <div className="slot-section">
              <div className="slot-label">Pick a shared hour</div>
              <div className="slot-buttons">
                {p.commonSlots.map((s) => {
                  const received = p.receivedInvitations?.find((invitation) => invitation.start === s);
                  if (received) {
                    return (
                      <Link key={s} className="btn slot received-slot" to={`/sessions?invitation=${received.invitationId}`}>
                        {formatRange(s)} <span>View received invitation →</span>
                      </Link>
                    );
                  }
                  const invited = p.invitedSlots.includes(s);
                  return (
                    <button key={s} className={`btn slot${invited ? ' invited' : ''}`} disabled={invited}
                      onClick={() => setDraft({ partnerId: p.partnerId, displayName: p.displayName, topic: data.topic, start: s })}>
                      <Icon name={invited ? 'check' : 'clock'} size={14} />
                      {formatRange(s)}{invited ? ' · invited' : ''}
                    </button>
                  );
                })}
              </div>
            </div>
          </li>
        ))}
      </ol>
      {draft && <InviteDialog draft={draft} onClose={() => setDraft(null)} onFinish={finishInvite} />}
    </div>
  );
}
