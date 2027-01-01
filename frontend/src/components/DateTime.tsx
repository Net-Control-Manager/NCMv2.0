const FORMATS = {
  normal: new Intl.DateTimeFormat(undefined, { dateStyle: 'medium', timeStyle: 'medium' }),
  /** For nets, where operators write times with 24 hours. */
  net: new Intl.DateTimeFormat(undefined, {
    dateStyle: 'medium',
    timeStyle: 'medium',
    hourCycle: 'h23',
  }),
  netTime: new Intl.DateTimeFormat(undefined, { timeStyle: 'short', hourCycle: 'h23' }),
};

interface DateTimeProps {
  value: string;
  format?: keyof typeof FORMATS;
}

/** A moment, in the visitor's time zone. */
export function DateTime({ value, format = 'normal' }: DateTimeProps) {
  return <time dateTime={value}>{FORMATS[format].format(new Date(value))}</time>;
}
