// @ts-check
/**
 * Light and dark mode. The choice lives in the store, is applied as
 * `data-bs-theme` on `<html>` and remembered in `localStorage`
 * (`js/theme-init.js` applies it before the first paint).
 */

/** @typedef {import('./core/store.js').Store<import('./state.js').AppState>} AppStore */

export const Theme = Object.freeze({
  LIGHT: 'light',
  DARK: 'dark',
});

/** @typedef {typeof Theme[keyof typeof Theme]} ThemeValue */

export const DEFAULT_THEME = Theme.DARK;
const STORAGE_KEY = 'webgoat.theme';

/**
 * The theme `theme-init.js` applied, so the store starts in sync with the page.
 *
 * @returns {ThemeValue}
 */
export function initialTheme() {
  const applied = document.documentElement.getAttribute('data-bs-theme');
  return applied === Theme.LIGHT || applied === Theme.DARK ? applied : DEFAULT_THEME;
}

/** @param {ThemeValue} theme */
function persist(theme) {
  try {
    localStorage.setItem(STORAGE_KEY, theme);
  } catch {
    // Storage blocked: the choice lasts for this page only.
  }
}

/** Label and icon of the toggle: it offers the other theme. */
const TOGGLE = Object.freeze({
  [Theme.DARK]: { label: 'Switch to light mode', icon: 'bi-sun' },
  [Theme.LIGHT]: { label: 'Switch to dark mode', icon: 'bi-moon-stars' },
});

export class ThemeToggle {
  /** @param {{ store: AppStore, button: HTMLElement }} deps */
  constructor({ store, button }) {
    const icon = button.querySelector('.bi');
    button.addEventListener('click', () =>
      store.set((s) => ({ theme: s.theme === Theme.DARK ? Theme.LIGHT : Theme.DARK }))
    );

    /** @param {ThemeValue} theme */
    const render = (theme) => {
      document.documentElement.setAttribute('data-bs-theme', theme);
      const { label, icon: iconClass } = TOGGLE[theme];
      button.setAttribute('aria-label', label);
      button.title = label;
      if (icon) icon.className = `bi ${iconClass}`;
    };
    render(store.state.theme);
    store.watch(
      (s) => s.theme,
      (theme) => {
        persist(theme);
        render(theme);
      }
    );
  }
}
