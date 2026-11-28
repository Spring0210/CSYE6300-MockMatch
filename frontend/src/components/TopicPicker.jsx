import { TOPIC_LABEL } from '../format.js';

const TOPICS = ['ALGORITHM', 'OOD'];

export default function TopicPicker({ value, onChange, name }) {
  const toggle = (t) => {
    const next = value.includes(t) ? value.filter((x) => x !== t) : [...value, t];
    onChange(next);
  };
  return (
    <div className="chips" role="group" aria-label={name}>
      {TOPICS.map((t) => (
        <label key={t} className={`chip toggle ${value.includes(t) ? 'on' : ''}`}>
          <input type="checkbox" checked={value.includes(t)} onChange={() => toggle(t)} />
          {TOPIC_LABEL[t]}
        </label>
      ))}
    </div>
  );
}
