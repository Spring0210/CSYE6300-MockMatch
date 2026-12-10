import Icon from './Icon.jsx';
import Logo from './Logo.jsx';

const POINTS = [
  { icon: 'sparkles', text: 'Partners ranked by shared free time, topic match and time zone.' },
  { icon: 'calendar', text: 'One-hour sessions with no double booking and the meeting link in one place.' },
  { icon: 'bell', text: 'Notifications when someone invites you, accepts or changes the link.' },
];

// Split-screen layout for the sign-in pages: product pitch on the left, the form on the right.
export default function AuthLayout({ children }) {
  return (
    <div className="auth-page">
      <aside className="auth-hero">
        <Logo to="/login" />
        <div>
          <h2>Practise interviews with the right classmate.</h2>
          <p>MockMatch pairs students preparing for software-engineering interviews for Algorithm, OOD and behavioural mock sessions.</p>
          <ul className="hero-points">
            {POINTS.map((p) => (
              <li key={p.icon}><span className="icon-wrap"><Icon name={p.icon} size={16} /></span>{p.text}</li>
            ))}
          </ul>
        </div>
        <p className="hero-foot">CSYE 6300 · Group 11</p>
      </aside>
      <section className="auth-main">
        <div className="auth-card">{children}</div>
      </section>
    </div>
  );
}
