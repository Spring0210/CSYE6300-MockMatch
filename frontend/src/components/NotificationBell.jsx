import { useEffect, useState } from 'react';
import { NavLink, useLocation } from 'react-router-dom';
import { api } from '../api.js';
import Icon from './Icon.jsx';

const POLL_MS = 30_000;

// Bell in the top bar with the unread count; refreshed on every route change and every 30 seconds.
export default function NotificationBell() {
  const location = useLocation();
  const [count, setCount] = useState(0);

  useEffect(() => {
    let active = true;
    const load = () => api.unreadCount().then((r) => { if (active) setCount(r.count); }).catch(() => {});
    load();
    const timer = setInterval(load, POLL_MS);
    window.addEventListener('mockmatch:notifications-changed', load);
    return () => {
      active = false;
      clearInterval(timer);
      window.removeEventListener('mockmatch:notifications-changed', load);
    };
  }, [location.pathname, location.search]);

  const label = count > 0 ? `Notifications, ${count} unread` : 'Notifications';
  return (
    <NavLink to="/notifications" className={({ isActive }) => `icon-btn bell${isActive ? ' active' : ''}`}
      aria-label={label} title={label}>
      <Icon name="bell" size={19} />
      {count > 0 && <span className="bell-badge">{count > 99 ? '99+' : count}</span>}
    </NavLink>
  );
}
