import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import Avatar from '../components/Avatar.jsx';
import EmptyState from '../components/EmptyState.jsx';
import Icon from '../components/Icon.jsx';
import Notice from '../components/Notice.jsx';
import PageHeader from '../components/PageHeader.jsx';
import TopicPicker from '../components/TopicPicker.jsx';
import { LEVEL_LABEL, browserTimeZone, formatRange } from '../format.js';

function pad(n) {
  return String(n).padStart(2, '0');
}

// Splits a Date into the separate date/time input values the <input type="date"/"time"> fields need,
// in the browser's local time zone.
function localSlotFields(date) {
  return {
    date: `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`,
    time: `${pad(date.getHours())}:${pad(date.getMinutes())}`,
  };
}

function nextHourDefaults() {
  const d = new Date();
  d.setHours(d.getHours() + 1, 0, 0, 0);
  return localSlotFields(d);
}

const MAX_BIO = 500;
const MAX_ROLES = 120;

// "About me": bio, experience level and target roles, shown to partners on recommendation cards.
function AboutSection({ user, setUser }) {
  const initial = { bio: user.bio || '', experienceLevel: user.experienceLevel || '', targetRoles: user.targetRoles || '' };
  const [form, setForm] = useState(initial);
  const [saving, setSaving] = useState(false);
  const [message, setMessage] = useState(null);
  const dirty = JSON.stringify(form) !== JSON.stringify(initial);
  const set = (k) => (e) => { setForm({ ...form, [k]: e.target.value }); setMessage(null); };

  const save = async (e) => {
    e.preventDefault();
    if (saving || !dirty) return;
    setSaving(true);
    setMessage(null);
    try {
      setUser(await api.updateProfile({
        bio: form.bio, targetRoles: form.targetRoles, experienceLevel: form.experienceLevel || null,
      }));
      setMessage({ kind: 'success', text: 'About me saved.' });
    } catch (err) {
      setMessage({ kind: 'error', text: `Could not save. ${err.message}` });
    } finally {
      setSaving(false);
    }
  };

  return (
    <section className="card">
      <div className="section-title"><Icon name="user" size={18} /><h2>About me</h2></div>
      <p className="section-desc">Optional. Partners see this on your card when deciding whom to invite.</p>
      <form className="form" onSubmit={save}>
        <div className="grid-2" style={{ marginBottom: 0 }}>
          <label>Experience level
            <select value={form.experienceLevel} onChange={set('experienceLevel')} disabled={saving}>
              <option value="" disabled={Boolean(user.experienceLevel)}>Not set</option>
              {Object.entries(LEVEL_LABEL).map(([k, label]) => <option key={k} value={k}>{label}</option>)}
            </select>
          </label>
          <label>Target roles
            <input value={form.targetRoles} onChange={set('targetRoles')} maxLength={MAX_ROLES} disabled={saving}
              placeholder="e.g. Backend SWE, New Grad" />
          </label>
        </div>
        <label>Bio
          <textarea rows={3} value={form.bio} onChange={set('bio')} maxLength={MAX_BIO} disabled={saving}
            placeholder="A line or two about your interview prep and what you would like to practise." />
          <span className="field-hint"><span /><span>{form.bio.length}/{MAX_BIO}</span></span>
        </label>
        {message && <Notice kind={message.kind} onClose={() => setMessage(null)}>{message.text}</Notice>}
        <div>
          <button className="btn primary" disabled={saving || !dirty}>
            {saving ? <><span className="spinner" /> Saving…</> : 'Save about me'}
          </button>
        </div>
      </form>
    </section>
  );
}

// Students this user blocked; unblocking makes them eligible again.
function BlockedSection() {
  const [blocked, setBlocked] = useState(null);
  const [error, setError] = useState('');
  const load = () => api.blocks().then(setBlocked).catch((e) => setError(e.message));
  useEffect(() => {
    load();
  }, []);

  const unblock = async (userId) => {
    try {
      await api.unblock(userId);
      load();
    } catch (e) {
      setError(e.message);
    }
  };

  return (
    <section className="card">
      <div className="section-title"><Icon name="ban" size={18} /><h2>Blocked students</h2></div>
      <p className="section-desc">You and the people below are never suggested to each other and cannot invite each other.</p>
      <Notice onClose={() => setError('')}>{error}</Notice>
      {blocked && blocked.length === 0 && <p className="muted small" style={{ margin: 0 }}>You have not blocked anyone.</p>}
      {blocked && blocked.length > 0 && (
        <ul className="slot-list" style={{ marginTop: 0 }}>
          {blocked.map((b) => (
            <li key={b.userId}>
              <span className="slot-time"><Avatar name={b.displayName} size={28} />{b.displayName}</span>
              <button className="btn ghost small" onClick={() => unblock(b.userId)}>Unblock</button>
            </li>
          ))}
        </ul>
      )}
    </section>
  );
}

