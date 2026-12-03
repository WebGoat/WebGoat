// @ts-check
/**
 * Where you are, in one line of the top bar: the category of the current
 * lesson, its solved lessons and the current page. It is shown when the lesson
 * menu is a narrow rail (theme.css), which no longer shows the category names.
 */

import { h, mount } from '../core/dom.js';
import { RouteKind } from '../router.js';
import { currentCategory, currentPage } from '../state.js';

/** @typedef {import('../core/store.js').Store<import('../state.js').AppState>} AppStore */
/** @typedef {import('../state.js').AppState} AppState */

export class LocationView {
  /** @param {{ store: AppStore, root: HTMLElement }} deps */
  constructor({ store, root }) {
    const render = () => this.#render(root, store.state);
    store.watch((s) => s.menu, render);
    store.watch((s) => s.route, render);
    store.watch(currentPage, render);
  }

  /**
   * @param {HTMLElement} root
   * @param {AppState} state
   */
  #render(root, state) {
    const category = state.route.kind === RouteKind.LESSON ? currentCategory(state) : undefined;
    if (!category) {
      mount(root);
      root.removeAttribute('title');
      return;
    }
    const page = currentPage(state);
    const separator = () => h('span', { class: 'wg-location-separator', 'aria-hidden': 'true' }, '·');
    mount(
      root,
      category.code && h('span', { class: 'wg-location-code' }, category.code),
      h('span', { class: 'wg-location-name' }, category.name),
      separator(),
      h('span', {}, `${category.solved} of ${category.lessons.length} lessons solved`),
      page && state.lesson && [separator(), h('span', {}, `page ${page.number} of ${state.lesson.pages.length}`)]
    );
    // The line can be cut off on a smaller screen; the tooltip has all of it.
    root.title = (root.textContent ?? '').replace(/·/g, ' · ').replace(/\s+/g, ' ').trim();
  }
}
