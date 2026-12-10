import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import EmptyState from '../components/EmptyState.jsx';
import Icon from '../components/Icon.jsx';
import Notice from '../components/Notice.jsx';
import PageHeader from '../components/PageHeader.jsx';
import TopicPicker from '../components/TopicPicker.jsx';
import { browserTimeZone, formatRange } from '../format.js';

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
    </div>
  );
}
