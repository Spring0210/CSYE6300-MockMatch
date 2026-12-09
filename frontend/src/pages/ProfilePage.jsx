import { useEffect, useState } from 'react';
import { api } from '../api.js';
import { useAuth } from '../auth.jsx';
import Notice from '../components/Notice.jsx';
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
      <h1>My practice profile</h1>
      <Notice kind={msg.kind} onClose={() => setMsg({ ...msg, text: '' })}>{msg.text}</Notice>

      <section className="card">
        <h2>What do you want to practise?</h2>
        <div className="grid-2">
          <div>
            <h3>I want to practise</h3>
            <TopicPicker value={wants} name="I want to practise" disabled={savingTopics}
              onChange={(topics) => {
                setWants(topics);
                setTopicMessage(null);
              }} />
          </div>
          <div>
            <h3>Topics I can help a partner practise (optional)</h3>
            <TopicPicker value={coaches} name="Topics I can help a partner practise (optional)" disabled={savingTopics}
              onChange={(topics) => {
                setCoaches(topics);
                setTopicMessage(null);
              }} />
          </div>
        </div>
        <button type="button" className="btn primary" onClick={saveTopics} disabled={savingTopics}>
          {savingTopics ? 'Saving…' : 'Save preferences'}
        </button>
        {topicMessage && (
          <Notice kind={topicMessage.kind} onClose={() => setTopicMessage(null)}>{topicMessage.text}</Notice>
        )}
      </section>

      <section className="card">
        <h2>When are you free?</h2>
        <p className="muted small">Each slot is 60 minutes. Enter times in your local time zone ({browserTimeZone()}).</p>
        {slots.some((slot) => !slot.booked) && (
          <p className="muted small">Removing a slot cancels pending invitations for that time.</p>
        )}
        <form className="row" onSubmit={addSlot}>
          <label>Date<input name="date" type="date" value={slotForm.date} onChange={(e) => setSlotForm({ ...slotForm, date: e.target.value })} required /></label>
          <label>Start time<input name="time" type="time" step="1800" value={slotForm.time} onChange={(e) => setSlotForm({ ...slotForm, time: e.target.value })} required /></label>
          <button className="btn primary">Add slot</button>
        </form>
        {slots.length === 0 ? (
          <p className="muted">No upcoming slots yet. Add a few so classmates can find you.</p>
        ) : (
          <ul className="slot-list">
            {slots.map((s) => (
              <li key={s.id}>
                <span>{formatRange(s.start, s.end)}</span>
                {s.booked ? <span className="badge status-confirmed">Booked</span>
                  : <button className="btn ghost small" onClick={() => removeSlot(s.id)}>Remove</button>}
              </li>
            ))}
          </ul>
        )}
      </section>
    </div>
  );
}
