import { STATUS_LABEL } from '../format.js';

// Soft pill with a status dot, using the shared label/style mapping.
export default function StatusBadge({ status }) {
  return (
    <span className={`badge status-${status.toLowerCase()}`}>
      <span className="dot" />{STATUS_LABEL[status] || status}
    </span>
  );
}