/** One page for "what I want to practise", "what I can coach" and "when I'm free". */
export default function ProfilePage() {
  const { user, setUser } = useAuth();
  const [wants, setWants] = useState(user.wantsToPractice);
  const [coaches, setCoaches] = useState(user.canCoach);
  const [slots, setSlots] = useState([]);
  const [slotForm, setSlotForm] = useState(nextHourDefaults);
  const [msg, setMsg] = useState({ kind: 'success', text: '' });
  const [topicMessage, setTopicMessage] = useState(null);
  const [savingTopics, setSavingTopics] = useState(false);

  // Order-insensitive comparison against the saved sets, so re-toggling back to the same set isn't "dirty".
  const dirty = JSON.stringify([...wants].sort()) !== JSON.stringify([...user.wantsToPractice].sort())
    || JSON.stringify([...coaches].sort()) !== JSON.stringify([...user.canCoach].sort());

  const loadSlots = () => api.slots().then(setSlots).catch((e) => setMsg({ kind: 'error', text: e.message }));
  useEffect(() => {
    loadSlots();
  }, []);

  const saveTopics = async () => {
    if (savingTopics) return;
    if (!dirty) {
      setTopicMessage({ kind: 'info', text: 'Practice preferences are already saved.' });
      return;
    }
    setSavingTopics(true);
    setTopicMessage(null);
    try {
      setUser(await api.updateProfile({ wantsToPractice: wants, canCoach: coaches }));
      setTopicMessage({ kind: 'success', text: 'Practice preferences saved.' });
    } catch (e) {
      setTopicMessage({ kind: 'error', text: `Could not save practice preferences. ${e.message}` });
    } finally {
      setSavingTopics(false);
    }
  };

  const addSlot = async (e) => {
    e.preventDefault();
    const fields = new FormData(e.currentTarget);
    const time = fields.get('time');
    const local = new Date(`${fields.get('date')}T${time}`);
    // Round-trip check: catches times that don't exist locally (e.g. skipped by a DST spring-forward).
    if (localSlotFields(local).time !== time) {
      setMsg({ kind: 'error', text: 'This time does not exist in your time zone. Choose another start time.' });
      return;
    }
    try {
      await api.addSlot(local.toISOString());
      setMsg({ kind: 'success', text: 'Time slot added.' });
      const next = new Date(local.getTime() + 60 * 60 * 1000);
      setSlotForm(localSlotFields(next));
      loadSlots();
    } catch (err) {
      setMsg({ kind: 'error', text: err.message });
    }
  };

  const removeSlot = async (id) => {
    try {
      await api.deleteSlot(id);
      setMsg({ kind: 'success', text: 'Time slot removed.' });
      loadSlots();
    } catch (e) {
      setMsg({ kind: 'error', text: e.message });
    }
  };

  return (
    <div className="page">
      <PageHeader title="Practice profile"
        subtitle="What you want to practise, what you can help with, and when you are free. Partners are matched on all three." />
      <Notice kind={msg.kind} onClose={() => setMsg({ ...msg, text: '' })}>{msg.text}</Notice>

      <AboutSection user={user} setUser={setUser} />

      <section className="card">
        <div className="section-title"><Icon name="target" size={18} /><h2>Topics</h2></div>
        <p className="section-desc">Choose at least one topic to practise. Coaching topics are optional and let you swap help with a partner.</p>
        <div className="grid-2">
          <fieldset>
            <legend>I want to practise</legend>
            <TopicPicker value={wants} name="I want to practise" disabled={savingTopics}
              onChange={(topics) => {
                setWants(topics);
                setTopicMessage(null);
              }} />
          </fieldset>
          <fieldset>
            <legend>I can help a partner practise <span className="muted">(optional)</span></legend>
            <TopicPicker value={coaches} name="Topics I can help a partner practise (optional)" disabled={savingTopics}
              onChange={(topics) => {
                setCoaches(topics);
                setTopicMessage(null);
              }} />
          </fieldset>
        </div>
        {topicMessage && (
          <Notice kind={topicMessage.kind} onClose={() => setTopicMessage(null)}>{topicMessage.text}</Notice>
        )}
        <button type="button" className="btn primary" onClick={saveTopics} disabled={savingTopics}>
          {savingTopics ? <><span className="spinner" /> Saving…</> : 'Save preferences'}
        </button>
      </section>

      <section className="card">
        <div className="section-title"><Icon name="calendar" size={18} /><h2>Availability</h2></div>
        <p className="section-desc">
          Each slot is 60 minutes, in your local time zone ({browserTimeZone()}).
          {slots.some((slot) => !slot.booked) && ' Removing a slot cancels pending invitations for that time.'}
        </p>
        <form className="row" onSubmit={addSlot} style={{ marginTop: 0 }}>
          <label>Date<input name="date" type="date" value={slotForm.date} onChange={(e) => setSlotForm({ ...slotForm, date: e.target.value })} required /></label>
          <label>Start time<input name="time" type="time" step="1800" value={slotForm.time} onChange={(e) => setSlotForm({ ...slotForm, time: e.target.value })} required /></label>
          <button className="btn primary"><Icon name="plus" size={16} />Add slot</button>
        </form>
        {slots.length === 0 ? (
          <div style={{ marginTop: 16 }}>
            <EmptyState icon="calendar" title="No upcoming slots">Add a few free hours so classmates can find you.</EmptyState>
          </div>
        ) : (
          <ul className="slot-list">
            {slots.map((s) => (
              <li key={s.id}>
                <span className="slot-time"><Icon name="clock" size={16} />{formatRange(s.start, s.end)}</span>
                {s.booked ? <span className="badge status-confirmed"><span className="dot" />Booked</span>
                  : <button className="btn danger-ghost small" onClick={() => removeSlot(s.id)}><Icon name="trash" size={15} />Remove</button>}
              </li>
            ))}
          </ul>
        )}
      </section>

      <BlockedSection />
    </div>
  );
}
