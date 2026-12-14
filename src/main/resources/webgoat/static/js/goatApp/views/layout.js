// @ts-check
/**
 * Page chrome: which top-level page is visible, the lesson buttons, and the
 * lesson menu. The menu button (or the [ key) narrows the menu to a rail on
 * large screens and opens it as a drawer on small screens.
 */

import { setVisible } from '../core/dom.js';
import { applyMenuCollapsed } from '../menuMode.js';
import { RouteKind } from '../router.js';

/** @typedef {import('../core/store.js').Store<import('../state.js').AppState>} AppStore */
/** @typedef {import('../router.js').RouteKindValue} RouteKindValue */

/**
 * Which `section.pages` element each route shows.
 *
 * @type {Readonly<Record<RouteKindValue, string | null>>}
 */
const PAGE_FOR_ROUTE = Object.freeze({
  [RouteKind.NONE]: null,
  [RouteKind.LESSON]: 'lesson-page',
  [RouteKind.TEST]: 'lesson-page',
  [RouteKind.REPORT_CARD]: 'report-card-page',
  [RouteKind.ADMIN_PANEL]: 'admin-panel-page',
  [RouteKind.CHOOSE_PATH]: 'choose-path-page',
});

/**
 * @typedef {object} LayoutElements
 * @property {HTMLElement} shell        `.wg-shell`
 * @property {HTMLElement} sidebar      `#sidebar`
 * @property {HTMLElement} menuToggle   `#menu-toggle`
 * @property {HTMLElement} helpControls `#help-controls`
 */

export class LayoutView {
  /** @param {{ store: AppStore, elements: LayoutElements }} deps */
  constructor({ store, elements }) {
    const { shell, sidebar, menuToggle, helpControls } = elements;
    const close = () => store.state.menuOpen && store.set({ menuOpen: false });
    const toggle = () =>
      LARGE_SCREEN.matches
        ? store.set((s) => ({ menuCollapsed: !s.menuCollapsed }))
        : store.set((s) => ({ menuOpen: !s.menuOpen }));
    const showExpanded = () => {
      const { menuOpen, menuCollapsed } = store.state;
      menuToggle.setAttribute('aria-expanded', String(LARGE_SCREEN.matches ? !menuCollapsed : menuOpen));
    };

    menuToggle.addEventListener('click', toggle);
    document.addEventListener('keydown', (event) => {
      // The drawer closes on Escape.
      if (event.key === 'Escape') close();
      if (event.key === '[' && !event.ctrlKey && !event.metaKey && !event.altKey && !isTyping(event.target)) {
        event.preventDefault();
        toggle();
      }
    });
    // The drawer closes on a click next to it.
    document.addEventListener('click', (event) => {
      const target = /** @type {Node} */ (event.target);
      if (!sidebar.contains(target) && !menuToggle.contains(target)) close();
    });
    LARGE_SCREEN.addEventListener('change', showExpanded);
    store.watch(
      (s) => s.menuOpen,
      (open) => {
        shell.classList.toggle('wg-menu-open', open);
        showExpanded();
      }
    );
    store.watch(
      (s) => s.menuCollapsed,
      (collapsed) => {
        applyMenuCollapsed(collapsed);
        showExpanded();
      }
    );
    showExpanded();

    store.watch(
      (s) => s.route,
      (route) => {
        showPage(PAGE_FOR_ROUTE[route.kind]);
        setVisible(helpControls, route.kind === RouteKind.LESSON);
        // The path picker is a page of its own, without the menu and the lesson heading.
        shell.classList.toggle('wg-onboarding', route.kind === RouteKind.CHOOSE_PATH);
        close();
      }
    );
  }
}

/** Wider than this, the menu is part of the page; narrower, it is a drawer (see theme.css). */
const LARGE_SCREEN = window.matchMedia('(min-width: 992px)');

/**
 * Typing in a field, including the code editors in some lessons, never toggles the menu.
 *
 * @param {EventTarget | null} target
 */
function isTyping(target) {
  return (
    target instanceof Element &&
    target.closest('input, textarea, select, [contenteditable]:not([contenteditable="false"]), .ace_editor') !== null
  );
}

/** @param {string | null} id */
function showPage(id) {
  if (!id) return;
  for (const page of document.querySelectorAll('.pages')) {
    /** @type {HTMLElement} */ (page).style.display = page.id === id ? '' : 'none';
  }
}
