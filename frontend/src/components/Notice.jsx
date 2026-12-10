import Icon from './Icon.jsx';

const ICON = { error: 'x', success: 'check', info: 'sparkles' };

// Dismissible inline banner for errors/status messages; renders nothing when there's no content.
export default function Notice({ kind = 'error', children, onClose }) {
  if (!children) return null;
  return (
    <div className={`notice ${kind}`} role={kind === 'error' ? 'alert' : 'status'}>
      <span className="notice-icon"><Icon name={ICON[kind] || 'sparkles'} size={16} /></span>
      <span className="notice-body">{children}</span>
      {onClose && (
        <button className="icon-btn" onClick={onClose} aria-label="Dismiss"><Icon name="x" size={16} /></button>
      )}
    </div>
  );
}
