// @ts-check
/**
 * Page chrome that depends on the route: which top-level page is visible,
 * the lesson buttons, and the sidebar drawer on small screens.
 */

import { setVisible } from '../core/dom.js';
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

    menuToggle.addEventListener('click', () => store.set((s) => ({ menuOpen: !s.menuOpen })));
    // The drawer closes on Escape and on a click next to it.
    document.addEventListener('keydown', (event) => event.key === 'Escape' && close());
    document.addEventListener('click', (event) => {
      const target = /** @type {Node} */ (event.target);
      if (!sidebar.contains(target) && !menuToggle.contains(target)) close();
    });
    store.watch(
      (s) => s.menuOpen,
      (open) => {
        shell.classList.toggle('wg-menu-open', open);
        menuToggle.setAttribute('aria-expanded', String(open));
      }
    );

    store.watch(
      (s) => s.route,
      (route) => {
        showPage(PAGE_FOR_ROUTE[route.kind]);
        setVisible(helpControls, route.kind === RouteKind.LESSON);
        close();
      }
    );
  }
}

/** @param {string | null} id */
function showPage(id) {
  if (!id) return;
  for (const page of document.querySelectorAll('.pages')) {
    /** @type {HTMLElement} */ (page).style.display = page.id === id ? '' : 'none';
  }
}
