// Dismissible inline banner for errors/status messages; renders nothing when there's no content.
export default function Notice({ kind = 'error', children, onClose }) {
  if (!children) return null;
  return (
    <div className={`notice ${kind}`} role={kind === 'error' ? 'alert' : 'status'}>
      <span>{children}</span>
      {onClose && <button className="link" onClick={onClose} aria-label="Dismiss">×</button>}
    </div>
  );
}
