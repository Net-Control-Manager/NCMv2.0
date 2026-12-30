import { useEffect, useState } from 'react';

/** The value once it hasn't changed for a moment, so not every key press sends a request. */
export function useSettledValue<Value>(value: Value) {
  const [settledValue, setSettledValue] = useState(value);

  useEffect(() => {
    const timer = setTimeout(() => {
      setSettledValue(value);
    }, 400);
    return () => {
      clearTimeout(timer);
    };
  }, [value]);

  return settledValue;
}
