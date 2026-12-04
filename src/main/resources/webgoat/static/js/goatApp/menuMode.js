// @ts-check
/**
 * Whether the lesson menu is a narrow rail on large screens. The choice is
 * remembered in `localStorage`; `js/theme-init.js` applies it as
 * `data-wg-menu` on `<html>` before the first paint, so the menu does not jump.
 */

const STORAGE_KEY = 'webgoat.menu';
const COLLAPSED = 'collapsed';

/** The state `theme-init.js` applied, so the store starts in sync with the page. */
export function initialMenuCollapsed() {
  return document.documentElement.getAttribute('data-wg-menu') === COLLAPSED;
}

/** @param {boolean} collapsed */
export function applyMenuCollapsed(collapsed) {
  if (collapsed) document.documentElement.setAttribute('data-wg-menu', COLLAPSED);
  else document.documentElement.removeAttribute('data-wg-menu');
  try {
    localStorage.setItem(STORAGE_KEY, collapsed ? COLLAPSED : 'open');
  } catch {
    // Storage blocked: the choice lasts for this page only.
  }
}
