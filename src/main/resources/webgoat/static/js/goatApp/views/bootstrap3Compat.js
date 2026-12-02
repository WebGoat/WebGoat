// @ts-check
/**
 * Lesson HTML still uses the Bootstrap 3 data API (`data-toggle`,
 * `data-target`, `data-dismiss`). Bootstrap 5 only listens to the `data-bs-*`
 * names, so after a lesson is injected the old attributes are mirrored to the
 * new ones. The lesson markup itself is left untouched.
 *
 * Goes away once the lessons are migrated to `data-bs-*`.
 */

/** Bootstrap 3 attribute → Bootstrap 5 attribute. */
const ATTRIBUTE_MAP = Object.freeze({
  'data-toggle': 'data-bs-toggle',
  'data-target': 'data-bs-target',
  'data-dismiss': 'data-bs-dismiss',
});

/** @param {ParentNode} root */
export function mirrorBootstrap3Attributes(root) {
  for (const [legacy, current] of Object.entries(ATTRIBUTE_MAP)) {
    for (const el of root.querySelectorAll(`[${legacy}]:not([${current}])`)) {
      el.setAttribute(current, el.getAttribute(legacy) ?? '');
    }
  }
}
