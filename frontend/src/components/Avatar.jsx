// Initials avatar with a stable colour derived from the name.
const HUES = [234, 262, 199, 160, 330, 24, 280, 140];

export default function Avatar({ name = '?', size = 40 }) {
  const initials = name.trim().split(/\s+/).slice(0, 2).map((p) => p[0]?.toUpperCase()).join('') || '?';
  let hash = 0;
  for (const ch of name) hash = (hash * 31 + ch.charCodeAt(0)) >>> 0;
  const hue = HUES[hash % HUES.length];
  return (
    <span className="avatar" aria-hidden="true"
      style={{ width: size, height: size, fontSize: size * 0.38, '--avatar-hue': hue }}>
      {initials}
    </span>
  );
}
