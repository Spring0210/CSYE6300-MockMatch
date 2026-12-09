import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useAuth } from '../auth.jsx';
import Notice from '../components/Notice.jsx';

const DEMO = ['murphy', 'ben', 'kevin', 'admin'];

// Login form; the demo-account chips below just prefill the seeded accounts for grading/demo purposes.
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
    <div className="auth-page">
      <div className="card auth-card">
        <h1 className="brand-lg">MockMatch</h1>
        <p className="muted">Find a classmate with a shared free hour to practise interview questions together.</p>
        <form onSubmit={submit} className="form">
          <label>Email<input type="email" value={email} onChange={(e) => setEmail(e.target.value)} required autoFocus /></label>
          <label>Password<input type="password" value={password} onChange={(e) => setPassword(e.target.value)} required /></label>
          <Notice>{error}</Notice>
          <button className="btn primary" disabled={busy}>{busy ? 'Logging in…' : 'Log in'}</button>
        </form>
        <p className="muted small">New here? <Link to="/register">Create an account</Link></p>
        <div className="demo-box">
          <span className="small muted">Demo accounts (password <code>password123</code>):</span>
          <div className="chips">
            {DEMO.map((d) => (
              <button key={d} type="button" className="chip" onClick={() => { setEmail(`${d}@mockmatch.dev`); setPassword('password123'); }}>
                {d[0].toUpperCase() + d.slice(1)}
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}
