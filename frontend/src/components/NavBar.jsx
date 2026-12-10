import { NavLink } from 'react-router-dom';
import { useAuth } from '../auth.jsx';
import Avatar from './Avatar.jsx';
import Icon from './Icon.jsx';
import Logo from './Logo.jsx';
import NotificationBell from './NotificationBell.jsx';

const STUDENT_LINKS = [
  { to: '/partners', icon: 'users', label: 'Find partners' },
  { to: '/sessions', icon: 'calendar', label: 'My sessions' },
  { to: '/profile', icon: 'user', label: 'Profile' },
];
const ADMIN_LINKS = [{ to: '/admin', icon: 'shield', label: 'Admin' }];

// Sticky top bar: brand, section links, and the signed-in user with a log-out button.
export default function NavBar() {
  const { user, logout } = useAuth();
  const isAdmin = user.role === 'ADMIN';
  const links = isAdmin ? ADMIN_LINKS : STUDENT_LINKS;
  return (
    <header className="nav">
      <div className="nav-inner">
        <Logo to={isAdmin ? '/admin' : '/partners'} />
        <nav className="nav-links" aria-label="Main">
          {links.map((l) => (
            <NavLink key={l.to} to={l.to}><Icon name={l.icon} size={17} /><span>{l.label}</span></NavLink>
          ))}
        </nav>
        <div className="nav-right">
          {!isAdmin && <NotificationBell />}
          <div className="nav-user">
            <Avatar name={user.displayName} size={32} />
            <div className="nav-user-text">
              <div className="nav-user-name">{user.displayName}</div>
              <div className="nav-user-role">{isAdmin ? 'Administrator' : 'Student'}</div>
            </div>
          </div>
          <button className="icon-btn" onClick={logout} aria-label="Log out" title="Log out">
            <Icon name="logout" size={18} />
          </button>
        </div>
      </div>
    </header>
  );
}
