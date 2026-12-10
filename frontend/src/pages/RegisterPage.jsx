import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth.jsx';
import AuthLayout from '../components/AuthLayout.jsx';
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
    <AuthLayout>
      <h1>Create your account</h1>
      <p className="lead">It takes a minute. You can change everything later.</p>
      <form onSubmit={submit} className="form">
        <label>Name<input value={form.displayName} onChange={set('displayName')} placeholder="Your name" required maxLength={60} /></label>
        <label>Email<input type="email" value={form.email} onChange={set('email')} placeholder="you@northeastern.edu" required /></label>
        <label>Password
          <input type="password" value={form.password} onChange={set('password')} placeholder="At least 8 characters" required minLength={8} />
        </label>
        <fieldset>
          <legend>I want to practise</legend>
          <TopicPicker value={wants} onChange={setWants} name="I want to practise" />
        </fieldset>
        <fieldset>
          <legend>I can help a partner practise <span className="muted">(optional)</span></legend>
          <TopicPicker value={coaches} onChange={setCoaches} name="Topics I can help a partner practise (optional)" />
        </fieldset>
        <p className="small muted">Your time zone: {browserTimeZone()}</p>
        <Notice>{error}</Notice>
        <button className="btn primary block" disabled={busy}>
          {busy ? <><span className="spinner" /> Creating…</> : 'Create account'}
        </button>
      </form>
      <p className="auth-switch">Already registered? <Link to="/login">Log in</Link></p>
    </AuthLayout>
  );
}
