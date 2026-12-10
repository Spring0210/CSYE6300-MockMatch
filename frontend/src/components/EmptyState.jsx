import Icon from './Icon.jsx';

// Friendly placeholder for an empty list: icon, title, one line of help and an optional action.
export default function EmptyState({ icon = 'inbox', title, children, action }) {
  return (
    <div className="empty-state">
      <span className="empty-icon"><Icon name={icon} size={22} /></span>
      <p className="empty-title">{title}</p>
      {children && <p className="empty-text">{children}</p>}
      {action}
    </div>
  );
}
