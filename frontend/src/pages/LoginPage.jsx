import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth.jsx';
import AuthLayout from '../components/AuthLayout.jsx';
import Avatar from '../components/Avatar.jsx';
import Icon from '../components/Icon.jsx';
import Notice from '../components/Notice.jsx';

const DEMO = [
  { id: 'murphy', role: 'Wants OOD' },
  { id: 'ben', role: 'Wants Algorithm' },
  { id: 'kevin', role: 'Wants Algorithm' },
  { id: 'admin', role: 'Administrator' },
];
const cap = (s) => s[0].toUpperCase() + s.slice(1);

// Login form; the demo-account buttons prefill the seeded accounts for grading/demo purposes.
export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setError('');
    try {
      const user = await login(email, password);
      navigate(user.role === 'ADMIN' ? '/admin' : '/partners');
    } catch (err) {
      setError(err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <AuthLayout>
      <h1>Welcome back</h1>
      <p className="lead">Log in to find a partner and manage your sessions.</p>
      <form onSubmit={submit} className="form">
        <label>Email<input type="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="you@northeastern.edu" required autoFocus /></label>
        <label>Password<input type="password" value={password} onChange={(e) => setPassword(e.target.value)} placeholder="••••••••" required /></label>
        <Notice>{error}</Notice>
        <button className="btn primary block" disabled={busy}>
          {busy ? <><span className="spinner" /> Logging in…</> : 'Log in'}
        </button>
      </form>
      <p className="auth-switch">New to MockMatch? <Link to="/register">Create an account</Link></p>
      <div className="demo-box">
        <div className="demo-box-title"><Icon name="sparkles" size={14} />Demo accounts · password <code>password123</code></div>
        <div className="demo-grid">
          {DEMO.map((d) => (
            <button key={d.id} type="button" className="demo-account"
              onClick={() => { setEmail(`${d.id}@mockmatch.dev`); setPassword('password123'); }}>
              <Avatar name={cap(d.id)} size={30} />
              <span><strong>{cap(d.id)}</strong><small>{d.role}</small></span>
            </button>
          ))}
        </div>
      </div>
    </AuthLayout>
  );
}
