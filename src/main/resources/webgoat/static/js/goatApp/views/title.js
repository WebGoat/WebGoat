// @ts-check
/**
 * The heading in the top bar: the lesson title, or the name of the overview.
 */

import { h, mount } from '../core/dom.js';
import { t } from '../core/i18n.js';
import { RouteKind } from '../router.js';
import { currentCategory } from '../state.js';

/** @typedef {import('../core/store.js').Store<import('../state.js').AppState>} AppStore */
/** @typedef {import('../state.js').AppState} AppState */
/** @typedef {import('../router.js').RouteKindValue} RouteKindValue */

/** @type {Partial<Record<RouteKindValue, string>>} */
const OVERVIEW_TITLES = Object.freeze({
  [RouteKind.REPORT_CARD]: 'Report card',
  [RouteKind.ADMIN_PANEL]: 'Administration',
});

/** @param {AppState} state */
function titleOf(state) {
  return OVERVIEW_TITLES[state.route.kind] ?? state.lessonTitle;
}

/**
 * "Lessons / category" above a lesson title; "Overview" above the overviews.
 *
 * @param {AppState} state
 */
function breadcrumbOf(state) {
  if (OVERVIEW_TITLES[state.route.kind]) return 'Overview';
  const category = currentCategory(state);
  return category ? `Lessons / ${category.title}` : '';
}

export class TitleView {
  /** @param {{ store: AppStore, root: HTMLElement, breadcrumb: HTMLElement }} deps */
  constructor({ store, root, breadcrumb }) {
    store.watch(titleOf, (title) => mount(root, title ? h('h1', { id: 'lesson-title' }, t(title)) : null));
    store.watch(breadcrumbOf, (text) => {
      breadcrumb.textContent = text;
    });
  }
}
