import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { api } from '../api.js';
import EmptyState from '../components/EmptyState.jsx';
import Icon from '../components/Icon.jsx';
import Notice from '../components/Notice.jsx';
import PageHeader from '../components/PageHeader.jsx';
import Skeleton from '../components/Skeleton.jsx';
import { TOPIC_LABEL, formatRange, timeAgo } from '../format.js';

const ICON = {
  CREATED: 'message',
  ACCEPTED: 'check',
  DECLINED: 'x',
  CANCELLED: 'x',
  EXPIRED: 'clock',
  COMPLETED: 'star',
  MEETING_LINK_CHANGED: 'link',
  FEEDBACK_LEFT: 'message',
  REMINDER: 'clock',
};
const TONE = { ACCEPTED: 'ok', COMPLETED: 'accent', DECLINED: 'danger', CANCELLED: 'danger', EXPIRED: 'muted' };

const changed = () => window.dispatchEvent(new Event('mockmatch:notifications-changed'));

// Inbox of invitation events (written by the backend's NotificationObserver), newest first.
export default function NotificationsPage() {
  const navigate = useNavigate();
  const [items, setItems] = useState(null);
  const [error, setError] = useState('');

  const load = () => api.notifications().then(setItems).catch((e) => setError(e.message));
  useEffect(() => {
    load();
  }, []);

  const unread = items?.filter((n) => !n.read).length || 0;

  const open = async (n) => {
    if (!n.read) {
      try {
        await api.markRead(n.id);
        changed();
      } catch {
        /* still navigate */
      }
    }
    navigate(n.invitationId ? `/sessions?box=all&invitation=${n.invitationId}` : '/sessions');
  };

  const markAll = async () => {
    try {
      await api.markAllRead();
      setItems(items.map((n) => ({ ...n, read: true })));
      changed();
    } catch (e) {
      setError(e.message);
    }
  };

  return (
    <div className="page">
      <PageHeader title="Notifications"
        subtitle={unread > 0 ? `You have ${unread} unread notification${unread === 1 ? '' : 's'}.` : 'You are all caught up.'}>
        {unread > 0 && <button className="btn ghost small" onClick={markAll}><Icon name="check" size={15} />Mark all as read</button>}
      </PageHeader>
      <Notice onClose={() => setError('')}>{error}</Notice>
      {!items && !error && <Skeleton rows={3} />}
      {items && items.length === 0 && (
        <EmptyState icon="bell" title="No notifications yet">
          You will hear here when someone invites you, responds to your invitation or updates a session.
        </EmptyState>
      )}
      {items && items.length > 0 && (
        <ul className="card notification-list">
          {items.map((n) => (
            <li key={n.id}>
              <button className={`notification${n.read ? '' : ' unread'}`} onClick={() => open(n)}>
                <span className={`notification-icon tone-${TONE[n.type] || 'accent'}`}><Icon name={ICON[n.type] || 'bell'} size={16} /></span>
                <span className="notification-body">
                  <span className="notification-text">{n.text}</span>
                  {n.sessionStart && (
                    <span className="notification-meta">
                      {n.topic && <>{TOPIC_LABEL[n.topic]} · </>}{formatRange(n.sessionStart)}
                    </span>
                  )}
                </span>
                <span className="notification-time">{timeAgo(n.createdAt)}</span>
                {!n.read && <span className="unread-dot" aria-label="Unread" />}
              </button>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
