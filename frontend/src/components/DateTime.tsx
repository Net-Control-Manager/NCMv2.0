const FORMAT = new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'medium' });

/** A moment, in the visitor's time zone. */
export function DateTime({ value }: { value: string }) {
  return <time dateTime={value}>{FORMAT.format(new Date(value))}</time>;
}
