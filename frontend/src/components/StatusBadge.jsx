import { STATUS_LABEL } from '../format.js';

// Colored pill showing an invitation status, using the shared label/style mapping.
export default function StatusBadge({ status }) {
  return <span className={`badge status-${status.toLowerCase()}`}>{STATUS_LABEL[status] || status}</span>;
}
