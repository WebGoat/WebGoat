// @ts-check
/**
 * The heading in the top bar: the lesson title, or the name of the overview.
 */

import { h, mount } from '../core/dom.js';
import { t } from '../core/i18n.js';
import { RouteKind } from '../router.js';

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

export class TitleView {
  /** @param {{ store: AppStore, root: HTMLElement }} deps */
  constructor({ store, root }) {
    store.watch(titleOf, (title) => mount(root, title ? h('h1', { id: 'lesson-title' }, t(title)) : null));
  }
}
