import { TOPIC_LABEL } from '../format.js';

// Multi-select chip group for toggling topics on/off.
export default function TopicPicker({ value, onChange, name, disabled }) {
  const toggle = (t) => {
    const next = value.includes(t) ? value.filter((x) => x !== t) : [...value, t];
    onChange(next);
  };
  return (
    <div className="chips" role="group" aria-label={name}>
      {Object.entries(TOPIC_LABEL).map(([t, label]) => (
        <label key={t} className={`chip toggle ${value.includes(t) ? 'on' : ''}`}>
          <input type="checkbox" checked={value.includes(t)} onChange={() => toggle(t)} disabled={disabled} />
          {label}
        </label>
      ))}
    </div>
  );
}
