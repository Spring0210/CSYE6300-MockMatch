// Shimmering placeholder cards shown while a list loads.
export default function Skeleton({ rows = 3 }) {
  return (
    <div className="skeleton-list" role="status" aria-label="Loading">
      {Array.from({ length: rows }, (_, i) => (
        <div key={i} className="card skeleton-card">
          <span className="skeleton skeleton-avatar" />
          <div className="skeleton-lines">
            <span className="skeleton skeleton-line" style={{ width: '40%' }} />
            <span className="skeleton skeleton-line" style={{ width: '70%' }} />
          </div>
        </div>
      ))}
    </div>
  );
}
