import { NavLink } from 'react-router-dom';
import { useAuth } from '../auth.jsx';

// Top navigation bar; link set depends on whether the signed-in user is an admin.
export default function NavBar() {
  const { user, logout } = useAuth();
  const isAdmin = user.role === 'ADMIN';
  return (
    <header className="nav">
      <div className="nav-inner">
        <span className="brand">MockMatch</span>
        <nav>
          {!isAdmin && <NavLink to="/partners">Find partners</NavLink>}
          {!isAdmin && <NavLink to="/sessions">My sessions</NavLink>}
          {!isAdmin && <NavLink to="/profile">My practice profile</NavLink>}
          {isAdmin && <NavLink to="/admin">Admin</NavLink>}
        </nav>
        <div className="nav-user">
          <span>{user.displayName}</span>
          <button className="btn ghost small" onClick={logout}>Log out</button>
        </div>
      </div>
    </header>
  );
}
