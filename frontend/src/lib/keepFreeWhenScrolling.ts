/**
 * A ref for an element that stays at the top of the window. Whatever the browser scrolls to, such as
 * a chosen section or the field with the focus, then stops below the element and not behind it.
 */
export function keepFreeWhenScrolling(element: HTMLElement | null) {
  if (!element) return;
  const { style } = document.documentElement;
  const observer = new ResizeObserver(() => {
    style.scrollPaddingBlockStart = `${element.offsetHeight.toString()}px`;
  });
  observer.observe(element);
  return () => {
    observer.disconnect();
    style.scrollPaddingBlockStart = '';
  };
}
