import { Link } from 'react-router-dom';

// Brand mark: an "M" glyph on a system-blue tile, plus the product name.
export default function Logo({ to = '/' }) {
  return (
    <Link to={to} className="brand" aria-label="MockMatch home">
      <span className="logo-mark">
        <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.6"
          strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
          <path d="M5 18V7l7 6 7-6v11" />
        </svg>
      </span>
      MockMatch
    </Link>
  );
}
