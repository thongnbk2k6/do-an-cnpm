import styles from './Tabs.module.css';

/** tabs: [{ value, label, count? }]. Tab đang chọn có gạch chân màu primary (Figma ADM-07, BLD-04). */
export default function Tabs({ tabs, value, onChange, label }) {
  return (
    <div role="tablist" aria-label={label} className={styles.tabs}>
      {tabs.map((tab) => {
        const selected = tab.value === value;
        return (
          <button
            key={tab.value}
            type="button"
            role="tab"
            aria-selected={selected}
            className={`${styles.tab} ${selected ? styles.selected : ''}`}
            onClick={() => onChange(tab.value)}
          >
            {tab.label}{tab.count !== undefined && ` (${tab.count})`}
          </button>
        );
      })}
    </div>
  );
}
