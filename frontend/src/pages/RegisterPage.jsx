import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth.jsx';
import Notice from '../components/Notice.jsx';
import TopicPicker from '../components/TopicPicker.jsx';
import { browserTimeZone } from '../format.js';

// Account creation form; captures practice/coaching topics and the browser's time zone up front.
export default function RegisterPage() {
  const { register } = useAuth();
  const navigate = useNavigate();
  const [form, setForm] = useState({ email: '', displayName: '', password: '' });
  const [wants, setWants] = useState([]);
  const [coaches, setCoaches] = useState([]);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  const set = (k) => (e) => setForm({ ...form, [k]: e.target.value });

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      await register({ ...form, timezone: browserTimeZone(), wantsToPractice: wants, canCoach: coaches });
      navigate('/profile');
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="card auth-card">
        <h1 className="brand-lg">Create your account</h1>
        <form onSubmit={submit} className="form">
          <label>Name<input value={form.displayName} onChange={set('displayName')} required maxLength={60} /></label>
          <label>Email<input type="email" value={form.email} onChange={set('email')} required /></label>
          <label>Password (8+ characters)<input type="password" value={form.password} onChange={set('password')} required minLength={8} /></label>
          <fieldset>
            <legend>I want to practise</legend>
            <TopicPicker value={wants} onChange={setWants} name="I want to practise" />
          </fieldset>
          <fieldset>
            <legend>Topics I can help a partner practise (optional)</legend>
            <TopicPicker value={coaches} onChange={setCoaches} name="Topics I can help a partner practise (optional)" />
          </fieldset>
          <p className="small muted">Time zone: {browserTimeZone()}</p>
          <Notice>{error}</Notice>
          <button className="btn primary" disabled={busy}>{busy ? 'Creating…' : 'Create account'}</button>
        </form>
        <p className="muted small">Already registered? <Link to="/login">Log in</Link></p>
      </div>
    </div>
  );
}
