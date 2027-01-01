import styles from './TableFilter.module.css';

interface TableFilterProps<Value extends string> {
  label: string;
  value: Value;
  options: Record<Value, string>;
  onChange: (value: Value) => void;
}

/** Shows only some rows of a list. */
export function TableFilter<Value extends string>({
  label,
  value,
  options,
  onChange,
}: TableFilterProps<Value>) {
  return (
    <label className={styles.filter}>
      {label}
      <select
        className={styles.select}
        value={value}
        onChange={(event) => {
          onChange(event.target.value as Value);
        }}
      >
        {Object.entries<string>(options).map(([option, text]) => (
          <option key={option} value={option}>
            {text}
          </option>
        ))}
      </select>
    </label>
  );
}
